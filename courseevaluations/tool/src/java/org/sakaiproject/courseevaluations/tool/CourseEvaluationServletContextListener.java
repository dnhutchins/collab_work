package org.sakaiproject.courseevaluations.tool;

import java.io.*;
import java.sql.*;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Observable;
import java.util.Observer;
import java.util.Set;
import java.util.TimeZone;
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
import org.sakaiproject.authz.api.Role;
import org.sakaiproject.authz.cover.FunctionManager;
import org.sakaiproject.component.cover.ComponentManager;
import org.sakaiproject.component.cover.ServerConfigurationService;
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

public class CourseEvaluationServletContextListener implements ServletContextListener, Observer {

  private static Log M_log = LogFactory.getLog(CourseEvaluationServletContextListener.class);

  private DataSource dataSource;

  private EventTrackingService ets;

  private SiteService siteService;

  private ToolManager toolManager;

  private AuthzGroupService authzGroupService;

  private static final String legacyPageName = "Course Evaluations (Legacy)";
  private static final String legacyPageActiveName = "Course Evaluations ACTIVE (Legacy)";

  public void contextInitialized(ServletContextEvent context) {

    // register an Observer with the sakai EventTrackingService
    // register permission

    authzGroupService = (AuthzGroupService) ComponentManager.get(AuthzGroupService.class);

    EventTrackingService.addObserver(this);
    FunctionManager.registerFunction("courseevals.view");

    logInfo("COURSEEVALUATIONS listener contextInitialized() finished");

    return;
  }

  // need to destroy the observer??
  public void contextDestroyed(ServletContextEvent context) {
    EventTrackingService.deleteObserver(this);
    return;
  }

