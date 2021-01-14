/**
 * ******************************************************************************** $URL$ $Id$
 * **********************************************************************************
 *
 * <p>Copyright (c) 2003, 2004, 2005, 2006, 2008 The Sakai Foundation
 *
 * <p>Licensed under the Educational Community License, Version 2.0 (the "License"); you may not use
 * this file except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.opensource.org/licenses/ECL-2.0
 *
 * <p>Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * <p>********************************************************************************
 */
package edu.virginia.utils.tool;

import edu.virginia.utils.tool.ldap.LdapLookup;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.*;
import java.util.stream.Collectors;
import org.sakaiproject.authz.cover.SecurityService;
import org.sakaiproject.cheftool.Context;
import org.sakaiproject.cheftool.JetspeedRunData;
import org.sakaiproject.cheftool.RunData;
import org.sakaiproject.cheftool.VelocityPortlet;
import org.sakaiproject.cheftool.VelocityPortletPaneledAction;
import org.sakaiproject.cheftool.api.Menu;
import org.sakaiproject.cheftool.menu.MenuEntry;
import org.sakaiproject.cheftool.menu.MenuImpl;
import org.sakaiproject.component.cover.ComponentManager;
import org.sakaiproject.component.cover.ServerConfigurationService;
import org.sakaiproject.db.cover.SqlService;
import org.sakaiproject.event.api.SessionState;
import org.sakaiproject.util.ResourceLoader;
import org.springframework.ldap.NamingException;

public class UVAUtilsTool extends VelocityPortletPaneledAction {
  private static final long serialVersionUID = 1L;

  /** Resource bundle using current language locale */
  private static ResourceLoader rb = new ResourceLoader("uvautils");

  /** The display modes. */
  protected static final String STATE_DISPLAY_MODE = "display_mode";

  protected static final String MODE_CMDATA = "cm";
  protected static final String MODE_FGS = "fgs";
  protected static final String MODE_PROPS = "props";
  protected static final String MODE_STATS = "stats";
  protected static final String MODE_LDAP = "ldap";

  /** Populate the state object, if needed. */
  protected void initState(SessionState state, VelocityPortlet portlet, JetspeedRunData rundata) {
    super.initState(state, portlet, rundata);

    if (state.getAttribute(STATE_DISPLAY_MODE) == null) {
      // init the display mode
      state.setAttribute(STATE_DISPLAY_MODE, MODE_CMDATA);
    }

    state.setAttribute("alertMessage", null);
  }

  private File[] sortFilesDesc(File[] files) {
    Arrays.sort(
        files,
        new Comparator<File>() {
          public int compare(File f1, File f2) {
            return Long.compare(f2.lastModified(), f1.lastModified());
          }
        });
    return files;
  }

