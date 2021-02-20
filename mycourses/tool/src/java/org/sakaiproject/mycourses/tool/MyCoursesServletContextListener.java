package org.sakaiproject.mycourses.tool;

/*
# mycourses tool properties:
# global setting--override with local setting
#   (via 'admin' account's Sites tool on a user's My Workspace site)
mycourses-includeMyCoursesTool=false

# other properties:
mycourses-myCoursesPath=/usr/local/sakai/content/cm/current-data/all
mycourses-dbDriverName=com.mysql.jdbc.Driver
mycourses-sakaiQuery=select computing_id from mycourses where computing_id = ?


# older properties were retired and scheduled for electro-fragmentization:
# users who are to never get the tool
# tool is deleted if they already have it
mycourses-CLuserIdsToExcludeTool=
# users to have the tool--no effect on other users
# no other actions will be taken for/against other users
#mycourses-CLuserIdsToHaveTool=tms,psg3a
mycourses-CLuserIdsToHaveTool=
# delete the tool if encountered; 'true' lets us cycle having/not having
# the tool; good in concert with mycourses-CLuserIdsToHaveTool
mycourses-CLToolDeletion=true

*/

import java.io.*;
import java.sql.*;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.Observable;
import java.util.Observer;
import javax.servlet.*;
import javax.sql.DataSource;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.sakaiproject.authz.api.AuthzGroup;
import org.sakaiproject.authz.api.AuthzGroupService;
import org.sakaiproject.authz.api.AuthzPermissionException;
import org.sakaiproject.authz.api.GroupAlreadyDefinedException;
import org.sakaiproject.authz.api.GroupIdInvalidException;
import org.sakaiproject.authz.api.GroupNotDefinedException;
import org.sakaiproject.authz.cover.FunctionManager;
import org.sakaiproject.component.cover.ComponentManager;
import org.sakaiproject.component.cover.ServerConfigurationService;
import org.sakaiproject.entity.api.EntityPropertyTypeException;
import org.sakaiproject.entity.api.ResourceProperties;
import org.sakaiproject.event.api.Event;
import org.sakaiproject.event.api.UsageSession;
import org.sakaiproject.event.cover.EventTrackingService;
import org.sakaiproject.event.cover.UsageSessionService;
import org.sakaiproject.exception.*;
import org.sakaiproject.site.api.Site;
import org.sakaiproject.site.api.SitePage;
import org.sakaiproject.site.api.ToolConfiguration;
import org.sakaiproject.site.cover.SiteService;
import org.sakaiproject.tool.api.Placement;
import org.sakaiproject.tool.api.Tool;
import org.sakaiproject.tool.api.ToolManager;
import org.sakaiproject.user.api.User;

public class MyCoursesServletContextListener implements ServletContextListener, Observer {

  private Log M_log = LogFactory.getLog(MyCoursesServletContextListener.class);

  private DataSource dataSource;

  private EventTrackingService ets;

  private SiteService siteService;

  private ToolManager toolManager;

  private AuthzGroupService authzGroupService;

  private Long currentTimeMillis = 0L;

  public void contextInitialized(ServletContextEvent context) {

    // register an Observer with the sakai EventTrackingService
    // register permission

    logInfo("listener contextInitialized() finished");

    EventTrackingService.addObserver(this);
    FunctionManager.registerFunction("mycourses.view");

    return;
  }

  // need to destroy the observer??
  public void contextDestroyed(ServletContextEvent context) {
    EventTrackingService.deleteObserver(this);
    return;
  }