  // called by the ETS--we do not call ...
  public void innerUpdate(String userId, String userEid) throws IdUnusedException {

    String evalsStatusUserEid = null;
    String evalsStatusStartStopTime = null;

    // do a db check to see if there is any eval-assoc record
    // IF NO RECORD, disallow function and exit

    List evalsStatus = getEvalsStatus(userEid);

    Iterator esi = evalsStatus.iterator();

    if (esi.hasNext()) evalsStatusUserEid = (String) esi.next();
    if (esi.hasNext()) evalsStatusStartStopTime = (String) esi.next();

    if ((evalsStatusUserEid == null) // if null, hide evals link
        || (evalsStatusUserEid.equals("")) // if empty string (should not happen)
    ) {
      try {

        if ((userEid == null) || userEid.equals("")) {
          logInfo(
              "COURSEEVALUATIONS user not in evals table--userEid is null or null-string--exiting");
          return;
        }

        AuthzGroup auth = null;
        auth = getAuthzGroup(userId);
        if (auth == null) {
          logInfo(
              "COURSEEVALUATIONS user not in evals table--auth is null; userEid is "
                  + userEid
                  + "; userId is "
                  + userId
                  + "--exiting");
          return;
        }

        Role role = auth.getUserRole(userId);
        if (role == null) {
          logInfo(
              "COURSEEVALUATIONS user not in evals table--role is null; auth is non-null; userEid is "
                  + userEid
                  + "; userId is "
                  + userId
                  + "--exiting");
          return;
        }

        Set allowed = role.getAllowedFunctions();

        boolean haveFunction = false;

        for (Object a : allowed) {
          logDebug("COURSEEVALUATIONS allowed1");
          if (a.equals("courseevals.view")) {
            haveFunction = true;
            break;
          }
        }

        if (haveFunction == true) {
          role.disallowFunction("courseevals.view");
          authzGroupService.save(auth);
          logDebug("COURSEEVALUATIONS denying courseevaluations tool");
        }
      } catch (GroupNotDefinedException gnde) {
        logInfo("GroupNotDefinedException:");
        gnde.printStackTrace();
      } catch (AuthzPermissionException ape) {
        logInfo("AuthzPermissionException:");
        ape.printStackTrace();
      } catch (Exception e) {
        logInfo("(Other)Exception:");
        e.printStackTrace();
      }

      return;

    } else {
      // got a positive result from evals getEvalsStatus() call--continuing
    }

    // use the evals status data just acquired
    // would not be here unless link is to be displayed

    try {
      toolManager = org.sakaiproject.tool.cover.ToolManager.getInstance();
    } catch (Exception e) {
      logInfo("Unable to getInstance() from ToolManager - returning");
      e.printStackTrace();
      return;
    }

    // set/reset the permission ... must always do this,
    // because they might have the tool and we often need to turn it OFF
    AuthzGroup auth = null;
    try {
      auth = getAuthzGroup(userId);
    } catch (Exception e) {
      logInfo(
          "Unable to getAuthzGroup() on userId "
              + userId
              + " which has userEid = "
              + userEid
              + " - returning");
      e.printStackTrace();
      return;
    }

    Integer locex = 0;
    Role role = null;
    Set allowed = null;

    try {
      role = auth.getUserRole(userId);
      locex = 1;
      allowed = role.getAllowedFunctions();
    } catch (Exception e) {
      logInfo(
          "Unable to getUserRole() or getAllowedFunctions() "
              + "on userId "
              + userId
              + " which has userEid = "
              + userEid
              + " and locex = "
              + locex.toString()
              + " - returning");
      e.printStackTrace();
      return;
    }

    Boolean saveSiteFlag = false;

    Site site = null;
    SitePage page = null;
    SitePage pageWork = null;
    String pageId = null;
    String pageTitle = null;
    String evalsPageId = null;

    Tool foundTool = null;
    String evalsToolId = null;

    try {
      foundTool = toolManager.getTool("sakai.courseevaluations");

      if (foundTool != null) {
        evalsToolId = foundTool.getId();
      } else {
        evalsToolId = "not found";
      }
    } catch (Exception e) {
      logInfo("COURSEEVALUATIONS could not find toolId--returning");
      e.printStackTrace();
      return;
    }
    logDebug("COURSEEVALUATIONS Evals toolId is: " + evalsToolId);

    String thisToolId = null;
    int toolCount = 0;
    int evalsToolCount = 0;
    int evalsPageCount = 0;
    String[] evalsToolIds = {"sakai.courseevaluations"};
    try {

      try {
        site = siteService.getSite("~" + userId);
      } catch (Exception e) {
        logInfo("Could not get site - returning");
        e.printStackTrace();
        return;
      }

      // first, clean up any old garbage
      List pages = null;
      try {
        pages = site.getPages();
      } catch (Exception e) {
        logInfo("Could not getPages() for site - returning");
        e.printStackTrace();
        return;
      }
      List thisPagesTools = null;
      ToolConfiguration tconf = null;
      Placement pment = null;
      Tool thisTool = null;
      String thisPageTitle = null;

      // keep track of pages to remove and do removal after loop
      // to avoid ConcurrentModificationException
      List<SitePage> pagesToRemove = new ArrayList<SitePage>();

      for (Iterator spage = pages.iterator(); spage.hasNext(); ) {

        boolean isEvalsPage = false;

        try {
          pageWork = (SitePage) spage.next();
          pageId = pageWork.getId();
          pageTitle = pageWork.getTitle();
        } catch (Exception e) {
          logInfo("Could not get next sitepage, sitepageId() or sitetitle - returning");
          M_log.error("caught exception while accessing page: ", e);
          e.printStackTrace();
          return;
        }

        logDebug("COURSEEVALUATIONS  pageid: " + pageId + ", title: " + pageTitle);
        try {
          thisPagesTools = pageWork.getTools();
        } catch (Exception e) {
          logInfo("Could not get next sitepage's tools - returning");
          e.printStackTrace();
          return;
        }
        toolCount = 0;
        evalsToolCount = 0;

        for (Iterator tpage = thisPagesTools.iterator(); tpage.hasNext(); ) {

          // note: tconf will inherit getToolId from Placement
          try {
            tconf = (ToolConfiguration) tpage.next();
            pment = (Placement) tconf;
            thisToolId = tconf.getToolId();
          } catch (Exception e) {
            logInfo("Could not get sitepage's tconf, pment or toolId - returning");
            e.printStackTrace();
            return;
          }

          toolCount++;

          // count the number of evals tools on this page
          if (thisToolId.equals(evalsToolId)) {
            evalsToolCount++;
            isEvalsPage = true;

            // new code -- needed to avoid 'unknown title' problem
            if (evalsToolCount == 1) {
              try {
                if (tconf.getTitle() != "Course Evaluations") {
                  tconf.setTitle("Course Evaluations");
                  saveSiteFlag = true;
                }
              } catch (Exception e) {
                logInfo("Could not get/set sitepage's title - returning");
                e.printStackTrace();
                return;
              }
            }
          }

          // delete this tool from the page if more than one
          if (evalsToolCount > 1) {
            try {
              pageWork.removeTool(tconf);
            } catch (Exception e) {
              logInfo("Could not remove tool from sitepage - returning");
              e.printStackTrace();
              return;
            }
            logInfo("removing an evals tool instance");
            saveSiteFlag = true;
            toolCount--; // reduce number of tools for this pg
            continue;
          }

          // if this is the first evals tool found ;
          // count this page as an 'evals page' and
          // set the title properly
          try {
            if (isEvalsPage && evalsToolCount == 1) {
              evalsPageCount++;
              thisPageTitle = pageWork.getTitle();
              if ((thisPageTitle == null) || thisPageTitle.equals("")) {
                pageWork.setTitleCustom(true);
                pageWork.setTitle(legacyPageActiveName);
                saveSiteFlag = true;
              } else {
                if (thisPageTitle.equals(legacyPageName)
                    || thisPageTitle.equals(legacyPageActiveName)) {
                  // already correct--do nothing
                } else {
                  if (thisPageTitle.equals("Course Evaluations Active")
                      || pageTitle.equals("Course Evaluations ACTIVE")) {
                    pageWork.setTitleCustom(true);
                    pageWork.setTitle(legacyPageActiveName);
                    saveSiteFlag = true;
                  } else if (thisPageTitle.equals("Course Evaluations")) {
                    pageWork.setTitleCustom(true);
                    pageWork.setTitle(legacyPageName);
                    saveSiteFlag = true;
                  } else { // something weird--force title to be correct
                    pageWork.setTitleCustom(true);
                    pageWork.setTitle(legacyPageActiveName);
                    saveSiteFlag = true;
                  }
                }
              }
            }
          } catch (Exception e) {
            logInfo("Could not get/set sitepage title (2) - returning");
            e.printStackTrace();
            return;
          }
        }

        // if toolcount == 0 and pageTitle equals "Course Eval
        // then get rid of it
        if (isEvalsPage && toolCount == 0) {
          if (pageTitle.startsWith("Course Evaluations")) {
            if (!pagesToRemove.contains(pageWork)) pagesToRemove.add(pageWork);
            continue;
          }
        }

        // if then is the 2nd or greater evals page, delete it
        // unless there are multiple tools on the page
        if (evalsPageCount > 1 && isEvalsPage) {
          if (toolCount == 1) { // KILL IT!!
            if (!pagesToRemove.contains(pageWork)) pagesToRemove.add(pageWork);
          } else { // Merely bitch about it
            logInfo("did not remove page from site: " + "has " + toolCount + " tools");
          }
        }
      }

      // remove pages as determined above
      if (pagesToRemove.size() > 0) {
        for (SitePage pageToRemove : pagesToRemove) {
          try {
            site.removePage(pageToRemove);
            if (pageToRemove == null) {
              logInfo("removing null page from home site of " + userEid);
            } else {
              logInfo(
                  "removing page from home site of "
                      + userEid
                      + ": "
                      + pageToRemove.getId()
                      + " / "
                      + pageToRemove.getTitle());
            }
          } catch (Exception e) {
            if (pageToRemove == null) {
              M_log.error(
                  "Could not remove null sitepage from home site of " + userEid + " - skipping", e);
            } else {
              M_log.error(
                  "Could not remove "
                      + pageToRemove.getId()
                      + " / "
                      + pageToRemove.getTitle()
                      + " from home site of "
                      + userEid
                      + " - skipping",
                  e);
            }
            continue;
          }
        }
        logInfo("removed duplicate & empty evals pages from worksite of " + userEid);
        saveSiteFlag = true;
      }

      // continue with old code
      // get the my workspace worksite for this user

      try {
        pages = site.getPages();
      } catch (Exception e) {
        logInfo("Could not get all sitepages (2) - returning");
        e.printStackTrace();
        return;
      }
      for (Iterator spage = pages.iterator(); spage.hasNext(); ) {
        try {
          pageWork = (SitePage) spage.next();
          pageId = pageWork.getId();
          pageTitle = pageWork.getTitle();
        } catch (Exception e) {
          logInfo("Could not get a sitepage, Id or title (2) - returning");
          e.printStackTrace();
          return;
        }
        logDebug("COURSEEVALUATIONS existing pageid: " + pageId + ", title: " + pageTitle);

        // might be either title, from last login
        if (pageId != null) {
          if (pageTitle.equals("Course Evaluations")
              || pageTitle.equals(legacyPageName)
              || pageTitle.equals("Course Evaluations Active")
              || pageTitle.equals("Course Evaluations ACTIVE")
              || pageTitle.equals(legacyPageActiveName)) {
            // only work on pages containing legacy tool
            boolean hasLegacyTool = false;
            try {
              List<ToolConfiguration> ptools = pageWork.getTools();
              for (ToolConfiguration ptool : ptools) {
                String tId = ptool.getToolId();
                if (tId.equals("sakai.courseevaluations")) {
                  hasLegacyTool = true;
                  break;
                }
              }
            } catch (Exception e) {
              // don't care?
            }
            if (hasLegacyTool) evalsPageId = pageId;
          }
        } else {
          logDebug("COURSEEVALUATIONS pageId is null for some reason ...");
        }
      }

      // } catch (IdUnusedException e) { // never thrown now
      //	System.out.println("got IdUnusedException");
      //	e.printStackTrace();
      //	return;
    } catch (Exception e) {
      // assume we are not in a site then and do something about it
      System.out.println("couldn't get site (0) - returning");
      e.printStackTrace();
      return;
    }

    // add tool to site if it isn't there yet:

    SitePage newSitePage = null;
    ToolConfiguration newPageTC = null;
    if (evalsPageId == null) {
      try {
        foundTool = null;

        foundTool = toolManager.getTool("sakai.courseevaluations");
        if (foundTool != null) {

          String toolId = foundTool.getId();
          String toolTitle = foundTool.getTitle();
          logDebug("COURSEEVALUATIONS found toolId: " + toolId + ", title: " + toolTitle);

          newSitePage = site.addPage(); // add a generic page
          newPageTC = newSitePage.addTool(toolId);

          if ((evalsStatusStartStopTime == null) || (evalsStatusStartStopTime.equals(""))) {
            newSitePage.setTitleCustom(true);
            newSitePage.setTitle(legacyPageName);
            newPageTC.setTitle("Course Evaluations");
            logInfo("COURSEEVALUATIONS: setting evals tool title for first-time user (a)");
            logDebug("COURSEEVALUATIONS 0: page title set to 'Course Evaluations'");
          } else {
            newSitePage.setTitleCustom(true);
            newSitePage.setTitle(legacyPageActiveName);
            newPageTC.setTitle("Course Evaluations");
            logInfo("COURSEEVALUATIONS: setting evals tool title for first-time user (b)");
            logDebug("COURSEEVALUATIONS 0: page title set to 'Course Evaluations ACTIVE'");
          }
          evalsPageId = newSitePage.getId(); // needed below
          saveSiteFlag = true; // used below
          logDebug("COURSEEVALUATIONS added tool and sitepage to site");

        } else {
          logInfo("COURSEEVALUATIONS Could not find toolId and add it to site");
        }

      } catch (Exception e) {
        logInfo("COURSEEVALUATIONS got addtool exception");
        e.printStackTrace();
        return;
      }
    }

    // change text of tool and save it if nec
    // newPageTC has the tool config
    try {
      if (evalsPageId != null) {
        try {
          page = site.getPage(evalsPageId);
        } catch (Exception e) {
          logInfo("tried to getPage() (for a non-null pageId) which failed - returning");
          e.printStackTrace();
          return;
        }
        String evalsPageTitle = page.getTitle();

        logDebug("COURSEEVALUATIONS page title: " + evalsPageTitle);

        // for pre-existing pages using the old style
        if (evalsPageTitle.equals("Course Evaluations Active")
            || evalsPageTitle.equals("Course Evaluations ACTIVE")) {
          try {
            page.setTitleCustom(true);
            page.setTitle(legacyPageActiveName);
            saveSiteFlag = true;
          } catch (Exception e) {
            logInfo("Exception trying to setTitle() - returning");
            e.printStackTrace();
            return;
          }
        }

        if ((evalsStatusStartStopTime == null) || (evalsStatusStartStopTime.equals(""))) {
          if ((evalsPageTitle.equals("Course Evaluations Active"))
              || (evalsPageTitle.equals("Course Evaluations ACTIVE"))
              || evalsPageTitle.equals("Course Evaluations")
              || evalsPageTitle.equals(legacyPageActiveName)) {
            try {
              page.setTitleCustom(true);
              page.setTitle(legacyPageName);
              saveSiteFlag = true;
            } catch (Exception e) {
              logInfo("Exception trying to setTitle() (2) - returning");
              e.printStackTrace();
              return;
            }
          }
        } else { // not null--must be 'active' for students
          int eSSTEnd = evalsStatusStartStopTime.length();
          String eSSTActive = evalsStatusStartStopTime.substring(0, 1);

          if (eSSTEnd > 1) { // not just 'a' ('active')?

            String eSSTFlag = evalsStatusStartStopTime.substring(1, 2);
            String eSSTTime = evalsStatusStartStopTime.substring(2, eSSTEnd);
            if (eSSTFlag.equals("e")) {
              // get time now and compare to eSSTTime
              // REMOVE tool is past that time (23:59:59)
              Date currentTime = new Date();
              DateFormat dfm = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
              dfm.setTimeZone(TimeZone.getTimeZone("US/Eastern"));
              String dateTimeString = dfm.format(currentTime);
              String timeString = dateTimeString.substring(11, 19);
              logDebug("COURSEEVALUATIONS " + eSSTTime + " " + timeString);
              if (timeString.compareTo(eSSTTime) > 0) {
                logDebug(
                    "COURSEEVALUATIONS user "
                        + userEid
                        + " time for evals has expired for today--removing tool");

                AuthzGroup auth2 = null;
                try {
                  auth2 = getAuthzGroup(userId);
                } catch (Exception e) {
                  logInfo("Get getAuthzGroup() exception for userId " + userId + ", returning");
                  e.printStackTrace();
                  return;
                }

                try {
                  Role role2 = auth2.getUserRole(userId);
                  Set allowed2 = role2.getAllowedFunctions();

                  boolean haveFunction = false;

                  for (Object a : allowed2) {
                    logDebug("COURSEEVALUATIONS allowed2: " + a);
                    if (a.equals("courseevals.view")) {
                      haveFunction = true;
                      break;
                    }
                  }

                  if (haveFunction == true) {
                    role2.disallowFunction("courseevals.view");
                    authzGroupService.save(auth2);
                    logDebug("COURSEEVALUATIONS denying courseevals tool");
                  }
                } catch (GroupNotDefinedException gnde) {
                  logInfo("Got GroupNotDefinedException - returning");
                  gnde.printStackTrace();
                } catch (AuthzPermissionException ape) {
                  logInfo("Got AuthzPermissionException - returning");
                  ape.printStackTrace();
                } catch (Exception e) {
                  logInfo("Got Exception (time) - returning");
                  e.printStackTrace();
                }

                return;

              } else { // tool should remain visible
                // set title to trigger the next 'if' stmt
                try {
                  page.setTitleCustom(true);
                  page.setTitle(legacyPageActiveName);
                  saveSiteFlag = true;
                  logDebug("COURSEEVALUATIONS page title set to 'Course Evaluations ACTIVE'");
                } catch (Exception e) {
                  logInfo("Got Exception setting title to ACTIVE - returning");
                  e.printStackTrace();
                  return;
                }
              } // end of if (timeString ...
            }
          } // end of 'a...' testing

          if (evalsPageTitle.equals("Course Evaluations")
              || evalsPageTitle.equals(legacyPageName)) {
            try {
              page.setTitleCustom(true);
              page.setTitle(legacyPageActiveName);
              saveSiteFlag = true;
              logDebug("COURSEEVALUATIONS page title set to 'Course Evaluations ACTIVE'");
            } catch (Exception e) {
              logInfo("Got Exception setting title for instructor - returning");
              e.printStackTrace();
              return;
            }
          }
        }
        logDebug(
            "COURSEEVALUATIONS set page title; evalsPageTitle is: "
                + page.getTitle()
                + ", saveSiteFlag is: "
                + saveSiteFlag.toString());
      } else {
        logDebug("COURSEEVALUATIONS evalsPageId not set");
      }
    } catch (Exception e) {
      logInfo("Unable to change text of tool for some reason - returning");
      e.printStackTrace();
      return;
    }

    // save if appropriate
    if (saveSiteFlag == true) {
      try {
        SiteService.save(site);
      } catch (IdUnusedException e) {
        logDebug("Unable to save changed site data (IdUnusedException) for userEid: " + userEid);
        e.printStackTrace();
        return;
      } catch (PermissionException e) {
        logDebug("Unable to save changed site data (PermissionException) for userEid: " + userEid);
        e.printStackTrace();
        return;
      } catch (Exception e) {
        logInfo("Unable to save changed site data (general exception) - returning");
        e.printStackTrace();
        return;
      }
    }

    // allow function display if user needs it
    // remember, we are at this point if they are
    // present in the mysql evals table

    boolean hasFunction = false;

    for (Object a : allowed) {
      logDebug("COURSEEVALUATIONS allowed3: " + a);
      if (a.equals("courseevals.view")) {
        hasFunction = true;
        break;
      }
    }

    if (hasFunction == false) {
      try {
        role.allowFunction("courseevals.view");
        authzGroupService.save(auth);
        logDebug("COURSEEVALUATIONS update() allowed function");
      } catch (GroupNotDefinedException gnde) {
        logInfo("Unable to grant function (GroupNotDefinedException) - returning");
        gnde.printStackTrace();
        return;
      } catch (AuthzPermissionException ape) {
        logInfo("Unable to grant function (AuthzPermissionException) - returning");
        ape.printStackTrace();
        return;
      } catch (Exception e) {
        logInfo("Unable to grant function (Exception) - returning");
        e.printStackTrace();
        return;
      }
    }

    logDebug("COURSEEVALUATIONS listener update() finished");
    return;
  }

