/**
 * *********************************************************************************
 *
 * <p>Copyright (c) 2006, 2008 The Sakai Foundation
 *
 * <p>Licensed under the Educational Community License, Version 2.0 (the "License"); you may not use
 * this file except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.osedu.org/licenses/ECL-2.0
 *
 * <p>Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * <p>********************************************************************************
 */
package org.sakaiproject.coursemanagement.impl.job;

import java.io.IOException;
import java.io.InputStream;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.jdom2.Document;
import org.jdom2.Element;
import org.jdom2.JDOMException;
import org.jdom2.input.SAXBuilder;
import org.jdom2.xpath.XPath;
import org.sakaiproject.authz.api.AuthzGroup;
import org.sakaiproject.authz.api.AuthzGroupService;
import org.sakaiproject.authz.api.AuthzPermissionException;
import org.sakaiproject.authz.api.GroupNotDefinedException;
import org.sakaiproject.component.cover.ServerConfigurationService;
import org.sakaiproject.coursemanagement.api.AcademicSession;
import org.sakaiproject.coursemanagement.api.CanonicalCourse;
import org.sakaiproject.coursemanagement.api.CourseManagementAdministration;
import org.sakaiproject.coursemanagement.api.CourseManagementService;
import org.sakaiproject.coursemanagement.api.CourseOffering;
import org.sakaiproject.coursemanagement.api.CourseSet;
import org.sakaiproject.coursemanagement.api.Enrollment;
import org.sakaiproject.coursemanagement.api.EnrollmentSet;
import org.sakaiproject.coursemanagement.api.Membership;
import org.sakaiproject.coursemanagement.api.Section;
import org.sakaiproject.coursemanagement.impl.EnrollmentSetCmImpl;
import org.sakaiproject.coursemanagement.impl.SectionCmImpl;

/**
 * Synchronizes the state of the local CourseManagementService with an external data source.
 *
 * @author <a href="mailto:jholtzman@berkeley.edu">Josh Holtzman</a>
 *     <p>modified for UVa by Kevin Carruth (kcarruth@virginia.edu)
 */
public abstract class CmSynchronizerUva {
  private static final Log log = LogFactory.getLog(CmSynchronizerUva.class);

  protected CourseManagementService cmService;
  protected CourseManagementAdministration cmAdmin;
  protected AuthzGroupService authzGroupService;

  protected abstract InputStream getXmlInputStream();

  public synchronized List<String> syncAllCmObjects() {
    // Load the xml document from the xml stream
    List<String> termList = null;
    InputStream in = null;
    Document doc = null;
    try {
      in = getXmlInputStream();
      doc = new SAXBuilder().build(in);
      if (log.isDebugEnabled()) log.debug("XML Document built successful from input stream");
    } catch (Exception e) {
      log.error("Could not build a jdom document from the xml input stream... " + e);
      // Close the input stream
      if (in != null) {
        try {
          in.close();
        } catch (IOException ioe) {
          log.error("Unable to close input stream " + in);
        }
      }
      throw new RuntimeException(e);
    }

    if (authzGroupService == null)
      log.warn("AuthzGroupService is null; realm updates will not be triggered.");

    try {
      // sleep in between each one to reduce confusion in graylog
      reconcileCourseSets(doc);
      pause(1);
      termList = reconcileAcademicSessions(doc);
      pause(1);
      reconcileCurrentAcademicSessions();
      pause(1);
      reconcileCanonicalCourses(doc);
      pause(1);
      reconcileCourseOfferings(doc);
      pause(1);
      reconcileEnrollmentSets(doc);
      pause(1);
      reconcileSections(doc);
      pause(1);
    } catch (Exception e) {
      log.error("Caught exception while syncing data: " + e.getMessage(), e);
      throw new RuntimeException(e);
    } finally {
      // Close the input stream
      if (in != null) {
        try {
          in.close();
        } catch (IOException ioe) {
          log.error("Unable to close input stream " + in);
        }
      }
    }

    return termList;
  }

  protected List<String> reconcileAcademicSessions(Document doc) {
    long start = System.currentTimeMillis();
    if (log.isInfoEnabled()) log.info("Reconciling AcademicSessions");

    List<String> returnList = new ArrayList<String>();

    // Get a list of all existing academic sessions
    List existing = cmService.getAcademicSessions();

    // Create a map of existing AcademicSession EIDs to AcademicSessions
    Map<String, AcademicSession> academicSessionMap = new HashMap<String, AcademicSession>();
    for (Iterator iter = existing.iterator(); iter.hasNext(); ) {
      AcademicSession as = (AcademicSession) iter.next();
      academicSessionMap.put(as.getEid(), as);
    }

    // Find the academic sessions specified in the xml doc and reconcile them
    try {
      XPath docsPath = XPath.newInstance("/cm-data/academic-sessions/academic-session");
      List items = docsPath.selectNodes(doc);
      // Add or update each of the academic sessions specified in the xml
      for (Iterator iter = items.iterator(); iter.hasNext(); ) {
        Element element = (Element) iter.next();
        String eid = element.getChildText("eid");
        if (log.isDebugEnabled()) log.debug("Found academic section to reconcile: " + eid);
        if (academicSessionMap.containsKey(eid)) {
          updateAcademicSession(academicSessionMap.get(eid), element);
        } else {
          addAcademicSession(element);
        }
        returnList.add(eid);
      }
    } catch (JDOMException jde) {
      log.error(jde);
      throw new RuntimeException(jde);
    }

    if (log.isInfoEnabled())
      log.info(
          "Finished reconciling AcademicSessions in "
              + (System.currentTimeMillis() - start)
              + " ms");
    return returnList;
  }

  protected void reconcileCurrentAcademicSessions() {
    long start = System.currentTimeMillis();
    if (log.isInfoEnabled()) log.info("Reconciling Current AcademicSessions");

    List<AcademicSession> allAcademicSessions = cmService.getAcademicSessions();
    List<String> currentAcademicSessionEids = new ArrayList<String>();

    for (Iterator asIter = allAcademicSessions.iterator(); asIter.hasNext(); ) {
      AcademicSession academicSession = (AcademicSession) asIter.next();

      String academicSessionEid = academicSession.getEid();
      Date academicSessionStartDate = academicSession.getStartDate();
      Date academicSessionEndDate = academicSession.getEndDate();
      Date validEndDate = new Date();
      int endDateOffset = 0;
      String offsetString =
          ServerConfigurationService.getString("cm-courseoffering-enddate-offset", "0");
      if (offsetString != null) {
        endDateOffset = Integer.parseInt(offsetString);
      }
      int offsetDay = validEndDate.getDate() - endDateOffset;
      validEndDate.setDate(offsetDay);

      if (log.isDebugEnabled())
        log.debug(
            "Current AcademicSession CMP: "
                + (validEndDate.getYear() + 1900)
                + "-"
                + (validEndDate.getMonth() + 1)
                + "-"
                + validEndDate.getDate()
                + " <? "
                + (academicSessionEndDate.getYear() + 1900)
                + "-"
                + (academicSessionEndDate.getMonth() + 1)
                + "-"
                + academicSessionEndDate.getDate());
      if (validEndDate.before(academicSessionEndDate)) {
        currentAcademicSessionEids.add(academicSessionEid);
      }
    }

    cmAdmin.setCurrentAcademicSessions(currentAcademicSessionEids);

    if (log.isInfoEnabled())
      log.info(
          "Finished reconciling Current AcademicSessions in "
              + (System.currentTimeMillis() - start)
              + " ms");
  }

