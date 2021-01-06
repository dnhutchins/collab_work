/**
 * ******************************************************************************** $URL:
 * https://source.sakaiproject.org/svn/course-management/branches/sakai_2-4-x/cm-impl/hibernate-impl/impl/src/java/org/sakaiproject/coursemanagement/impl/job/ClassPathCMSyncJob.java
 * $ $Id: ClassPathCMSyncJob.java 15123 2006-09-22 00:45:08Z jholtzman@berkeley.edu $
 * **********************************************************************************
 *
 * <p>Copyright (c) 2006 The Sakai Foundation.
 *
 * <p>Licensed under the Educational Community License, Version 1.0 (the "License"); you may not use
 * this file except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.opensource.org/licenses/ecl1.php
 *
 * <p>Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * <p>********************************************************************************
 */
package org.sakaiproject.coursemanagement.impl.job;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileFilter;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.sakaiproject.authz.api.AuthzGroupService;
import org.sakaiproject.email.cover.EmailService;
import org.sakaiproject.event.cover.EventTrackingService;
import org.sakaiproject.event.cover.UsageSessionService;
import org.sakaiproject.tool.api.Session;
import org.sakaiproject.tool.cover.SessionManager;

/**
 * Our local version of the CM Sync job. It accomplishes two new things:
 * <li>allows you to specify a filesystem dir that contains the cm xml
 * <li>allows for multiple xml files to be processed in one run Derived from ClassPathCMSyncJob by
 *     Josh Holtzman.
 *
 * @author Advanced Technology Group, University of Virginia
 * @author <a href="mailto:jholtzman@berkeley.edu">Josh Holtzman</a>
 */
public class FilesystemCMSyncJob extends CmSynchronizerUva implements Job {

  private static final Log log = LogFactory.getLog(FilesystemCMSyncJob.class);

  protected InputStream xmlInputStream;

  protected AuthzGroupService authzGroupService;

  public void setAuthzGroupService(AuthzGroupService authzGroupService) {
    this.authzGroupService = authzGroupService;
  }

  private String sourceDir;

  public void init() {
    if (log.isInfoEnabled()) log.info("init()");
  }

  public void destroy() {
    if (log.isInfoEnabled()) log.info("destroy()");
  }

  /** {@inheritDoc} */
  public InputStream getXmlInputStream() {
    return xmlInputStream;
  }

