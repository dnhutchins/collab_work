/*
 * The Trustees of Columbia University in the City of New York
 * licenses this file to you under the Educational Community License,
 * Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the
 * License at:
 *
 * http://opensource.org/licenses/ecl2.txt
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.sakaiproject.delegatedaccess.jobs;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.*;
import lombok.Getter;
import lombok.Setter;
import org.apache.log4j.Logger;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.sakaiproject.delegatedaccess.dao.DelegatedAccessDao;
import org.sakaiproject.delegatedaccess.logic.ProjectLogic;
import org.sakaiproject.delegatedaccess.logic.SakaiProxy;
import org.sakaiproject.delegatedaccess.util.DelegatedAccessConstants;
import org.sakaiproject.entity.api.ResourcePropertiesEdit;
import org.sakaiproject.hierarchy.HierarchyService;
import org.sakaiproject.hierarchy.model.HierarchyNode;
import org.sakaiproject.site.api.Site;

/**
 * This is a quartz job to populate/update(add/remove) the site properties used by the Delegated
 * Access site hierarchy. It processes the rosters in a site and sets properties accordingly
 *
 * @author Matthew Hall (dmh2w)
 */
public class DelegatedAccessSitePropertiesJob implements Job {

  private static final Logger log = Logger.getLogger(DelegatedAccessSitePropertiesJob.class);
  @Getter @Setter private HierarchyService hierarchyService;
  @Getter @Setter private SakaiProxy sakaiProxy;
  @Getter @Setter private DelegatedAccessDao dao;
  @Getter @Setter private ProjectLogic projectLogic;

  private static boolean semaphore = false;

  public void init() {}