  /*	replaced by kcarruth@virginia.edu
  	protected void reconcileCurrentAcademicSessions(Document doc) {
  		try {
  			List<String> academicSessionEids = new ArrayList<String>();
  			XPath docsPath = XPath.newInstance("/cm-data/current-academic-sessions/academic-session-eid");
  			List<Element> items = docsPath.selectNodes(doc);
  			for (Element element : items) {
  				academicSessionEids.add(element.getText());
  			}
  			if(log.isDebugEnabled()) log.debug("Found current academic sessions to reconcile: " + academicSessionEids);
  			cmAdmin.setCurrentAcademicSessions(academicSessionEids);
  		} catch (JDOMException jde) {
  			log.error(jde);
  		}
  	}
  */

  protected void addAcademicSession(Element element) {
    String eid = element.getChildText("eid");
    if (log.isDebugEnabled()) log.debug("Adding AcademicSession + " + eid);
    String title = academicSessionTitleFixup(element.getChildText("title"));
    String description = element.getChildText("description");
    Date startDate = getDate(element.getChildText("start-date"));
    Date endDate = getDate(element.getChildText("end-date"));
    cmAdmin.createAcademicSession(eid, title, description, startDate, endDate);
  }

  protected void updateAcademicSession(AcademicSession session, Element element) {
    if (log.isDebugEnabled()) log.debug("Updating AcademicSession + " + session.getEid());
    session.setTitle(academicSessionTitleFixup(element.getChildText("title")));
    session.setDescription(element.getChildText("description"));
    session.setStartDate(getDate(element.getChildText("start-date")));
    session.setEndDate(getDate(element.getChildText("end-date")));
    cmAdmin.updateAcademicSession(session);
  }

  protected String academicSessionTitleFixup(String academicSessionTitle) {
    // append (J-Term) to January string
    if (academicSessionTitle.contains("January")) {
      academicSessionTitle = academicSessionTitle + " (J-Term)";
    }
    return academicSessionTitle;
  }

  protected void reconcileCanonicalCourses(Document doc) {
    long start = System.currentTimeMillis();
    if (log.isInfoEnabled()) log.info("Reconciling CanonicalCourses");

    try {
      XPath docsPath = XPath.newInstance("/cm-data/canonical-courses/canonical-course");
      List items = docsPath.selectNodes(doc);
      if (log.isDebugEnabled())
        log.debug("Found " + items.size() + " canonical courses to reconcile");

      // Add or update each of the canonical courses specified in the xml
      for (Iterator iter = items.iterator(); iter.hasNext(); ) {
        Element element = (Element) iter.next();
        String eid = element.getChildText("eid");
        if (log.isDebugEnabled()) log.debug("Reconciling canonical course " + eid);

        if (cmService.isCanonicalCourseDefined(eid)) {
          updateCanonicalCourse(cmService.getCanonicalCourse(eid), element);
        } else {
          addCanonicalCourse(element);
        }
      }
    } catch (JDOMException jde) {
      log.error(jde);
      throw new RuntimeException(jde);
    }

    if (log.isInfoEnabled())
      log.info(
          "Finished reconciling CanonicalCourses in "
              + (System.currentTimeMillis() - start)
              + " ms");
  }

  protected void addCanonicalCourse(Element element) {
    String eid = element.getChildText("eid");
    if (log.isDebugEnabled()) log.debug("Adding CanonicalCourse + " + eid);
    String title = element.getChildText("title");
    String description = element.getChildText("description");
    cmAdmin.createCanonicalCourse(eid, title, description);
  }

  protected void updateCanonicalCourse(CanonicalCourse canonicalCourse, Element element) {
    if (log.isDebugEnabled()) log.debug("Updating CanonicalCourse + " + canonicalCourse.getEid());
    canonicalCourse.setTitle(element.getChildText("title"));
    canonicalCourse.setDescription(element.getChildText("description"));
    cmAdmin.updateCanonicalCourse(canonicalCourse);
  }

  protected void reconcileCourseOfferings(Document doc) {
    long start = System.currentTimeMillis();
    if (log.isInfoEnabled()) log.info("Reconciling CourseOfferings");

    try {
      XPath docsPath = XPath.newInstance("/cm-data/course-offerings/course-offering");
      List items = docsPath.selectNodes(doc);
      if (log.isDebugEnabled())
        log.debug("Found " + items.size() + " course offerings to reconcile");

      // Add or update each of the course offerings specified in the xml
      for (Iterator iter = items.iterator(); iter.hasNext(); ) {
        Element element = (Element) iter.next();
        String eid = element.getChildText("eid");
        if (log.isDebugEnabled()) log.debug("Reconciling course offering " + eid);

        CourseOffering courseOffering = null;
        if (cmService.isCourseOfferingDefined(eid)) {
          courseOffering = updateCourseOffering(cmService.getCourseOffering(eid), element);
        } else {
          courseOffering = addCourseOffering(element);
        }

        // Update the members
        Element members = element.getChild("members");
        updateCourseOfferingMembers(members, courseOffering);
      }
    } catch (JDOMException jde) {
      log.error(jde);
      throw new RuntimeException(jde);
    }
    if (log.isInfoEnabled())
      log.info(
          "Finished reconciling CourseOfferings in "
              + (System.currentTimeMillis() - start)
              + " ms");
  }

  protected CourseOffering updateCourseOffering(CourseOffering courseOffering, Element element) {
    if (log.isDebugEnabled()) log.debug("Updating CourseOffering + " + courseOffering.getEid());
    AcademicSession newAcademicSession =
        cmService.getAcademicSession(element.getChildText("academic-session-eid"));
    courseOffering.setTitle(element.getChildText("title"));
    courseOffering.setDescription(element.getChildText("description"));
    courseOffering.setStatus(element.getChildText("status"));
    courseOffering.setAcademicSession(newAcademicSession);
    courseOffering.setStartDate(getDate(element.getChildText("start-date")));
    courseOffering.setEndDate(getDate(element.getChildText("end-date")));

    // Note: we can't update a course offering's canonical course.  This seems reasonable.

    cmAdmin.updateCourseOffering(courseOffering);
    return courseOffering;
  }