  // call evals db and determine status

  private List getEvalsStatus(String userEid) {

    logDebug("COURSEEVALUATIONS in getEvalsStatus, checking on userEid: " + userEid);

    String dbDriverName = ServerConfigurationService.getString("evals-dbDriverName", "");

    String computing_id = null;
    String start_stop_time = null;

    // used for case stmt to tell us what jdbc op we were on
    Integer trystep = 0;
    logDebug("COURSEEVALUATIONS trystep: " + trystep.toString());

    Connection conn = null;

    dataSource = (DataSource) ComponentManager.get(DataSource.class);

    PreparedStatement sakaiPstmt = null;
    ResultSet sakaiRs = null;

    try {

      trystep = 1;
      logDebug("COURSEEVALUATIONS trystep: " + trystep.toString());
      Class.forName(dbDriverName);

      // Get a connection to the database
      trystep = 2;

      logDebug("COURSEEVALUATIONS trystep: " + trystep.toString());
      conn = dataSource.getConnection();

      // Get a statement object initialized
      trystep = 3;

      logDebug("COURSEEVALUATIONS trystep: " + trystep.toString());

      String sakaiQuery = ServerConfigurationService.getString("evals-sakaiQuery", "");

      trystep = 4;
      logDebug("COURSEEVALUATIONS trystep: " + trystep.toString());
      sakaiPstmt = conn.prepareStatement(sakaiQuery);
      sakaiPstmt.setString(1, userEid);

      trystep = 5;
      logDebug("COURSEEVALUATIONS trystep: " + trystep.toString());
      sakaiRs = sakaiPstmt.executeQuery();

      trystep = 6;
      logDebug("COURSEEVALUATIONS trystep: " + trystep.toString());
      while (sakaiRs.next()) {
        computing_id = sakaiRs.getString(1);
        start_stop_time = sakaiRs.getString(2);
        break;
      }
    } catch (Exception e) {
      switch (trystep) {
        case 1:
          logDebug("COURSEEVALUATIONS getEvalsStatus can't register");
          break;
        case 2:
          logDebug("COURSEEVALUATIONS getEvalsStatus login failed");
          break;
        case 3:
          logDebug("COURSEEVALUATIONS getEvalsStatus can't create statement");
          break;
        case 4:
          logDebug("COURSEEVALUATIONS getEvalsStatus can't prepare statement");
          break;
        case 5:
          logDebug("COURSEEVALUATIONS getEvalsStatus can't execute statement");
          break;
        case 6:
          logDebug("COURSEEVALUATIONS getEvalsStatus can't read results");
          break;
      }
      e.printStackTrace();
    } finally {
      try {
        sakaiRs.close();
        sakaiPstmt.close();
        conn.close();
      } catch (Exception e) {
        logDebug("Unable to close sakaiRs, sakaiPstmt or conn");
        e.printStackTrace();
      }
    }

    List results = new ArrayList();
    results.add(computing_id);
    results.add(start_stop_time);

    return results;
  }