  public void execute(JobExecutionContext arg0) throws JobExecutionException {
    // this will stop the job if there is already another instance running
    // or if this is an auto-recover restart attempt
    if (semaphore || arg0.isRecovering()) {
      log.warn("Stopping job since this job is/was already running");
      return;
    }
    semaphore = true;

    try {
      log.info("DelegatedAccessSitePropertiesJob started");
      long startTime = System.currentTimeMillis();

      HierarchyNode rootNode = hierarchyService.getRootNode(DelegatedAccessConstants.HIERARCHY_ID);
      Date propertiesJobLastRunDate = null;
      if (rootNode == null) {
        // create the hierarchy if it is not there already
        rootNode = hierarchyService.createHierarchy(DelegatedAccessConstants.HIERARCHY_ID);
        String rootTitle = sakaiProxy.getRootName();
        hierarchyService.saveNodeMetaData(rootNode.id, rootTitle, rootTitle, null);
        log.info(
            "Created the root node for the delegated access hierarchy: "
                + DelegatedAccessConstants.HIERARCHY_ID);
      } else {
        propertiesJobLastRunDate = projectLogic.getPropertiesJobLastRunDate(rootNode.id);
      }

      // get hierarchy structure:
      String[] hierarchy =
          sakaiProxy.getServerConfigurationStrings(
              DelegatedAccessConstants.HIERARCHY_SITE_PROPERTIES);
      if (hierarchy == null || hierarchy.length == 0) {
        hierarchy = DelegatedAccessConstants.DEFAULT_HIERARCHY;
      }

      String propregex = "";
      for (String prop : hierarchy) {
        if (prop.contains("#")) {
          propregex += propregex.equals("") ? "" : "|";
          propregex += prop.replace("#", "[0-9]+");
        }
      }

      int page = 1;
      int pageFirstRecord = 1;
      int pageLastRecord = DelegatedAccessConstants.MAX_SITES_PER_PAGE;
      boolean hasMoreSites = true;
      int processedSites = 0;
      String errors = "";
      // only care about modified date if the job has ran at least once (otherwise, we don't want to
      // slow down anything in the search)
      boolean orderByModifiedDate = propertiesJobLastRunDate != null;
      while (hasMoreSites) {
        // sites are ordered by
        List<Site> sites =
            sakaiProxy.getAllSitesByPages(
                null, pageFirstRecord, pageLastRecord, orderByModifiedDate);
        log.info(
            "DelegatedAccessSitePropertiesJob: Processing site results: "
                + pageFirstRecord
                + " to "
                + pageLastRecord);
        for (Site site : sites) {
          if (orderByModifiedDate) {
            // check the date to see if we can break out:
            if (site.getModifiedDate() != null
                && propertiesJobLastRunDate.after(site.getModifiedDate())) {
              hasMoreSites = false;
              break;
            }
            if (site.getModifiedDate() == null
                && site.getCreatedDate() != null
                && propertiesJobLastRunDate.after(site.getCreatedDate())) {
              break;
            }
          }
          // search through all sites and add it to the hierarchy if the site has information
          // (otherwise skip)
          try {
            List<String[]> rosterassoc =
                new ArrayList() {
                  @Override
                  public boolean contains(Object object) {
                    boolean ret = false;
                    for (Object sa : this)
                      ret = ret || Arrays.equals((String[]) sa, (String[]) object);
                    return ret;
                  }
                };
            String siteProviderId = sakaiProxy.getProviderId(site.getReference());
            if (!(siteProviderId == null) && !siteProviderId.equals("")) {
              for (String gpId : siteProviderId.split("\\+")) {
                if (gpId == null || gpId.length() == 0) continue;
                String[] gpIdParts = gpId.split("_");
                if (gpIdParts.length < 5 || gpIdParts.length > 6) continue;
                String school = gpIdParts[3];
                String mnemonic = gpIdParts[1];
                String coursenum = gpIdParts[2].split("-")[0];
                if (!school.matches("[A-Z]+")
                    || !mnemonic.matches("[A-Z]+")
                    || !coursenum.matches("[0-9]+")) continue;
                String[] assoc = {school, mnemonic, coursenum};
                if ((rosterassoc.size() == 0) || !rosterassoc.contains(assoc))
                  rosterassoc.add(assoc);
              }
            }
            if (rosterassoc.size() > 0) {
              site.loadAll();
              Map<String, String> propsBefore = new HashMap(), propsAfter = new HashMap();
              ResourcePropertiesEdit rpe = site.getPropertiesEdit();
              List<String> deleteprops = new ArrayList();
              for (Iterator<String> propnames = rpe.getPropertyNames(); propnames.hasNext(); ) {
                String nextprop = propnames.next();
                propsBefore.put(nextprop, rpe.getProperty(nextprop));
                if (nextprop.matches(propregex)) deleteprops.add(nextprop);
              }
              for (String deleteprop : deleteprops) rpe.removeProperty(deleteprop);
              int propindex = 0;
              for (String[] assoc : rosterassoc) {
                log.info(
                    "Adding hierarchy properties ("
                        + assoc[0]
                        + ", "
                        + assoc[1]
                        + ", "
                        + assoc[2]
                        + ") to site with id "
                        + site.getId());
                rpe.addProperty("school" + propindex, assoc[0]);
                rpe.addProperty("mnemonic" + propindex, assoc[1]);
                rpe.addProperty("coursenumber" + propindex, assoc[2]);
                propindex++;
              }
              for (Iterator<String> propnames = rpe.getPropertyNames(); propnames.hasNext(); ) {
                String nextprop = propnames.next();
                propsAfter.put(nextprop, rpe.getProperty(nextprop));
              }
              if (!propsAfter.equals(propsBefore)) sakaiProxy.saveSite(site);
            }
          } catch (Exception e) {
            log.error(e.getMessage(), e);
            if ("".equals(errors)) {
              errors += "The following sites had errors: \n\n";
            }
            errors += site.getId() + ": " + e.getMessage() + "\n\n";
            StringWriter sw = new StringWriter();
            e.printStackTrace(new PrintWriter(sw));
            errors += sw.toString();
          }
        }
        pageFirstRecord = (DelegatedAccessConstants.MAX_SITES_PER_PAGE * page) + 1;
        page++;
        pageLastRecord = DelegatedAccessConstants.MAX_SITES_PER_PAGE * page;
        if (sites.isEmpty()) {
          hasMoreSites = false;
        }
      }

      // report the errors
      if (!"".equals(errors)) {
        log.warn(errors);
        sakaiProxy.sendEmail("DelegatedAccessSitePropertiesJob error", errors);
      } else {
        // no errors, so let's save this date so we can save time next run:
        projectLogic.savePropertiesJobLastRunDate(new Date(), rootNode.id);
      }

      log.info(
          "DelegatedAccessSitePropertiesJob finished in "
              + (System.currentTimeMillis() - startTime)
              + " ms and processed "
              + processedSites
              + " sites.");
    } catch (Exception e) {
      log.error(e.getMessage(), e);
      sakaiProxy.sendEmail("Error occurred in DelegatedAccessSitePropertiesJob", e.getMessage());
    } finally {
      semaphore = false;
    }
  }
}