  public void innerUpdate(String userId, String userEid) throws IdUnusedException {

    logDebug("start time: " + ((Long) System.currentTimeMillis()).toString());

    Long startTime = (Long) System.currentTimeMillis();
    Long endTime = startTime;

    boolean showTimeForChanges = true;

    boolean saveSiteFlag = false;

    boolean CLToolDeletionFlag = false;

    // check db for user presence in table
    if (getMyCoursesStatus(userEid) == null) {
      logDebug("user not in mycourses db table--returning");
      return;
    }

    logDebug("start time2: " + ((Long) System.currentTimeMillis()).toString());

    // get sakai.properties variables
    // mycourses-includeMyCoursesTool=false

    // find myworkspace local property

    Site site = null;

    boolean includeMyCoursesTool = false; // default value if no sakai property
    try {
      site = siteService.getSite("~" + userId);
      ResourceProperties rp = site.getProperties();
      try {
        try {
          includeMyCoursesTool = rp.getBooleanProperty("includeMyCoursesTool");
        } catch (EntityPropertyTypeException notBoolean) {
          logWarn("user [" + userId + "] has invalid value for property includeMyCoursesTool");
          throw notBoolean; // non-boolean user property is reported, then logic defers to global
          // value
        }
      } catch (Throwable th) {
        includeMyCoursesTool =
            ServerConfigurationService.getBoolean("mycourses-includeMyCoursesTool", false);
      }
    } catch (IdUnusedException noMyWorkspaceSite) {
      logWarn("user [" + userId + "] has no MyWorkspace site");
      throw noMyWorkspaceSite; // no use continuing without user's MyWorkspace site
    }

    boolean deleteAndExit = !includeMyCoursesTool;
    if (deleteAndExit) {
      logDebug("marking user " + userEid + " for tool deletion and exit");
    }

    // get the mycourses toolid
    toolManager = org.sakaiproject.tool.cover.ToolManager.getInstance();

    SitePage page = null;
    SitePage pageWork = null;
    String pageId = null;
    String pageTitle = null;
    String mycoursesPageId = null;

    Tool foundTool = null;
    String mycoursesToolId = null;

    try {
      foundTool = toolManager.getTool("sakai.mycourses");
      if (foundTool != null) {
        mycoursesToolId = foundTool.getId();
      } else {
        mycoursesToolId = "not found";
      }
    } catch (Exception e) {
      logDebug("could not find toolId");
      e.printStackTrace();
    }
    logDebug("toolId is: " + mycoursesToolId);

    // cleanup old mycourses entries

    String thisToolId = null;
    int toolCount = 0;
    int mycoursesPageCount = 0;

    SitePage homePage = null;

    int homeSitePageToolCount = 0;

    int mycoursesToolCount = 0;

    boolean userHasMycoursesTool = false;

    try {

      // get My Workspace site -- already done around line 335
      // site = siteService.getSite("~" + userId);

      homePage = null;

      // first, clean up any old garbage
      // in the pages of this site
      List pages = site.getPages();
      List thisPagesTools = null;

      ToolConfiguration tconf = null;
      Placement pment = null;
      Tool thisTool = null;
      String thisPageTitle = null;

      // iterate across each page
      for (Iterator spage = pages.iterator(); spage.hasNext(); ) {

        // SAK-5949: despite condiitonal break here and comment to remove only a single "My Courses"
        // page (actual, not synoptic),
        // removing that "break" here and replacing a 2nd instance below with "continue', so to
        // remove all instances.
        // (thinking that some of the replaced logic might have been to work around
        // ConcurrentModificationException)

        pageWork = (SitePage) spage.next();
        pageId = pageWork.getId();
        pageTitle = pageWork.getTitle();
        boolean inHomePage = false;

        // if a standalone sitepage has the tool, delete it:
        if ((pageTitle.equals("My Courses")) || (pageTitle.equals("MyCourses"))) { // fix
          // mis-spelling
          // should be looping through all tools of all pages; used
          // toolId and not titles ...
          userHasMycoursesTool = true;

          // SAK-5949 at 11.2 upgrade:
          // 1. make vvv these vvv lines unconditional and 2. remove item through iterator ...
          spage.remove();
          saveSiteFlag = true;
          // ^^^ ... 1. to avoid setting and using either dead variable deleteAndExit or
          // CLToolDeletionFlag
          // which would risk side-effects elsewhere in code, and 2. to avoid
          // ConcurrentModificationException
          continue;
          // :SAK-5949 at 11.2 upgrade
        }

        if (pageTitle.equals(
            "Overview")) { // SAK-5949: Sakai retitled "Home" page to "Overview", evident at our
          // 11.2 upgrade
          inHomePage = true;
          if (pageWork.getLayout() == SitePage.LAYOUT_DOUBLE_COL) {
            if (homePage == null) {
              homePage = pageWork;
            }
          }
        }

        // get the tool information on this page
        thisPagesTools = pageWork.getTools();
        toolCount = 0;
        mycoursesToolCount = 0;

        // inHomePage set if sitepage title is 'Home'
        // homePage is set if inHomePage and if double col layout
        if (inHomePage && (homePage != null)) {

          // iterate across all of the tools on this particular page
          for (Iterator tpage = thisPagesTools.iterator(); tpage.hasNext(); ) {
            tconf = (ToolConfiguration) tpage.next();

            // placement should tell us how displayed
            pment = (Placement) tconf;
            thisToolId = tconf.getToolId();

            toolCount++;

            // count the number of mycourses tools on this page
            if (thisToolId.equals(mycoursesToolId)) {
              userHasMycoursesTool = true;
              mycoursesToolCount++;
              // new code -- get info
              int[] LH = tconf.parseLayoutHints();
              if (LH != null) {
                Integer row = LH[0];
                Integer col = LH[1];
              }

              if (inHomePage) {
                if (deleteAndExit || CLToolDeletionFlag) {
                  pageWork.removeTool(tconf);
                  saveSiteFlag = true;
                  mycoursesToolCount--;
                  logDebug("removing tool from Home sitepage for user " + userEid);
                  homeSitePageToolCount++;
                }
                break; // stop iterating
              }
            }
          } // end of iterate across each tool on page
        } // end of if inHomePage ...
      } // end of iterate across each page

    } catch (ConcurrentModificationException e) {
      logInfo("ConcurrentModificationException");
      e.printStackTrace();
    } catch (Exception e) {
      logInfo("couldn't get site");
      e.printStackTrace();
    }

    // save if appropriate
    if (saveSiteFlag) {
      try {
        SiteService.save(site);
      } catch (IdUnusedException e) {
        logInfo("got IdUnusedException");
      } catch (PermissionException e) {
        logDebug("got PermissionException for userEid: " + userEid);
      }
    }

    // exit if tool exists somewhere else in My Workspace
    if (mycoursesToolCount > 0) {
      logDebug("end time: " + ((Long) System.currentTimeMillis()).toString());
      return;
    }

    if (saveSiteFlag) { // alternate between add/remove tool
      logDebug("end time: " + ((Long) System.currentTimeMillis()).toString());
      if (showTimeForChanges) {
        endTime = (Long) System.currentTimeMillis();
        logInfo(
            "removal of tool for user: "
                + userEid
                + " took: "
                + ((Long) (endTime - startTime)).toString()
                + " milliseconds");
      }
      return;
    }

    if (deleteAndExit) { // for excluded users
      logDebug("end time: " + ((Long) System.currentTimeMillis()).toString());
      return;
    }

    if (userHasMycoursesTool) {
      logDebug("end time: " + ((Long) System.currentTimeMillis()).toString());
      return;
    }

    logDebug("mid time: " + ((Long) System.currentTimeMillis()).toString());

    saveSiteFlag = false; // reset for possible save later

    // add tool to site if it isn't there yet:

    SitePage newSitePage = null;
    ToolConfiguration newPageTC = null;
    ToolConfiguration homePageTC = null;

    // starts as null, so will always be true
    if (mycoursesPageId == null) {

      try {
        foundTool = null;

        foundTool = toolManager.getTool("sakai.mycourses");
        if (foundTool != null) {

          String toolId = foundTool.getId();
          String toolTitle = foundTool.getTitle();
          logDebug("found toolId: " + toolId + ", title: " + toolTitle);
          if (homePage != null) {
            String column = ",1"; // assume double column format
            if (homePage.getLayout() != SitePage.LAYOUT_DOUBLE_COL) {
              column = ",0"; // change to single column format
            }

            // from AZ
            // push layoutHints for all 2nd col (col 1) tools down 1
            // row
            Integer row = 0;
            for (ToolConfiguration tc : (List<ToolConfiguration>) homePage.getTools(1)) {
              row++;
              // String LH = row.toString() + ",1";
              String LH = row.toString() + column;
              tc.setLayoutHints(LH);
            }
            // end of from AZ
            row *= 2; // for next moveUp() operation(s);
            // used to be just 'row++;' ... instead,
            // multiply by 2 to make certain enough moves are done
            // to reach top of right-hand column (drs8h-ok;
            // wdn5e-not)
            // necessary or tool will be under 1st tool in col 1
            logDebug("rows to move are: " + row.toString());

            homePageTC = homePage.addTool(toolId); // add tool to
            // bot of 1st
            // col

            homePageTC.setTool(toolId, toolManager.getTool(toolId));
            homePageTC.setTitle(toolTitle);
            // homePageTC.setLayoutHints("0,1"); // set at top row
            homePageTC.setLayoutHints("0" + column); // set at top row

            logDebug("Layout Hints are: " + homePageTC.getLayoutHints());

            row++; // special fix for wdn5e problem
            for (int j = 0; j < row; j++) {
              homePageTC.moveUp(); // move up by home sitePage
              // tool count
              // (top of col 1 from bot of col 0?)
            }
            SiteService.save(site); // done below

            saveSiteFlag = true; // used below
            logDebug("added tool to homePage site");
          }
        } else {
          logInfo("Could not find toolId and add it to site");
        }

      } catch (Exception e) {
        logInfo("got addtool exception");
        e.printStackTrace();
      }
    } // end of if (mycoursesPageId == null)

    // change text of tool and save it if nec
    // newPageTC has the tool config

    // save if appropriate
    if (saveSiteFlag) {
      try {
        SiteService.save(site);
      } catch (IdUnusedException e) {
        logInfo("got IdUnusedException");
      } catch (PermissionException e) {
        logDebug("got PermissionException for userEid: " + userEid);
      }
    }

    if (saveSiteFlag) {
      if (showTimeForChanges) {
        endTime = (Long) System.currentTimeMillis();
        logInfo(
            "add of tool for user: "
                + userEid
                + " took: "
                + ((Long) (endTime - startTime)).toString()
                + " milliseconds");
      }
    }
    logDebug("end time: " + ((Long) System.currentTimeMillis()).toString());
    logDebug("listener update() finished");
  } // end of public void innerUpdate