  /** {@inheritDoc} */
  public void execute(JobExecutionContext ctx) throws JobExecutionException {

    // sneak the name to figure out the subdir.
    String[] split = ctx.getTrigger().getJobKey().getName().split(":", 2);

    String jobName = "";
    if (split.length > 1) {
      jobName = split[1]; // Get the last argument.
    }

    loginToSakai();

    log.info("Starting CM Synchronization");

    List<File> fileList = getFileList(jobName);

    if (fileList == null) {
      log.error("fileList is null!  Throwing exception.");
      throw new JobExecutionException("fileList is null!");
    }

    if (fileList.size() == 0) {
      log.info("fileList is empty (jobName=" + jobName + ")!  Nothing to do!");
    }

    // kbc - keep a bool to record if we hit any exceptions during the run
    //				so we don't process any data as "out of date"
    boolean reconcileOutOfDateDataCheck = true;

    for (Iterator<File> fit = fileList.iterator(); fit.hasNext(); ) {

      File ff = fit.next();
      InputStream stream = null;

      log.info("Start Processing: " + ff.getAbsolutePath());

      try {
        stream = new BufferedInputStream(new FileInputStream(ff));
        setXmlInputStream(stream);
        syncAllCmObjects();
      } catch (FileNotFoundException e) {
        log.error("FileNotFoundException while reading files from sourceDir: " + e.getMessage());
      } catch (RuntimeException rte) {
        // Should we have special exception handling here?  e.g. email notification.
        // Perhaps we could implement this in log4j instead.
        log.error("RuntimeException while synchronizing: " + rte.getMessage(), rte);

        // get stack trace for inclusion in email
        StringWriter sw = new StringWriter();
        rte.printStackTrace(new PrintWriter(sw));
        String rteStackTrace = sw.toString();

        // send mail
        String errEmailFrom = "postmaster@collab.itc.virginia.edu";
        String errEmailTo = "collab-oncall@virginia.edu";
        String errEmailSubject = "ALERT: CmSync Error";
        String errEmailText =
            "The following error was encountered while processing\n   "
                + ff.getAbsolutePath()
                + "\n"
                + "which has caused the contents of this file to be loaded incompletely:\n\n"
                + rteStackTrace;

        EmailService emailService = new EmailService();
        emailService.send(
            errEmailFrom, errEmailTo, errEmailSubject, errEmailText, null, null, null);

        // kbc - don't process OOD data if we got ANY errors
        reconcileOutOfDateDataCheck = false;
      } finally {
        try {
          if (stream != null) {
            stream.close();
          }
        } catch (IOException e) {
          log.error("Exception while closing stream: " + e);
        }
      }

      log.info("Finished Processing: " + ff.getAbsolutePath());
    }

    // now fix out of date data for entire run
    try {
      if (reconcileOutOfDateDataCheck) {
        reconcileOutOfDateData();
      } else {
        log.info("Not reconciling OOD data due to exceptions during CM Data load.");
      }
    } catch (Exception e) {
      // log.error("Exception while reconcilng out-of-date data: " + e);
      e.printStackTrace();
    }

    // now launch mycourses data script
    try {
      // load path from property?
      String mycoursesScriptPath = "/usr/local/sakai/scripts/maintenance/genmycourses.pl";
      log.info("Executing mycourses script: " + mycoursesScriptPath);

      Process mycoursesProc = Runtime.getRuntime().exec("perl " + mycoursesScriptPath);
      BufferedReader mycoursesIn =
          new BufferedReader(new InputStreamReader(mycoursesProc.getInputStream()));
      String mycoursesInLine = null;
      while ((mycoursesInLine = mycoursesIn.readLine()) != null) {
        log.info("genmycourses.pl: " + mycoursesInLine);
      }

      log.info("Execution of " + mycoursesScriptPath + " complete.");
    } catch (Exception e) {
      e.printStackTrace();
    }

    log.info("Finished CM Synchronization");

    logoutFromSakai();
  }

  private void setXmlInputStream(InputStream xmlInputStream) {
    this.xmlInputStream = xmlInputStream;
  }

  private List<File> getFileList(String jobName) {
    File dir = new File(this.sourceDir + File.separatorChar + jobName);
    XmlSourceFileFilter filter = new XmlSourceFileFilter();

    if (!dir.exists()) {
      throw new RuntimeException("Path " + dir.getPath() + " does not exist.");
    }

    if (!dir.isDirectory()) {
      throw new RuntimeException("Path " + dir.getPath() + " is not a directory.");
    }

    File[] files = dir.listFiles(filter);

    Arrays.sort(files);

    if (log.isInfoEnabled()) {
      for (int i = 0; i < files.length; i++) {
        log.info("getFileList(\"" + jobName + "\"):" + i + ": " + files[i].getName());
      }
    }

    List<File> list = Arrays.asList(files);
    return list;
  }

  protected void loginToSakai() {
    Session sakaiSession = SessionManager.getCurrentSession();
    sakaiSession.setUserId("admin");
    sakaiSession.setUserEid("admin");

    // establish the user's session
    UsageSessionService.startSession("admin", "127.0.0.1", "CMSync");

    // update the user's externally provided realm definitions
    authzGroupService.refreshUser("admin");

    // post the login event
    EventTrackingService.post(
        EventTrackingService.newEvent(UsageSessionService.EVENT_LOGIN, null, true));
  }

  protected void logoutFromSakai() {
    // post the logout event
    EventTrackingService.post(
        EventTrackingService.newEvent(UsageSessionService.EVENT_LOGOUT, null, true));
  }

  public void setSourceDir(String sourceDir) {
    this.sourceDir = sourceDir;
  }

  /* File Filter to read only xml files */
  public class XmlSourceFileFilter implements FileFilter {
    public boolean accept(File pathname) {
      return (pathname.getName().matches(".*.xml"));
    }
  }
}