  protected CourseOffering addCourseOffering(Element element) {
    String eid = element.getChildText("eid");
    if (log.isDebugEnabled()) log.debug("Adding CourseOffering + " + eid);
    String title = element.getChildText("title");
    String description = element.getChildText("description");
    String status = element.getChildText("status");
    String academicSessionEid = element.getChildText("academic-session-eid");
    String canonicalCourseEid = element.getChildText("canonical-course-eid");
    Date startDate = getDate(element.getChildText("start-date"));
    Date endDate = getDate(element.getChildText("end-date"));
    return cmAdmin.createCourseOffering(
        eid,
        title,
        description,
        status,
        academicSessionEid,
        canonicalCourseEid,
        startDate,
        endDate);
  }

  protected void updateCourseOfferingMembers(
      Element membersElement, CourseOffering courseOffering) {
    Set existingMembers = cmService.getCourseOfferingMemberships(courseOffering.getEid());

    // remove existing members, then add new ones
    for (Iterator iter = existingMembers.iterator(); iter.hasNext(); ) {
      Membership member = (Membership) iter.next();
      cmAdmin.removeCourseOfferingMembership(member.getUserId(), courseOffering.getEid());
    }

    // Build a map of existing member userEids to Memberships
    Map<String, Membership> existingMemberMap =
        new HashMap<String, Membership>(existingMembers.size());
    for (Iterator iter = existingMembers.iterator(); iter.hasNext(); ) {
      Membership member = (Membership) iter.next();
      existingMemberMap.put(member.getUserId(), member);
    }

    // Keep track of the new members userEids, and add/update them
    // Set<Membership> newMembers = new HashSet<Membership>();
    if (membersElement != null) {
      List memberElements = membersElement.getChildren("member");
      for (Iterator iter = memberElements.iterator(); iter.hasNext(); ) {
        Element memberElement = (Element) iter.next();
        String userEid = memberElement.getChildText("userEid");
        String role = memberElement.getChildText("role");
        String status = memberElement.getChildText("status");

        if (userEid.length() > 0) { // don't allow blank userEids
          cmAdmin.addOrUpdateCourseOfferingMembership(
              userEid, role, courseOffering.getEid(), status);
          // newMembers.add(cmAdmin.addOrUpdateCourseOfferingMembership(userEid, role,
          // courseOffering.getEid(), status));
        }
      }
    }

    // For everybody not in the newMembers set, remove their memberships -- MOVED TO TOP
    // existingMembers.removeAll(newMembers);
  }

  protected void reconcileEnrollmentSets(Document doc) {
    long start = System.currentTimeMillis();
    if (log.isInfoEnabled()) log.info("Reconciling EnrollmentSets");

    try {
      XPath docsPath = XPath.newInstance("/cm-data/enrollment-sets/enrollment-set");
      List items = docsPath.selectNodes(doc);
      if (log.isDebugEnabled())
        log.debug("Found " + items.size() + " enrollment sets to reconcile");

      // Add or update each of the enrollment sets specified in the xml
      for (Iterator iter = items.iterator(); iter.hasNext(); ) {
        Element element = (Element) iter.next();
        String eid = element.getChildText("eid");
        if (log.isDebugEnabled()) log.debug("Reconciling enrollment set " + eid);

        String offeringEid = element.getChildText("course-offering-eid");

        if (!cmService.isCourseOfferingDefined(offeringEid)) {
          if (log.isDebugEnabled())
            log.debug(
                "Could not find CourseOffering "
                    + offeringEid
                    + " in the DB. Skipping associated ESet.");
          continue;
        }

        EnrollmentSet enr = null;
        if (cmService.isEnrollmentSetDefined(eid)) {
          enr = updateEnrollmentSet(cmService.getEnrollmentSet(eid), element);
        } else {
          enr = addEnrollmentSet(element);
        }
        reconcileEnrollments(element.getChild("enrollments"), enr);
        reconcileOfficialInstructors(element, enr);

        if (log.isDebugEnabled()) log.debug(">>>>>  course offering eid = " + offeringEid);

        Set<Section> sections = cmService.getSections(offeringEid);

        if (log.isDebugEnabled()) log.debug(">>>>> number of sections = " + sections.size());
        for (Section section : sections) {
          String providerId = section.getEid();

          if (log.isDebugEnabled()) log.debug(">>>> section.getEid() = " + providerId);

          try {
            Set<String> groupRealms = authzGroupService.getAuthzGroupIds(providerId);
            if (log.isDebugEnabled())
              log.debug(">>>> number of realms for " + providerId + " = " + groupRealms.size());
            for (String realmId : groupRealms) {
              AuthzGroup authzGroup;
              try {
                if (log.isDebugEnabled()) log.debug(">>>>> Saving authzGroup " + realmId);
                authzGroup = authzGroupService.getAuthzGroup(realmId);
                authzGroupService.save(authzGroup);
              } catch (GroupNotDefinedException e) {
                if (log.isDebugEnabled()) log.debug(e.getMessage(), e);
              } catch (AuthzPermissionException e) {
                if (log.isDebugEnabled()) log.debug(e.getMessage(), e);
              } catch (Exception e) {
                if (log.isDebugEnabled()) log.debug(e.getMessage(), e);
              }
            }
            if (log.isDebugEnabled())
              log.debug(">>>> finished processing realms for " + providerId);
          } catch (NullPointerException e) {
            if (log.isDebugEnabled()) {
              log.debug("Caught error fetching realms for " + providerId + ":" + e.getMessage(), e);
            }
          }
        }
      }
    } catch (JDOMException jde) {
      log.error(jde);
      throw new RuntimeException(jde);
    }

    if (log.isInfoEnabled())
      log.info(
          "Finished reconciling EnrollmentSets in " + (System.currentTimeMillis() - start) + " ms");
  }