  /**
   * build the context for the Main panel
   *
   * @return (optional) template name for this panel
   */
  @SuppressWarnings("unchecked")
  public String buildMainPanelContext(
      VelocityPortlet portlet, Context context, RunData rundata, SessionState state) {
    context.put("tlang", rb);

    String template = (String) getContext(rundata).get("template");

    // if not logged in as the super user, we won't do anything
    if (!SecurityService.isSuperUser()) {
      return template + "-noaccess";
    }

    // build the menu
    Menu bar = new MenuImpl();
    bar.add(new MenuEntry(rb.getString("utils.cmdata"), "switchCmData"));
    bar.add(new MenuEntry(rb.getString("utils.fgs"), "switchFGS"));
    bar.add(new MenuEntry(rb.getString("utils.props"), "switchProps"));
    bar.add(new MenuEntry(rb.getString("utils.stats"), "switchStats"));
    bar.add(new MenuEntry(rb.getString("utils.ldap"), "switchLdap"));
    context.put(Menu.CONTEXT_MENU, bar);

    // for course data mode
    if (MODE_CMDATA.equals(state.getAttribute(STATE_DISPLAY_MODE))) {
      template += "-cmdata";

      ArrayList<String> cmScriptParams = new ArrayList();
      Collections.addAll(cmScriptParams, "-l", "-t");
      String term = (String) state.getAttribute("cmdata-term");
      if (term != null && !term.isEmpty()) Collections.addAll(cmScriptParams, "-w", term);
      context.put("cmdata-termList", runCmScript(state, cmScriptParams));

      if (state.getAttribute("cmdata-type") == null) context.put("cmdata-instructorChecked", true);
    }

    // for final grade submit mode
    else if (MODE_FGS.equals(state.getAttribute(STATE_DISPLAY_MODE))) {
      template += "-fgs";
      context.put("fgs-date", new Date());

      String sisExportPath = ServerConfigurationService.getString("gradebook.sisexport.outdir");
      File pickupDir = new File(sisExportPath);
      if (pickupDir.exists()) {
        context.put("fgs-pickup", sortFilesDesc(pickupDir.listFiles()));
        File doneDir = new File(sisExportPath.replaceFirst("pickup$", "done"));
        context.put("fgs-done", sortFilesDesc(doneDir.listFiles()));
      } else
        state.setAttribute(
            "alertMessage", rb.getFormattedMessage("utils.invalidpath", sisExportPath));

    }

    // for properties display mode
    else if (MODE_PROPS.equals(state.getAttribute(STATE_DISPLAY_MODE))) {
      template += "-props";

      context.put(
          "props-configs", ServerConfigurationService.getInstance().getConfigData().getItems());
    }

    // for stats display mode
    else if (MODE_STATS.equals(state.getAttribute(STATE_DISPLAY_MODE))) {
      template += "-stats";

      Connection connection = null;
      try {
        connection = SqlService.borrowConnection();
        String query = null;
        StringBuffer resultsBuffer = null;
        PreparedStatement queryStatement = null;
        ResultSet queryResult = null;

        query =
            "select count(distinct EID) from SAKAI_SITE_USER,SAKAI_USER_ID_MAP "
                + "where SAKAI_USER_ID_MAP.USER_ID = SAKAI_SITE_USER.USER_ID and SITE_ID not like '~%';";
        queryStatement = connection.prepareStatement(query);
        queryResult = queryStatement.executeQuery();
        if (queryResult.next()) context.put("stats-users", String.valueOf(queryResult.getInt(1)));

        query =
            "select count(distinct EID) from SAKAI_SITE_USER,SAKAI_USER_ID_MAP "
                + "where SAKAI_USER_ID_MAP.USER_ID = SAKAI_SITE_USER.USER_ID and SITE_ID not like '~%' "
                + "and EID like '%@%';";
        queryStatement = connection.prepareStatement(query);
        queryResult = queryStatement.executeQuery();
        if (queryResult.next()) context.put("stats-guests", String.valueOf(queryResult.getInt(1)));

        query =
            "select count(distinct SITE_ID) as 'course sites' from SAKAI_SITE "
                + "where SITE_ID not like '~%' and TYPE='course';";
        queryStatement = connection.prepareStatement(query);
        queryResult = queryStatement.executeQuery();
        if (queryResult.next())
          context.put("stats-courseSites", String.valueOf(queryResult.getInt(1)));

        query =
            "select ssp.VALUE as 'term', count(*) as 'count' from SAKAI_SITE ss, SAKAI_SITE_PROPERTY ssp "
                + "where ss.SITE_ID not like '~%' and ss.TYPE='course' and ss.SITE_ID=ssp.SITE_ID "
                + "and ssp.NAME='term_eid' and not ssp.VALUE like '%\\_%' group by ssp.VALUE "
                + "order by term desc limit 6;";
        queryStatement = connection.prepareStatement(query);
        queryResult = queryStatement.executeQuery();
        Map<String, String> courseSitesByTerm = new LinkedHashMap<String, String>();
        while (queryResult.next()) {
          String xyyz = String.valueOf(queryResult.getInt("term"));
          if (xyyz.length() != 4) {
            state.setAttribute("alertMessage", "Invalid term data");
            continue;
          }
          String term = "";
          switch (xyyz.charAt(3)) {
            case '1':
              term = "January ";
              break;
            case '2':
              term = "Spring ";
              break;
            case '6':
              term = "Summer ";
              break;
            case '8':
              term = "Fall ";
              break;
            default:
              state.setAttribute("alertMessage", "Invalid term identifier");
              break;
          }
          term += " 2" + (Integer.valueOf(xyyz.substring(0, 1)) - 1) + xyyz.substring(1, 3);
          courseSitesByTerm.put(term, String.valueOf(queryResult.getInt("count")));
        }
        context.put("stats-courseSitesByTerm", courseSitesByTerm);

        query =
            "select count(distinct SITE_ID) from SAKAI_SITE where SITE_ID not like '~%' "
                + "and TYPE='collaboration';";
        queryStatement = connection.prepareStatement(query);
        queryResult = queryStatement.executeQuery();
        if (queryResult.next())
          context.put("stats-collabSites", String.valueOf(queryResult.getInt(1)));

      } catch (Exception e) {
        state.setAttribute("alertMessage", e.getMessage());
      } finally {
        try {
          if (connection != null) {
            SqlService.returnConnection(connection);
          }
        } catch (Exception e1) {
        }
      }
    }
    // for properties display mode
    else if (MODE_LDAP.equals(state.getAttribute(STATE_DISPLAY_MODE))) {
      template += "-ldap";
    }

    return template;
  }