  // call evals db and determine status
  private String getMyCoursesStatus(String userEid) {
    logDebug("start db time: " + ((Long) System.currentTimeMillis()).toString());

    logDebug("in getEvalsStatus, checking on userEid: " + userEid);

    String dbDriverName = ServerConfigurationService.getString("mycourses-dbDriverName", "");
    // String dbDriverName = "com.mysql.jdbc.Driver";

    String computing_id = null;

    // used for case stmt to tell us what jdbc op we were on
    Integer trystep = 0;
    logDebug("trystep: " + trystep.toString());

    Connection conn = null;

    dataSource = (DataSource) ComponentManager.get(DataSource.class);

    PreparedStatement sakaiPstmt = null;
    ResultSet sakaiRs = null;

    try {

      // register the driver
      trystep = 1;
      logDebug("trystep: " + trystep.toString());
      Class.forName(dbDriverName);

      // Get a connection to the database
      trystep = 2;
      logDebug("trystep: " + trystep.toString());
      conn = dataSource.getConnection();

      // Get a statement object initialized
      trystep = 3;

      logDebug("trystep: " + trystep.toString());

      String sakaiQuery = ServerConfigurationService.getString("mycourses-sakaiQuery", "");
      // String sakaiQuery =
      // "select computing_id from mycourses where computing_id = ?";

      trystep = 4;
      logDebug("trystep: " + trystep.toString());
      sakaiPstmt = conn.prepareStatement(sakaiQuery);
      sakaiPstmt.setString(1, userEid);

      trystep = 5;
      logDebug("trystep: " + trystep.toString());
      sakaiRs = sakaiPstmt.executeQuery();

      trystep = 6;
      logDebug("trystep: " + trystep.toString());
      while (sakaiRs.next()) {
        computing_id = sakaiRs.getString(1);
        break;
      }

    } catch (Exception e) {

      switch (trystep) {
        case 1:
          logInfo("getEvalsStatus can't register to the db");
          break;
        case 2:
          logInfo("getEvalsStatus db login failed");
          break;
        case 3:
          logInfo("getEvalsStatus can't create db statement");
          break;
        case 4:
          logInfo("getEvalsStatus can't prepare db statement");
          break;
        case 5:
          logInfo("getEvalsStatus can't execute db statement");
          break;
        case 6:
          logInfo("getEvalsStatus can't read db results");
          break;
      }
      e.printStackTrace();
    } finally {
      try {
        sakaiRs.close();
        sakaiPstmt.close();
        conn.close();
      } catch (Exception e) {
        logInfo("Unable to close sakaiRs, sakaiPstmt or conn for db access");
        e.printStackTrace();
      }
    }

    logDebug("end db time: " + ((Long) System.currentTimeMillis()).toString());

    return (computing_id);
  }