  protected void reconcileEnrollments(Element enrollmentsElement, EnrollmentSet enrollmentSet) {
    List newEnrollmentElements = enrollmentsElement.getChildren("enrollment");
    Set<String> newUserEids = new HashSet<String>();
    Set existingEnrollments = cmService.getEnrollments(enrollmentSet.getEid());

    // waitlist handling setup
    // yes, it's 'hacky' but due to the existing logic and loops, I couldn't see a way
    // to do it cleanly via a new subroutine or the like
    EnrollmentSet wlEnrollmentSet = null;
    Set<String> newWlUserEids = new HashSet<String>();
    Set existingWlEnrollments = null;

    boolean wlEsetExists = isWaitlistEnrollmentSetExists(enrollmentSet);
    if (wlEsetExists) {
      wlEnrollmentSet = getWaitlistEnrollmentSet(enrollmentSet);
      existingWlEnrollments = cmService.getEnrollments(wlEnrollmentSet.getEid());
    }

    // main enrollment handling
    for (Iterator iter = newEnrollmentElements.iterator(); iter.hasNext(); ) {
      Element enrollmentElement = (Element) iter.next();
      String userEid = enrollmentElement.getChildText("userEid");
      String status = enrollmentElement.getChildText("status");
      String credits = enrollmentElement.getChildText("credits");
      String gradingScheme = enrollmentElement.getChildText("grading-scheme");

      if (userEid.length() > 0) { // don't allow blank userEids

        // don't update any "former" students
        if (cmService.isEnrolled(userEid, enrollmentSet.getEid())) {
          Enrollment existingEnrl = cmService.findEnrollment(userEid, enrollmentSet.getEid());
          if (existingEnrl.getEnrollmentStatus().equals("former")) {
            status = "former";
          }
        }

        if (!status.equals("waiting")) {
          // if not a waitlisted enrollment, handle normally
          newUserEids.add(userEid);

          // drop any students coming across with "dropped" status
          if (status.equals("dropped") || status.equals("withdrawn")) {
            cmAdmin.removeEnrollment(userEid, enrollmentSet.getEid());
          } else {
            cmAdmin.addOrUpdateEnrollment(
                userEid, enrollmentSet.getEid(), status, credits, gradingScheme);
          }

        } else {
          // special waitlist setup/handling on encountering waiting enrollment
          if (log.isDebugEnabled()) log.debug("++++ found waitlist enrollment: " + userEid);
          newWlUserEids.add(userEid);

          if (!wlEsetExists) {
            // create waitlist eset
            wlEnrollmentSet = addWaitlistEnrollmentSet(enrollmentSet);

            // set up existing set
            existingWlEnrollments = cmService.getEnrollments(wlEnrollmentSet.getEid());

            wlEsetExists = isWaitlistEnrollmentSetExists(enrollmentSet);
          }

          cmAdmin.addOrUpdateEnrollment(
              userEid, wlEnrollmentSet.getEid(), status, credits, gradingScheme);
        }
      } // end if userEid.length > 0
    } // end for enrollments iter

    // drop any enrollments that have been removed from XML
    for (Iterator iter = existingEnrollments.iterator(); iter.hasNext(); ) {
      Enrollment existingEnr = (Enrollment) iter.next();
      if (!newUserEids.contains(existingEnr.getUserId())) {
        // Drop this enrollment
        cmAdmin.removeEnrollment(existingEnr.getUserId(), enrollmentSet.getEid());
      }
    }

    // more waitlist special casing
    if (wlEnrollmentSet != null && newWlUserEids.size() > 0) {
      // if we had any waiting students in the xml, update eset
      // so out-of-date processing will flag any empty ones
      // (needed because wl rosters are generated on-the-fly, not
      // from loading xml that would usually trigger this)
      updateWaitlistEnrollmentSet(enrollmentSet);
    }
    if (existingWlEnrollments != null) {
      // if there were previously existing waiting enrollments, drop the ones that disappeared
      for (Iterator iter = existingWlEnrollments.iterator(); iter.hasNext(); ) {
        Enrollment existingWlEnr = (Enrollment) iter.next();
        if (!newWlUserEids.contains(existingWlEnr.getUserId())) {
          // Drop this enrollment
          cmAdmin.removeEnrollment(existingWlEnr.getUserId(), wlEnrollmentSet.getEid());
        }
      }
    }
  }

  protected void reconcileOfficialInstructors(Element esElement, EnrollmentSet enrollmentSet) {
    // first, clear what's there
    Set<String> officialInstructors = enrollmentSet.getOfficialInstructors();
    if (officialInstructors == null) {
      officialInstructors = new HashSet<String>();
      enrollmentSet.setOfficialInstructors(officialInstructors);
    }
    officialInstructors.clear();

    // next, add everyone in current XML back in
    Element officialInstructorBlockElement = esElement.getChild("official-instructors");
    if (officialInstructorBlockElement != null) {
      List newInstructorElements =
          officialInstructorBlockElement.getChildren("official-instructor");
      Set<String> newUserEids = new HashSet<String>();

      for (Iterator iter = newInstructorElements.iterator(); iter.hasNext(); ) {
        String userEid = ((Element) iter.next()).getText();
        if (userEid.length() > 0) { // don't allow blank userEids
          newUserEids.add(userEid);
        }
      }

      officialInstructors.addAll(newUserEids);
    }

    // update enrollment set
    cmAdmin.updateEnrollmentSet(enrollmentSet);
  }

  protected Set<String> getChildValues(Element element) {
    Set<String> childValues = new HashSet<String>();
    for (Iterator elementIter = element.getChildren().iterator(); elementIter.hasNext(); ) {
      Element childElement = (Element) elementIter.next();
      childValues.add(childElement.getText());
    }
    return childValues;
  }

  protected void updateOfficialInstructors(EnrollmentSet enr, Element element) {}

  protected EnrollmentSet addEnrollmentSet(Element element) {
    String eid = element.getChildText("eid");
    if (log.isDebugEnabled()) log.debug("Adding EnrollmentSet + " + eid);
    String title = element.getChildText("title");

    // kbc6f 2009-03-17
    // replace term code w/ abbreviation
    if (title.substring(4, 5).equals(" ")) {
      String esetTitle = title;
      String termNum = esetTitle.substring(3, 4);
      String termLetter = null;
      if (termNum.equals("1")) {
        termLetter = "J";
      } else if (termNum.equals("2")) {
        termLetter = "Sp";
      } else if (termNum.equals("6")) {
        termLetter = "Su";
      } else if (termNum.equals("8")) {
        termLetter = "F";
      } else {
        // unknown letter
      }
      title = esetTitle.substring(1, 3) + termLetter + esetTitle.substring(4);
    }

    String description = element.getChildText("description");
    String category = element.getChildText("category");
    String courseOfferingEid = element.getChildText("course-offering-eid");
    String defaultEnrollmentCredits = element.getChildText("default-enrollment-credits");
    return cmAdmin.createEnrollmentSet(
        eid, title, description, category, defaultEnrollmentCredits, courseOfferingEid, null);
  }