  /** Switch to course data mode */
  public void switchCmData(RunData data, Context context) {
    // access the portlet element id to find our state
    String peid = ((JetspeedRunData) data).getJs_peid();
    SessionState state = ((JetspeedRunData) data).getPortletSessionState(peid);

    // go to selected mode
    state.setAttribute(STATE_DISPLAY_MODE, MODE_CMDATA);
  }

  /** Switch to final grade submit mode */
  public void switchFGS(RunData data, Context context) {
    // access the portlet element id to find our state
    String peid = ((JetspeedRunData) data).getJs_peid();
    SessionState state = ((JetspeedRunData) data).getPortletSessionState(peid);

    // go to selected mode
    state.setAttribute(STATE_DISPLAY_MODE, MODE_FGS);
  }

  /** Switch to properties display mode */
  public void switchProps(RunData data, Context context) {
    // access the portlet element id to find our state
    String peid = ((JetspeedRunData) data).getJs_peid();
    SessionState state = ((JetspeedRunData) data).getPortletSessionState(peid);

    // go to selected mode
    state.setAttribute(STATE_DISPLAY_MODE, MODE_PROPS);
  }

  /** Switch to stats display mode */
  public void switchStats(RunData data, Context context) {
    // access the portlet element id to find our state
    String peid = ((JetspeedRunData) data).getJs_peid();
    SessionState state = ((JetspeedRunData) data).getPortletSessionState(peid);

    // go to selected mode
    state.setAttribute(STATE_DISPLAY_MODE, MODE_STATS);
  }

  /** Switch to ldap display mode */
  public void switchLdap(RunData data, Context context) {
    // access the portlet element id to find our state
    String peid = ((JetspeedRunData) data).getJs_peid();
    SessionState state = ((JetspeedRunData) data).getPortletSessionState(peid);

    // go to selected mode
    state.setAttribute(STATE_DISPLAY_MODE, MODE_LDAP);
  }

  private String runCmScript(SessionState state, List<String> scriptParams) {
    String output = "";
    String uvaScriptsRoot =
        ServerConfigurationService.getString("uvaScriptsPath", "/usr/local/sakai/scripts");
    String cmScriptPath = uvaScriptsRoot + "/getcmdata.pl";
    File scriptfile = new File(cmScriptPath);
    if (scriptfile.exists()) {
      scriptParams.add(0, "/usr/bin/perl");
      scriptParams.add(1, cmScriptPath);
      try {
        ProcessBuilder cmScriptPB = new ProcessBuilder(scriptParams);
        cmScriptPB.redirectErrorStream(true);
        Process cmScriptProc = cmScriptPB.start();
        BufferedReader cmIn =
            new BufferedReader(new InputStreamReader(cmScriptProc.getInputStream()));
        output = cmIn.lines().collect(Collectors.joining("\n"));
        if (cmScriptProc.waitFor() > 0) {
          state.setAttribute("alertMessage", output);
          output = "";
        }
      } catch (Exception e) {
        state.setAttribute("alertMessage", e.getMessage());
      }
    } else {
      state.setAttribute("alertMessage", rb.getFormattedMessage("utils.invalidpath", cmScriptPath));
    }

    return output;
  }