  /*
   * vvvvv code adapted from BaseSiteService.java vvvvv commented out for now.
   * need to figure out how to get to or otherwise implement
   * authzGroupService(), which is abstract in the example class
   * BaseSiteService.java
   */

  private AuthzGroup getAuthzGroup(String userId) {
    AuthzGroup auth = null;

    if (userId == null) {
      logDebug("userId is null ... returning");
      return null;
    }
    String ref = "/site/~" + userId;

    try {
      auth = authzGroupService.getAuthzGroup(ref); // as above
    } catch (GroupNotDefinedException un) {
      // see if there's a new site AuthzGroup template
      AuthzGroup template = null;
      try {
        logDebug("FIXUP: trying for template 1 ...");
        template = authzGroupService.getAuthzGroup("!site.user");
      } catch (GroupNotDefinedException un2) {
        try {
          logDebug("FIXUP: trying for template 2 ...");
          // if the template is not defined, try the fall back
          // template
          template = authzGroupService.getAuthzGroup("!site.template");
        } catch (GroupNotDefinedException un3) {
        }
      }

      if (template == null) {
        logDebug("FIXUP: retrying (simple) AuthzGroup call again ...");
        try {
          // a second try might do it?
          auth = authzGroupService.addAuthzGroup(ref);
        } catch (GroupIdInvalidException giie) {
        } catch (GroupAlreadyDefinedException gade) {
        } catch (AuthzPermissionException ape) {
        }
      } else {
        logDebug("FIXUP: retrying AuthzGroup call with added template parms ...");
        try {
          // or a more elaborate call?
          auth = authzGroupService.addAuthzGroup(ref, template, userId);
        } catch (GroupIdInvalidException giie) {
          logDebug("FIXUP: ... still unsuccessful ...");
        } catch (GroupAlreadyDefinedException gade) {
          logDebug("FIXUP: ... still unsuccessful ...");
        } catch (AuthzPermissionException ape) {
          logDebug("FIXUP: ... still unsuccessful ...");
        }
      }
    }
    return auth;
  }