  @SuppressWarnings("unchecked")
  protected EnrollmentSet updateEnrollmentSet(EnrollmentSet enrollmentSetI, Element element) {
    if (log.isDebugEnabled()) log.debug("Updating EnrollmentSet + " + enrollmentSetI.getEid());
    EnrollmentSetCmImpl enrollmentSet = (EnrollmentSetCmImpl) enrollmentSetI;

    // kbc6f 2009-03-17
    // replace term code w/ abbreviation
    String esetTitle = element.getChildText("title");
    if (esetTitle.substring(4, 5).equals(" ")) {
      String termNum = esetTitle.substring(3, 4);
      String termLetter = null;
      if (termNum.equals("1")) {
        termLetter = "J";
      } else if (termNum.equals("2")) {
        termLetter = "Sp";
      } else if (termNum.equals("6")) {
        termLetter = "Su";
      } else if (termNum.equals("8")) {
        termLetter = "F";
      } else {
        // unknown letter
      }
      enrollmentSet.setTitle(esetTitle.substring(1, 3) + termLetter + esetTitle.substring(4));
    } else {
      enrollmentSet.setTitle(esetTitle);
    }

    enrollmentSet.setDescription(element.getChildText("description"));
    enrollmentSet.setCategory(element.getChildText("category"));
    enrollmentSet.setDefaultEnrollmentCredits(element.getChildText("default-enrollment-credits"));

    if (cmService.isCourseOfferingDefined(element.getChildText("course-offering-eid"))) {
      enrollmentSet.setCourseOffering(
          (CourseOffering)
              cmService.getCourseOffering(element.getChildText("course-offering-eid")));
    }

    cmAdmin.updateEnrollmentSet(enrollmentSet);

    return enrollmentSet;
  }

  protected void reconcileSections(Document doc) {
    long start = System.currentTimeMillis();
    if (log.isInfoEnabled()) log.info("Reconciling Sections");

    try {
      XPath docsPath = XPath.newInstance("/cm-data/sections/section");
      List items = docsPath.selectNodes(doc);
      if (log.isDebugEnabled()) log.debug("Found " + items.size() + " sections to reconcile");

      // Add or update each of the sections specified in the xml
      for (Iterator iter = items.iterator(); iter.hasNext(); ) {
        Element element = (Element) iter.next();
        String eid = element.getChildText("eid");
        if (log.isDebugEnabled()) log.debug("Reconciling section " + eid);

        Section section = null;
        if (cmService.isSectionDefined(eid)) {
          section = updateSection(cmService.getSection(eid), element);
        } else {
          section = addSection(element);
        }

        /* SAK-3557 disabling meeting processing
        				// Now update the meetings on this section
        				Set<Meeting> meetingTimes = section.getMeetings();
        				if(meetingTimes == null) {
        					meetingTimes = new HashSet<Meeting>();
        					section.setMeetings(meetingTimes);
        				}

        				Element meetingsElement = element.getChild("meetings");
        				for(Iterator meetingIter = meetingsElement.getChildren().iterator(); meetingIter.hasNext();) {
        					Element meetingElement = (Element)meetingIter.next();
        					String location = meetingElement.getChildText("location");
        					// TODO Sync start and finish times
        //					String time = meetingElement.getChildText("time");
        					String notes = meetingElement.getChildText("notes");
        //					Meeting meeting = cmAdmin.newSectionMeeting(eid, location, null, null, notes);
        					// truncate too-long notes/location strings
        					if (location.length() > 255)
        							location = location.substring(0,255);
        					if (notes.length() > 255)
        							notes = notes.substring(0,255);
        					Meeting meeting = cmAdmin.newSectionMeeting(eid, location, null, null, notes);

        					meetingTimes.add(meeting);
        				}
        				cmAdmin.updateSection(section);
        */

        // Update the members
        Element members = element.getChild("members");
        updateSectionMembers(members, section);

        // waitlist cloning (if a waitlist enrollment set has been created
        if (isWaitlistEnrollmentSetExists(section.getEnrollmentSet())) {
          // first, check enrollments and make sure there's at least one still valid
          boolean foundValidWlEnrl = false;
          final String wlEsetEid = getWaitlistEnrollmentSet(section.getEnrollmentSet()).getEid();
          if (cmService.getEnrollments(wlEsetEid).size() > 0) {
            // no cm-api method to find non-dropped enrollments exists, so check 'em all
            for (Enrollment wlEnr : cmService.getEnrollments(wlEsetEid)) {
              if (wlEnr.getEnrollmentStatus().equals("waiting") && !wlEnr.isDropped()) {
                foundValidWlEnrl = true;
                break;
              }
            }

            if (foundValidWlEnrl) {
              // only add/update section if at least one non-dropped waitlist enrollment exists
              // (enrollment-sets & enrollments have already been loaded)
              if (isWaitlistSectionExists(section)) {
                // update
                updateWaitlistSection(section);
              } else {
                // add new
                addWaitlistSection(section);
              }

              updateSectionMembers(
                  members, cmService.getSection(getWaitlistSection(section).getEid()));
            }
          }
        }
      }
    } catch (JDOMException jde) {
      log.error(jde);
      throw new RuntimeException(jde);
    }
    if (log.isInfoEnabled())
      log.info("Finished reconciling Sections in " + (System.currentTimeMillis() - start) + " ms");
  }

  protected Section updateSection(Section sectionI, Element element) {
    if (log.isDebugEnabled()) log.debug("Updating Section + " + sectionI.getEid());
    SectionCmImpl section = (SectionCmImpl) sectionI;
    // kbc6f 2009-03-17
    // replace term code w/ abbreviation
    String sectionTitle = element.getChildText("title");
    if (sectionTitle.substring(4, 5).equals(" ")) {
      String termNum = sectionTitle.substring(3, 4);
      String termLetter = null;
      if (termNum.equals("1")) {
        termLetter = "J";
      } else if (termNum.equals("2")) {
        termLetter = "Sp";
      } else if (termNum.equals("6")) {
        termLetter = "Su";
      } else if (termNum.equals("8")) {
        termLetter = "F";
      } else {
        // unknown letter
      }
      section.setTitle(sectionTitle.substring(1, 3) + termLetter + sectionTitle.substring(4));
    } else {
      section.setTitle(sectionTitle);
    }

    section.setDescription(element.getChildText("description"));
    section.setCategory(element.getChildText("course-type"));
    section.setStatus(element.getChildText("category"));
    if (cmService.isSectionDefined(element.getChildText("parent-section-eid"))) {
      section.setParent(cmService.getSection(element.getChildText("parent-section-eid")));
    }

    if (cmService.isCourseOfferingDefined(element.getChildText("course-offering-eid"))) {
      section.setCourseOffering(
          cmService.getCourseOffering(element.getChildText("course-offering-eid")));
    }

    if (cmService.isEnrollmentSetDefined(element.getChildText("enrollment-set-eid"))) {
      section.setEnrollmentSet(
          cmService.getEnrollmentSet(element.getChildText("enrollment-set-eid")));
    }
    cmAdmin.updateSection(section);
    return section;
  }