  public void doCmData(RunData data, Context context) {
    // access the portlet element id to find our state
    String peid = ((JetspeedRunData) data).getJs_peid();
    SessionState state = ((JetspeedRunData) data).getPortletSessionState(peid);

    String type = data.getParameters().getString("type");
    String term = data.getParameters().getString("term");
    String course = data.getParameters().getString("course");
    String user = data.getParameters().getString("user");
    state.setAttribute("cmdata-type", type);
    state.setAttribute("cmdata-instructorChecked", false);
    state.setAttribute("cmdata-studentChecked", false);
    if (type != null && type.equals("instructors"))
      state.setAttribute("cmdata-instructorChecked", true);
    else if (type != null && type.equals("enrollments"))
      state.setAttribute("cmdata-studentChecked", true);
    state.setAttribute("cmdata-term", term);
    state.setAttribute("cmdata-course", course);
    state.setAttribute("cmdata-user", user);

    List<String> cmScriptArgs = new ArrayList();
    cmScriptArgs.add("-t");
    if (term != null && !term.isEmpty()) Collections.addAll(cmScriptArgs, "-s", term);
    if (course != null && !course.isEmpty()) Collections.addAll(cmScriptArgs, "-c", course);
    if (user != null && !user.isEmpty()) Collections.addAll(cmScriptArgs, "-u", user);

    String output = "";
    if ((user == null || user.isEmpty())
        || (type != null && type.equalsIgnoreCase("instructors"))) {
      List<String> params = new ArrayList<String>(cmScriptArgs);
      params.add("-i");
      output += runCmScript(state, params);
    }
    if (type != null && type.equalsIgnoreCase("enrollments")) {
      List<String> params = new ArrayList<String>(cmScriptArgs);
      params.add("-e");
      output += runCmScript(state, params);
    }
    state.setAttribute("cmdata-output", output);
  }

  public void doCmDataReset(RunData data, Context context) {
    // access the portlet element id to find our state
    String peid = ((JetspeedRunData) data).getJs_peid();
    SessionState state = ((JetspeedRunData) data).getPortletSessionState(peid);

    state.setAttribute("cmdata-type", null);
    state.setAttribute("cmdata-instructorChecked", null);
    state.setAttribute("cmdata-studentChecked", null);
    state.setAttribute("cmdata-term", null);
    state.setAttribute("cmdata-course", null);
    state.setAttribute("cmdata-user", null);
    state.setAttribute("cmdata-output", null);
  }

  public void runLdapQuery(RunData data, Context context) {
    resetLdapData(data, context);
    // access the portlet element id to find our state
    String peid = ((JetspeedRunData) data).getJs_peid();
    SessionState state = ((JetspeedRunData) data).getPortletSessionState(peid);
    String user = data.getParameters().getString("user");
    state.setAttribute("ldap-user", user);
    LdapLookup ldapLookup = ComponentManager.get(LdapLookup.class);
    try {
      List<Map<String, String>> users = ldapLookup.performUidSearch(user);
      if (users != null && users.isEmpty()) {
        state.setAttribute("ldap-error", "Cannot find user with UID of '" + user + "'");
      } else {
        state.setAttribute("ldap-users", users);
      }
    } catch (NamingException ex) {
      state.setAttribute("ldap-users", null);
      // Use ldap-error as the key for issues since alertMessage gets cleared after
      // runLdapQuery finishes
      state.setAttribute("ldap-error", ex.getMessage());
    }
  }

  public void resetLdapData(RunData data, Context context) {
    // access the portlet element id to find our state
    String peid = ((JetspeedRunData) data).getJs_peid();
    SessionState state = ((JetspeedRunData) data).getPortletSessionState(peid);

    state.setAttribute("ldap-user", null);
    state.setAttribute("ldap-users", null);
    state.setAttribute("ldap-error", null);
  }
}
