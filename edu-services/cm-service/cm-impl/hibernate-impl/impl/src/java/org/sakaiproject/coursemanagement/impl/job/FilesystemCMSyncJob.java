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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.sakaiproject.component.cover.ServerConfigurationService;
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

  // authzGroupService setup handled in CmSynchronizerUva

  // root filesystem directory (value set in components.xml)
  private final String sourceDir =
      ServerConfigurationService.getString("coursemanagement.sourcedir");

  // directory containing dummy/support xml files
  private final String supportXmlDirectory =
      ServerConfigurationService.getString("coursemanagement.supportdir", "support");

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
    if (sourceDir == null || sourceDir.equals("")) {
      log.error("required property 'coursemanagement.sourcedir' not defined in sakai.properties");
      return;
    }

    // COL-8477 prevent recovery-mode jobs to prevent quartz multi-firing the job after erroneously
    //   determining it needs recovery
    if (ctx.isRecovering()) {
      log.warn("CmSync job doesn't support running via quartz recovery; exiting.");
      return;
    }

    if (authzGroupService == null)
      log.warn("AuthzGroupService is null; realm updates will not be triggered.");

    // pause a second to ensure time offset from job start
    pause(1000);

    // set up some vars
    String xmlDirectory = "";
    boolean runSupport = true; // proces same-term files in /support
    boolean reconcileOod = true; // detect and flag items dropped from xml
    String oodLogMessage =
        "Skipping out-of-date processing due to error(s) during normal data load.";

    // split quartz job name to get args
    final String jobName = ctx.getTrigger().getJobKey().getName();
    String[] args = jobName.split(" ");

    // parse args
    // accepted arguments:
    //    -dir <directory>          : specify from which directory to load files
    //    -no-support or -nosupport : don't run dummy/support data files
    for (int i = 1; i < args.length; i++) {
      // old job legacy support (support files duplicated in each run dir)
      if (args[i].startsWith(":")) {
        xmlDirectory = args[i].substring(1);
        runSupport = false;
      }

      // new arg format
      if (args[i].startsWith("-")) {
        if (args[i].equals("-dir")) {
          // new format for directory arg
          i++;
          xmlDirectory = args[i];
        } else if (args[i].equals("-nosupport") || args[i].equals("-no-support")) {
          // whether to run support files
          runSupport = false;
        } else {
          // no match
          log.warn("unrecognized argument: '" + args[i] + "'");
        }
      }
    }

    // if running just the support files, don't double-run or process OOD
    if (xmlDirectory.equals(this.supportXmlDirectory)) {
      runSupport = false;
      reconcileOod = false;
      oodLogMessage = "Skipping out-of-date processing for support-only job.";
    }

    log.info("Starting CM Synchronization");
    pause(1000);

    // get list of files
    List<File> fileList = getFileList(xmlDirectory);

    if (fileList == null) {
      log.error("fileList is null!  Throwing exception.");
      throw new JobExecutionException("fileList is null!");
    }
    if (fileList.size() == 0) {
      log.info("fileList is empty (jobName=" + jobName + ")!  Nothing to do!");
      reconcileOod = false;
      oodLogMessage = "Skipping out-of-date processing for empty file list.";
    }

    // additional logging
    log.info("processing support files: " + String.valueOf(runSupport));

    // begin work
    loginToSakai();

    for (Iterator<File> fileIter = fileList.iterator(); fileIter.hasNext(); ) {
      File thisXmlFile = fileIter.next();

      final List<String> processedTerms = processXmlFile(thisXmlFile);

      // cancel OOD processing if return list is null; empty just means
      // no <academic-session>s were in this XML file
      reconcileOod = (reconcileOod && processedTerms != null);

      if (runSupport) {
        List<File> supportXmlFiles = getSupportFiles(processedTerms);
        for (File supportXmlFile : supportXmlFiles) {
          if (supportXmlFile != null) {
            pause(1);
            processXmlFile(supportXmlFile);
          }
        }
      }
      pause(1);
    }

    // fix out of date data for entire run
    if (reconcileOod) {
      try {
        reconcileOutOfDateData(ctx.getFireTime());
      } catch (Exception e) {
        // log.error("Exception while reconcilng out-of-date data: " + e);
        e.printStackTrace();
      }
    } else {
      log.info(oodLogMessage);
    }

    pause(1);

    // launch mycourses data script
    try {
      // load path from property?
      String uvaScriptsRoot =
          ServerConfigurationService.getString("uvaScriptsPath", "/usr/local/sakai/scripts");
      String mycoursesScriptPath = uvaScriptsRoot + "/genmycourses.pl";
      log.info("Executing mycourses script: " + mycoursesScriptPath);

      File gmc = new File(mycoursesScriptPath);
      if (gmc.exists()) {

        Process mycoursesProc = Runtime.getRuntime().exec("/usr/bin/perl " + mycoursesScriptPath);
        BufferedReader mycoursesIn =
            new BufferedReader(new InputStreamReader(mycoursesProc.getInputStream()));
        String mycoursesInLine = null;
        while ((mycoursesInLine = mycoursesIn.readLine()) != null) {
          log.info("genmycourses.pl: " + mycoursesInLine);
        }

        log.info("Execution of " + mycoursesScriptPath + " complete.");

      } else {
        log.error(mycoursesScriptPath + " not found.");
      }
    } catch (Exception e) {
      e.printStackTrace();
    }

    // finish work
    pause(1);

    log.info("Finished CM Synchronization");
    logoutFromSakai();
  }

  private List<String> processXmlFile(final File xmlFile) {
    long start = System.currentTimeMillis();

    // return true if no errors, false if any errors/exceptions
    List<String> returnVal = null;

    InputStream stream = null;

    log.info("Start Processing: " + xmlFile.getAbsolutePath());
    pause(1);

    try {
      stream = new BufferedInputStream(new FileInputStream(xmlFile));
      setXmlInputStream(stream);
      returnVal = syncAllCmObjects();
    } catch (FileNotFoundException e) {
      log.error("FileNotFoundException while reading files from sourceDir: " + e.getMessage());
    } catch (Exception e) {
      // Should we have special exception handling here?  e.g. email notification.
      // Perhaps we could implement this in log4j instead.
      log.error("Exception while synchronizing: " + e.getMessage(), e);

      // get stack trace for inclusion in email
      StringWriter sw = new StringWriter();
      e.printStackTrace(new PrintWriter(sw));
      String exceptionStackTrace = sw.toString();

      // send mail
      String errEmailFrom = "postmaster@collab.itc.virginia.edu";
      String errEmailTo = "collab-oncall@virginia.edu";
      String errEmailSubject = "ALERT: CmSync Error";
      String errEmailText =
          "The following error was encountered while processing\n   "
              + xmlFile.getAbsolutePath()
              + "\n"
              + "which may have caused the contents of this file to be loaded incompletely:\n\n"
              + exceptionStackTrace;

      EmailService emailService = new EmailService();
      emailService.send(errEmailFrom, errEmailTo, errEmailSubject, errEmailText, null, null, null);

    } finally {
      try {
        if (stream != null) {
          stream.close();
        }
      } catch (IOException e) {
        log.error("Exception while closing stream: " + e);
      }
    }

    log.info(
        "Finished Processing: "
            + xmlFile.getAbsolutePath()
            + " in "
            + (System.currentTimeMillis() - start)
            + " ms");
    return returnVal;
  }

  private void setXmlInputStream(InputStream xmlInputStream) {
    this.xmlInputStream = xmlInputStream;
  }

  private List<File> getFileList(String xmlDirectory) {
    File xmlDir = new File(this.sourceDir + File.separatorChar + xmlDirectory);
    XmlSourceFileFilter filter = new XmlSourceFileFilter();

    if (!xmlDir.exists()) {
      throw new RuntimeException("Path " + xmlDir.getPath() + " does not exist.");
    }
    if (!xmlDir.isDirectory()) {
      throw new RuntimeException("Path " + xmlDir.getPath() + " is not a directory.");
    }

    File[] files = xmlDir.listFiles(filter);

    Arrays.sort(files);

    if (log.isInfoEnabled()) {
      for (int i = 0; i < files.length; i++) {
        log.info("getFileList(\"" + xmlDirectory + "\"):" + i + ": " + files[i].getName());
        pause(1);
      }
    }

    List<File> list = Arrays.asList(files);
    return list;
  }

  private List<File> getSupportFiles(final List<String> academicSessionEids) {
    final List<File> supportFiles = new ArrayList<File>();
    if (academicSessionEids != null) {
      for (String termEid : academicSessionEids) {
        if (termEid != null) {
          String supportFileName =
              this.sourceDir
                  + File.separatorChar
                  + this.supportXmlDirectory
                  + File.separatorChar
                  + "support_"
                  + termEid
                  + ".xml";

          File supportXmlFile = new File(supportFileName);

          if (supportXmlFile.exists()
              && supportXmlFile.isFile()
              && !supportFiles.contains(supportXmlFile)) {
            supportFiles.add(supportXmlFile);
          }
        }
      }
    }

    return supportFiles;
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

  /* File Filter to read only xml files */
  public class XmlSourceFileFilter implements FileFilter {
    public boolean accept(File pathname) {
      return (pathname.getName().matches(".*.xml"));
    }
  }
}