  protected Section addSection(Element element) {
    String eid = element.getChildText("eid");
    if (log.isDebugEnabled()) log.debug("Adding Section + " + eid);
    String title = element.getChildText("title");

    // kbc6f 2009-03-17
    // replace term code w/ abbreviation
    if (title.substring(4, 5).equals(" ")) {
      String sectionTitle = title;
      String termNum = title.substring(3, 4);
      String termLetter = null;
      if (termNum.equals("1")) {
        termLetter = "J";
      } else if (termNum.equals("2")) {
        termLetter = "Sp";
      } else if (termNum.equals("6")) {
        termLetter = "Su";
      } else if (termNum.equals("8")) {
        termLetter = "F";
      } else {
        // unknown letter
      }
      title = sectionTitle.substring(1, 3) + termLetter + sectionTitle.substring(4);
    }

    String description = element.getChildText("description");
    String category = element.getChildText("course-type");
    String status = element.getChildText("category");
    String parentSectionEid = null;
    String parentIdFromXml = element.getChildText("parent-section-eid");
    if (parentIdFromXml != null && !"".equals(parentIdFromXml)) {
      parentSectionEid = parentIdFromXml;
    }
    String courseOfferingEid = element.getChildText("course-offering-eid");
    String enrollmentSetEid = null;
    String enrollmentSetEidFromXml = element.getChildText("enrollment-set-eid");
    if (cmService.isEnrollmentSetDefined(enrollmentSetEidFromXml)) {
      enrollmentSetEid = enrollmentSetEidFromXml;
    }
    return cmAdmin.createSection(
        eid,
        title,
        description,
        category,
        status,
        parentSectionEid,
        courseOfferingEid,
        enrollmentSetEid);
  }

  protected void updateSectionMembers(Element membersElement, Section section) {
    Set existingMembers = cmService.getSectionMemberships(section.getEid());

    // set.removeAll isn't working properly at the end, so deleting all members to start with
    // risky if job dies after the delete but before the update
    for (Iterator iter = existingMembers.iterator(); iter.hasNext(); ) {
      Membership member = (Membership) iter.next();
      cmAdmin.removeSectionMembership(member.getUserId(), section.getEid());
    }

    // Build a map of existing member userEids to Memberships
    Map<String, Membership> existingMemberMap =
        new HashMap<String, Membership>(existingMembers.size());
    for (Iterator iter = existingMembers.iterator(); iter.hasNext(); ) {
      Membership member = (Membership) iter.next();
      existingMemberMap.put(member.getUserId(), member);
    }

    // Keep track of the new members userEids, and add/update them
    // Set<Membership> newMembers = new HashSet<Membership>();
    if (membersElement != null) {
      List memberElements = membersElement.getChildren("member");
      for (Iterator iter = memberElements.iterator(); iter.hasNext(); ) {
        Element memberElement = (Element) iter.next();
        String userEid = memberElement.getChildText("userEid");
        String role = memberElement.getChildText("role");
        String status = memberElement.getChildText("access");

        if (userEid.length() > 0) { // don't allow blank userEids
          cmAdmin.addOrUpdateSectionMembership(userEid, role, section.getEid(), status);
          // newMembers.add(cmAdmin.addOrUpdateSectionMembership(userEid, role, section.getEid(),
          // status));
        }
      }
    }

    // For everybody not in the newMembers set, remove their memberships
    // existingMembers.removeAll(newMembers);
  }

  protected void reconcileCourseSets(Document doc) {
    long start = System.currentTimeMillis();
    if (log.isInfoEnabled()) log.info("Reconciling CourseSets");

    try {
      XPath docsPath = XPath.newInstance("/cm-data/course-sets/course-set");
      List items = docsPath.selectNodes(doc);
      if (log.isDebugEnabled()) log.debug("Found " + items.size() + " course sets to reconcile");

      // Add or update each of the course offerings specified in the xml
      for (Iterator iter = items.iterator(); iter.hasNext(); ) {
        Element element = (Element) iter.next();
        String eid = element.getChildText("eid");
        if (log.isDebugEnabled()) log.debug("Reconciling course set " + eid);

        CourseSet courseSet = null;
        if (cmService.isCourseSetDefined(eid)) {
          courseSet = updateCourseSet(cmService.getCourseSet(eid), element);
        } else {
          courseSet = addCourseSet(element);
        }

        // Update the members
        Element members = element.getChild("members");
        updateCourseSetMembers(members, courseSet);
      }
    } catch (JDOMException jde) {
      log.error(jde);
      throw new RuntimeException(jde);
    }
    if (log.isInfoEnabled())
      log.info(
          "Finished reconciling CourseSets in " + (System.currentTimeMillis() - start) + " ms");
  }

  protected void updateCourseSetMembers(Element membersElement, CourseSet courseSet) {
    Set existingMembers = cmService.getCourseSetMemberships(courseSet.getEid());

    // Build a map of existing member userEids to Memberships
    Map<String, Membership> existingMemberMap =
        new HashMap<String, Membership>(existingMembers.size());
    for (Iterator iter = existingMembers.iterator(); iter.hasNext(); ) {
      Membership member = (Membership) iter.next();
      existingMemberMap.put(member.getUserId(), member);
    }

    // Keep track of the new members userEids, and add/update them
    Set<Membership> newMembers = new HashSet<Membership>();
    if (membersElement != null) {
      List memberElements = membersElement.getChildren("member");
      for (Iterator iter = memberElements.iterator(); iter.hasNext(); ) {
        Element memberElement = (Element) iter.next();
        String userEid = memberElement.getAttributeValue("userEid");
        String role = memberElement.getAttributeValue("role");
        String status = memberElement.getAttributeValue("status");
        newMembers.add(
            cmAdmin.addOrUpdateCourseSetMembership(userEid, role, courseSet.getEid(), status));
      }
    }

    // For everybody not in the newMembers set, remove their memberships
    existingMembers.removeAll(newMembers);
    for (Iterator iter = existingMembers.iterator(); iter.hasNext(); ) {
      Membership member = (Membership) iter.next();
      cmAdmin.removeCourseSetMembership(member.getUserId(), courseSet.getEid());
    }
  }