  /* ^^^^^ code adapted from BaseSiteService.java ^^^^^ */

  public void logWarn(String msg) {
    if (M_log.isWarnEnabled()) {
      if (msg.length() > 8) {
        if (msg.substring(0, 9).equals("MYCOURSES")) {
          M_log.warn(msg);
        } else {
          M_log.warn("MYCOURSES " + msg);
        }
      }
    }
    return;
  }

  public void logInfo(String msg) {
    if (M_log.isInfoEnabled()) {
      if (msg.length() > 8) {
        if (msg.substring(0, 9).equals("MYCOURSES")) {
          M_log.info(msg);
        } else {
          M_log.info("MYCOURSES " + msg);
        }
      }
    }
    return;
  }

  public void logDebug(String msg) {
    if (M_log.isDebugEnabled()) {
      if (msg.length() > 8) {
        if (msg.substring(0, 9).equals("MYCOURSES")) {
          M_log.debug(msg);
        } else {
          M_log.debug("MYCOURSES" + " " + msg);
        }
      }
    }
    return;
  }

  // called by the ETS--we do not call ...
  public void update(Observable o, Object arg) {
    try {
      Event event = (Event) arg;

      String eventUserId = "";
      String eventUserEid = "";
      String eventServer = "";
      UsageSession eventSession = UsageSessionService.getSession(event.getSessionId());
      if (eventSession != null) { // will be null for mailarchive event,
        // maybe unknown others
        eventUserId = eventSession.getUserId();
        eventUserEid = eventSession.getUserEid();
        eventServer = eventSession.getServer();
      }

      String currentServer = ServerConfigurationService.getString("serverId", "");

      if (M_log.isDebugEnabled()) {
        String currentUserId = "";
        String currentUserEid = "";
        String clInstance = "";
        try {
          currentUserId = org.sakaiproject.user.cover.UserDirectoryService.getCurrentUser().getId();
          currentUserEid =
              org.sakaiproject.user.cover.UserDirectoryService.getCurrentUser().getEid();
          String parts[] = this.toString().split("@");
          if (parts.length > 0) {
            clInstance = parts[parts.length - 1];
          }
        } catch (Throwable preparingDebug) {
        } finally {
          logDebug(
              "cl=["
                  + clInstance
                  + "]"
                  + " current (userId=["
                  + currentUserId
                  + "]"
                  + " userEid=["
                  + currentUserEid
                  + "]"
                  + " server=["
                  + currentServer
                  + "] ),  "
                  + " event ( userId=["
                  + eventUserId
                  + "]"
                  + " userEid=["
                  + eventUserEid
                  + "]"
                  + " server=["
                  + eventServer
                  + "]"
                  + " resource=["
                  + event.getResource()
                  + "] ),  "
                  + " event=["
                  + event.toString()
                  + "]"
                  + " (partial stacktrace follows)");
        }
        try {
          StackTraceElement elements[] = Thread.currentThread().getStackTrace();
          for (int i = 0; i < elements.length; i++) {
            if ("update".equals(elements[i].getMethodName())
                || "postEvent".equals(elements[i].getMethodName())
                || "doGet".equals(elements[i].getMethodName())) {
              logDebug(elements[i].toString());
            }
          }
        } catch (Throwable printingStack) {
        }
      }

      if ((eventServer == null) // prob from mailarchive or other event
          // without an associted session
          || "".equals(eventServer)
          || !eventServer.equals(currentServer)) {
        logDebug(
            "update() returning:  doesn't handle event from another server=[" + eventServer + "]");
        return;
      }

      String userId = null;
      String userEid = null;
      if ("sutool.login".equals(event.getEvent())) {
        User user =
            org.sakaiproject.user.cover.UserDirectoryService.getInstance()
                .getUser(event.getResource());
        userId = user.getId();
        userEid = user.getEid();
      } else if ("user.login".equals(event.getEvent())
          || ("user.login.container".equals(event.getEvent()))) {
        userId = eventUserId;
        userEid = eventUserEid;
      } else {
        logDebug("update() returning:  doesn't handle event " + event.getEvent());
        return;
      }

      if ((userId == null) || (userEid == null)) {
        logWarn("update() returning:  userId=[" + userId + "] userEid=[" + userEid + "]");
        return;
      }

      innerUpdate(userId, userEid);

    } catch (Throwable throughoutMethod) {
      logInfo("update() returning:  caught exception " + throughoutMethod);
    }
  }
}