  /* vvvvv code adapted from BaseSiteService.java vvvvv
  commented out for now.  need to figure out how to get to or
  otherwise implement authzGroupService(),
  which is abstract in the example class BaseSiteService.java */

  private AuthzGroup getAuthzGroup(String userId) {
    AuthzGroup auth = null;
    String ref = "/site/~" + userId;
    try {
      auth = authzGroupService.getAuthzGroup(ref); // as above
    } catch (GroupNotDefinedException un) {
      // see if there's a new site AuthzGroup template
      AuthzGroup template = null;
      try {
        logDebug("COURSEEVALUATIONS FIXUP: trying for template 1 ...");
        // template = AuthzGroupService().getAuthzGroup("!site.user");
        template = authzGroupService.getAuthzGroup("!site.user");
      } catch (GroupNotDefinedException un2)
      // catch (Exception e)
      {
        try {
          logDebug("COURSEEVALUATIONS FIXUP: trying for template 2 ...");
          // if the template is not defined, try the fall back template
          // template = AuthzGroupService().getAuthzGroup("!site.template");
          template = authzGroupService.getAuthzGroup("!site.template");
        } catch (GroupNotDefinedException un3)
        // catch (Exception ee)
        {
        }
      }

      if (template == null) {
        logDebug("COURSEEVALUATIONS FIXUP: retrying (simple) AuthzGroup call again ...");
        try {
          auth = authzGroupService.addAuthzGroup(ref); // a second try might do it?
        } catch (GroupIdInvalidException giie) {
        } catch (GroupAlreadyDefinedException gade) {
        } catch (AuthzPermissionException ape) {
        }

      } else {
        logDebug("COURSEEVALUATIONS FIXUP: retrying AuthzGroup call with added template parms ...");
        // auth = AuthzGroupService().addAuthzGroup(ref, template, userId); //or a more elaborate
        // call?
        try {
          auth =
              authzGroupService.addAuthzGroup(ref, template, userId); // or a more elaborate call?
        } catch (GroupIdInvalidException giie) {
          logDebug("COURSEEVALUATIONS FIXUP: ... still unsuccessful ...");
        } catch (GroupAlreadyDefinedException gade) {
          logDebug("COURSEEVALUATIONS FIXUP: ... still unsuccessful ...");
        } catch (AuthzPermissionException ape) {
          logDebug("COURSEEVALUATIONS FIXUP: ... still unsuccessful ...");
        }
      }
    }
    return auth;
  }
  /*		^^^^^ code adapted from BaseSiteService.java ^^^^^ */

  public void logInfo(String msg) {
    if (M_log.isInfoEnabled()) {
      if (msg.length() > 8) {
        if (msg.substring(0, 9).equals("COURSEEVALUATIONS")) {
          M_log.info(msg);
        } else {
          M_log.info("COURSEEVALUATIONS " + msg);
        }
      }
    }
    return;
  }

  public void logWarn(String msg) {
    if (M_log.isWarnEnabled()) {
      if (msg.length() > 8) {
        if (msg.substring(0, 9).equals("COURSEEVALUATIONS")) {
          M_log.warn(msg);
        } else {
          M_log.warn("COURSEEVALUATIONS " + msg);
        }
      }
    }
    return;
  }

  public void logDebug(String msg) {
    if (M_log.isDebugEnabled()) {
      if (msg.length() > 8) {
        if (msg.substring(0, 9).equals("COURSEEVALUATIONS")) {
          M_log.debug(msg);
        } else {
          M_log.debug("COURSEEVALUATIONS" + " " + msg);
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
          || !eventServer.startsWith(currentServer)) {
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