  protected CourseSet updateCourseSet(CourseSet courseSet, Element element) {
    if (log.isDebugEnabled()) log.debug("Updating CourseSet + " + courseSet.getEid());
    courseSet.setTitle(element.getChildText("title"));
    courseSet.setDescription(element.getChildText("description"));
    courseSet.setCategory(element.getChildText("category"));
    String parentEid = element.getChildText("parent-course-set");
    if (cmService.isCourseSetDefined(parentEid)) {
      CourseSet parent = cmService.getCourseSet(parentEid);
      courseSet.setParent(parent);
    }
    cmAdmin.updateCourseSet(courseSet);
    return courseSet;
  }

  protected CourseSet addCourseSet(Element element) {
    String eid = element.getChildText("eid");
    if (log.isDebugEnabled()) log.debug("Adding CourseSet + " + eid);
    String title = element.getChildText("title");
    String description = element.getChildText("description");
    String category = element.getChildText("category");
    String parentEid = null;
    String parentFromXml = element.getChildText("parent-course-set");
    if (parentFromXml != null && !"".equals(parentFromXml)) {
      parentEid = parentFromXml;
    }
    return cmAdmin.createCourseSet(eid, title, description, category, parentEid);
  }

  protected Date getDate(String str) {
    if (str == null || "".equals(str)) {
      return null;
    }
    SimpleDateFormat df = new SimpleDateFormat("M/d/yyyy");
    try {
      return df.parse(str);
    } catch (ParseException pe) {
      log.warn("Invalid date: " + str);
      return null;
    }
  }

  //
  // WAITLIST SUPPORT FUNCTIONS
  //

  private String WAITLIST_EID_SUFFIX = "_wl";
  private String WAITLIST_TITLE_SUFFIX = " Waitlist";
  private String WAITLIST_SECTION_STATUS = "waitlist";

  // ENROLLMENT SETS
  // given a 'real' enrollment set, check if corresponding waitlist eset exists already
  protected boolean isWaitlistEnrollmentSetExists(EnrollmentSet enrollmentSet) {
    String wlEsetEid = enrollmentSet.getEid() + WAITLIST_EID_SUFFIX;
    return cmService.isEnrollmentSetDefined(wlEsetEid);
  }

  protected EnrollmentSet getWaitlistEnrollmentSet(EnrollmentSet enrollmentSet) {
    return cmService.getEnrollmentSet(enrollmentSet.getEid() + WAITLIST_EID_SUFFIX);
  }

  // given a 'real' enrollment set, clone/update it for waitlist
  protected EnrollmentSet addWaitlistEnrollmentSet(EnrollmentSet enrollmentSetI) {
    if (log.isDebugEnabled())
      log.debug("+++++ adding waitlist eset " + enrollmentSetI.getEid() + WAITLIST_EID_SUFFIX);
    EnrollmentSetCmImpl enrollmentSet = (EnrollmentSetCmImpl) enrollmentSetI;
    return cmAdmin.createEnrollmentSet(
        (enrollmentSet.getEid() + WAITLIST_EID_SUFFIX),
        enrollmentSet.getTitle() + WAITLIST_TITLE_SUFFIX,
        enrollmentSet.getDescription(),
        WAITLIST_SECTION_STATUS,
        enrollmentSet.getDefaultEnrollmentCredits(),
        enrollmentSet.getCourseOffering().getEid(),
        null);
  }

  protected EnrollmentSet updateWaitlistEnrollmentSet(EnrollmentSet enrollmentSetI) {
    EnrollmentSetCmImpl wlEset =
        (EnrollmentSetCmImpl)
            cmService.getEnrollmentSet(enrollmentSetI.getEid() + WAITLIST_EID_SUFFIX);
    EnrollmentSetCmImpl enrollmentSet = (EnrollmentSetCmImpl) enrollmentSetI;
    if (log.isDebugEnabled()) log.debug("+++++ updating waitlist eset " + wlEset.getEid());

    wlEset.setTitle(enrollmentSet.getTitle() + WAITLIST_TITLE_SUFFIX);
    wlEset.setDescription(enrollmentSet.getDescription());
    wlEset.setCategory(WAITLIST_SECTION_STATUS);
    wlEset.setCourseOffering(enrollmentSet.getCourseOffering());

    cmAdmin.updateEnrollmentSet(wlEset);

    return wlEset;
  }

  // SECTIONS
  // given a 'real' section, check if corresponding waitlist section exists
  protected boolean isWaitlistSectionExists(Section section) {
    String wlSectionEid = section.getEid() + WAITLIST_EID_SUFFIX;
    return cmService.isSectionDefined(wlSectionEid);
  }

  protected Section getWaitlistSection(Section section) {
    return cmService.getSection(section.getEid() + WAITLIST_EID_SUFFIX);
  }

  // given 'real' section object, clone/update it for waitlist
  protected Section addWaitlistSection(Section section) {
    if (log.isDebugEnabled())
      log.debug("+++++ adding waitlist section " + section.getEid() + WAITLIST_EID_SUFFIX);
    return cmAdmin.createSection(
        (section.getEid() + WAITLIST_EID_SUFFIX),
        section.getTitle() + WAITLIST_TITLE_SUFFIX,
        section.getDescription(),
        section.getCategory(),
        WAITLIST_SECTION_STATUS,
        null,
        section.getCourseOfferingEid(),
        section.getEnrollmentSet().getEid() + WAITLIST_EID_SUFFIX);
  }

  protected Section updateWaitlistSection(Section sectionI) {
    SectionCmImpl wlSection =
        (SectionCmImpl) cmService.getSection(sectionI.getEid() + WAITLIST_EID_SUFFIX);
    SectionCmImpl section = (SectionCmImpl) sectionI;
    if (log.isDebugEnabled()) log.debug("+++++ updating waitlist section " + wlSection.getEid());

    wlSection.setTitle(section.getTitle() + WAITLIST_TITLE_SUFFIX);
    wlSection.setDescription(section.getDescription());
    wlSection.setCourseOffering(cmService.getCourseOffering(section.getCourseOfferingEid()));
    wlSection.setEnrollmentSet(
        cmService.getEnrollmentSet(section.getEnrollmentSet().getEid() + WAITLIST_EID_SUFFIX));
    wlSection.setCategory(section.getCategory());
    wlSection.setStatus(WAITLIST_SECTION_STATUS);

    cmAdmin.updateSection(wlSection);

    return wlSection;
  }

  //
  // END WAITLIST SUPPORT FUNCTIONS
  //

  // kbc 2009-03-24
  // added to 'hide' data that got dropped from the XML file
  // is called from FileSystemCMSyncJob after all individual files have been processed
  // does 2 things:
  //		* drop enrollments
  //		* remove instructors
  protected synchronized void reconcileOutOfDateData(final Date startDate) {
    long start = System.currentTimeMillis();
    if (log.isInfoEnabled()) log.info("Reconciling out-of-date data");

    List<AcademicSession> currentAcademicSessions = cmService.getCurrentAcademicSessions();

    for (Iterator iter = currentAcademicSessions.iterator(); iter.hasNext(); ) {
      AcademicSession academicSession = (AcademicSession) iter.next();

      String academicSessionEid = academicSession.getEid();

      // figure out if we ran this academicSession in today's data load
      Date asLMD = cmService.getAcademicSessionLastModifiedDate(academicSessionEid);
      if (asLMD != null) {
        // if we did load this academicSession today, then find data that's out of date
        if (asLMD.equals(startDate) || asLMD.after(startDate)) {
          if (log.isDebugEnabled())
            log.debug("Found academic section to check: " + academicSessionEid);

          Set<Section> sectionList =
              cmService.findOutOfDateSectionsByAcademicSession(academicSessionEid, startDate);
          Set<EnrollmentSet> esetList =
              cmService.findOutOfDateEnrollmentSetsByAcademicSession(academicSessionEid, startDate);

          if (sectionList != null) {
            String sectionInfoMsg = "\n";
            String sectionDebugMsg = "\n";
            if (log.isDebugEnabled())
              log.debug(
                  "Processing "
                      + sectionList.size()
                      + " out-of-date sections for "
                      + academicSessionEid);

            // for each OOD section:
            for (Iterator sectionIter = sectionList.iterator(); sectionIter.hasNext(); ) {
              Section sect = (Section) sectionIter.next();

              if (sect != null && cmService.isSectionDefined(sect.getEid())) {
                if (log.isDebugEnabled()) log.debug("+ Section: " + sect.getEid());
                // clear members
                Set existingMembers = cmService.getSectionMemberships(sect.getEid());
                for (Iterator enrIter = existingMembers.iterator(); enrIter.hasNext(); ) {
                  Membership member = (Membership) enrIter.next();
                  cmAdmin.removeSectionMembership(member.getUserId(), sect.getEid());
                }

                // clear links to eset/co?
                sect.setEnrollmentSet(null);
                cmAdmin.updateSection(sect);

                // update section realm(s)
                try {
                  Set<String> groupRealms =
                      (Set<String>) authzGroupService.getAuthzGroupIds(sect.getEid());
                  for (String realmId : groupRealms) {
                    AuthzGroup authzGroup;
                    try {
                      if (log.isDebugEnabled()) log.debug("++ Saving authzGroup " + realmId);
                      authzGroup = authzGroupService.getAuthzGroup(realmId);
                      authzGroupService.save(authzGroup);
                    } catch (GroupNotDefinedException e) {
                      if (log.isDebugEnabled()) log.debug(e.getMessage(), e);
                    } catch (AuthzPermissionException e) {
                      if (log.isDebugEnabled()) log.debug(e.getMessage(), e);
                    }
                  }

                  sectionDebugMsg += sect.getEid() + "\n";
                } catch (NullPointerException e) {
                  if (log.isDebugEnabled()) {
                    log.debug(
                        "Caught error fetching realms for " + sect.getEid() + ":" + e.getMessage(),
                        e);
                  }
                }
              }
            }

            sectionInfoMsg +=
                sectionList.size() + " sections found to be out-of-date for " + academicSessionEid;

            if (log.isInfoEnabled()) log.info(sectionInfoMsg);
            if (log.isDebugEnabled()) log.debug(sectionInfoMsg + sectionDebugMsg);

          } else {
            if (log.isInfoEnabled())
              log.info("No sections found to be out-of-date for " + academicSessionEid);
          } // end if sectionList != null

          if (esetList != null) {
            String esetInfoMsg = "\n";
            String esetDebugMsg = "\n";
            if (log.isDebugEnabled())
              log.debug(
                  "Processing "
                      + esetList.size()
                      + " out-of-date enrollmentSets for "
                      + academicSessionEid);

            // for each OOD eset:
            for (Iterator esetIter = esetList.iterator(); esetIter.hasNext(); ) {
              EnrollmentSet eset = (EnrollmentSet) esetIter.next();

              if (eset != null && cmService.isEnrollmentSetDefined(eset.getEid())) {
                if (log.isDebugEnabled()) log.debug("++ EnrollmentSet: " + eset.getEid());

                // drop enrollments
                Set<Enrollment> existingEnrollments = cmService.getEnrollments(eset.getEid());
                if (existingEnrollments.size() > 0) {
                  for (Iterator enrlIter = existingEnrollments.iterator(); enrlIter.hasNext(); ) {
                    Enrollment existingEnr = (Enrollment) enrlIter.next();
                    if (log.isDebugEnabled())
                      log.debug("+++ Dropping enrollment: " + existingEnr.getUserId());
                    cmAdmin.removeEnrollment(existingEnr.getUserId(), eset.getEid());
                  }
                } else {
                  if (log.isDebugEnabled()) log.debug("+++ No enrollments to drop");
                }

                // remove instructors
                Set<String> officialInstructors = new HashSet<String>();
                eset.setOfficialInstructors(officialInstructors);
                cmAdmin.updateEnrollmentSet(eset);
                if (log.isDebugEnabled()) log.debug("+++ Removed instructors");
              }

              esetDebugMsg += eset.getEid() + "\n";
            }

            esetInfoMsg +=
                esetList.size()
                    + " enrollment-sets found to be out-of-date for "
                    + academicSessionEid;

            if (log.isInfoEnabled()) log.info(esetInfoMsg);
            if (log.isDebugEnabled()) log.debug(esetInfoMsg + esetDebugMsg);

          } else {
            if (log.isInfoEnabled())
              log.info("No enrollment-sets found to be out-of-date for " + academicSessionEid);
          } // end if esetList != null
        } else {
          if (log.isInfoEnabled())
            log.info(
                "Skipping out-of-date check for "
                    + academicSessionEid
                    + " (not modified since start of job)");
        } // end if as.MLD = today
      } else {
        if (log.isDebugEnabled()) log.debug("Null Last Modified Date for " + academicSessionEid);
      }
    } // end for

    if (log.isInfoEnabled())
      log.info(
          "Finished reconciling out-of-date data in "
              + (System.currentTimeMillis() - start)
              + " ms");
  }

  // pause job (for better graylog logging)
  protected void pause(int ms) {
    try {
      // pause for better log readability
      Thread.sleep(ms);
    } catch (Exception e) {
      // nothing
    }
  }

  // Dependency Injection

  public void setCmAdmin(CourseManagementAdministration cmAdmin) {
    this.cmAdmin = cmAdmin;
  }

  public void setCmService(CourseManagementService cmService) {
    this.cmService = cmService;
  }

  public void setAuthzGroupService(AuthzGroupService authzGroupService) {
    this.authzGroupService = authzGroupService;
  }
}
