package org.sakaiproject.tool.assessment.ui.bean.author;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import javax.annotation.Resource;
import javax.faces.context.FacesContext;
import javax.faces.model.SelectItem;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.section.api.SectionAwareness;
import org.sakaiproject.section.api.coursemanagement.EnrollmentRecord;
import org.sakaiproject.section.api.facade.Role;
import org.sakaiproject.site.api.Group;
import org.sakaiproject.site.api.Site;
import org.sakaiproject.site.cover.SiteService;
import org.sakaiproject.time.api.UserTimeService;
import org.sakaiproject.tool.api.ToolManager;
import org.sakaiproject.tool.assessment.data.dao.assessment.ExtendedTime;
import org.sakaiproject.tool.assessment.data.ifc.assessment.AssessmentAccessControlIfc;
import org.sakaiproject.tool.assessment.facade.AssessmentDataFacade;
import org.sakaiproject.tool.assessment.services.PersistenceService;
import org.sakaiproject.tool.assessment.ui.listener.util.ContextUtil;
import org.sakaiproject.tool.assessment.ui.listener.util.TimeUtil;
import org.sakaiproject.tool.assessment.util.ExtendedTimeValidator;
import org.sakaiproject.user.api.User;
import org.sakaiproject.user.api.UserNotDefinedException;
import org.sakaiproject.user.cover.UserDirectoryService;
import org.sakaiproject.util.ResourceLoader;

@Slf4j
public abstract class AbstractAssessmentSettingsBean {

  private SimpleDateFormat displayFormat;

  @Getter @Setter private Date startDate;
  @Getter @Setter private Date dueDate;
  @Getter @Setter private Date retractDate;
  @Getter @Setter private Date feedbackDate;
  @Getter @Setter private Date feedbackEndDate;
  @Getter @Setter private String lateHandling;

  @Getter private boolean isValidStartDate = true;
  @Getter private boolean isValidDueDate = true;
  @Getter @Setter private boolean isValidRetractDate = true;
  @Getter private boolean isValidFeedbackDate = true;
  @Getter private boolean isValidFeedbackEndDate = true;

  private String originalStartDateString;
  private String originalDueDateString;
  @Setter private String originalRetractDateString;
  private String originalFeedbackDateString;
  @Getter @Setter private String originalFeedbackEndDateString;

  private Integer timeLimit = 0; // in seconds, calculated from timedHours & timedMinutes
  private Integer timedHours = 0;
  private Integer timedMinutes = 0;
  private Integer timedSeconds = 0;
  private boolean timedAssessment = false;

  @Getter @Setter private boolean autoSubmit = false;

  @Getter @Setter private List<ExtendedTime> extendedTimes;
  private ExtendedTime extendedTime;
  private ExtendedTime transitoryExtendedTime;
  private boolean editingExtendedTime = false;

  @Getter @Setter private String feedbackDelivery; // immediate, on specific date , no feedback

  // SAM-2323 jQuery-UI datepicker
  protected final TimeUtil tu = new TimeUtil();
  protected final String HIDDEN_START_DATE_FIELD = "startDateISO8601";
  protected final String HIDDEN_END_DATE_FIELD = "endDateISO8601";
  protected final String HIDDEN_RETRACT_DATE_FIELD = "retractDateISO8601";
  protected final String HIDDEN_FEEDBACK_DATE_FIELD = "feedbackDateISO8601";
  protected final String HIDDEN_FEEDBACK_END_DATE_FIELD = "feedbackEndDateISO8601";
  protected final String HIDDEN_EXTENDED_TIME_START_DATE_FIELD = "newEntry-start_date-iso8601";
  protected final String HIDDEN_EXTENDED_TIME_END_DATE_FIELD = "newEntry-due_date-iso8601";
  protected final String HIDDEN_EXTENDED_TIME_RETRACT_DATE_FIELD = "newEntry-retract_date-iso8601";

  protected static final ResourceLoader assessmentSettingMessages =
      new ResourceLoader("org.sakaiproject.tool.assessment.bundle.AssessmentSettingsMessages");

  @Resource(name = "org.sakaiproject.tool.api.ToolManager")
  protected ToolManager toolManager;

  @Resource(name = "org.sakaiproject.time.api.UserTimeService")
  private UserTimeService userTimeService;

  abstract AssessmentDataFacade getAssessment();

  public int getExtendedTimesSize() {
    return this.extendedTimes.size();
  }

  public SelectItem[] getGroupsWithoutException() {
    SelectItem[] groups = getGroupsForSiteWithNoGroup();
    if (groups != null && groups.length > 0) {
      List<SelectItem> groupList = new ArrayList(Arrays.asList(groups));
      List<ExtendedTime> exTimes = getExtendedTimes();
      if (exTimes != null && !exTimes.isEmpty()) {
        List<String> groupsWithException = new ArrayList<>();
        for (ExtendedTime exTime : exTimes) {
          if (!StringUtils.isEmpty(exTime.getGroup())) {
            groupsWithException.add(exTime.getGroup());
          }
        }
        Iterator<SelectItem> iter = groupList.iterator();
        while (iter.hasNext()) {
          SelectItem item = iter.next();
          if (groupsWithException.contains((String) item.getValue())) {
            iter.remove();
          }
        }
        groups = groupList.toArray(new SelectItem[0]);
      }
    }
    return groups;
  }

  public SelectItem[] getGroupsForSiteWithNoGroup() {
    SelectItem[] items = getGroupsForSite();
    SelectItem[] itemsWithNoGroup = new SelectItem[items.length + 1];
    itemsWithNoGroup[0] =
        new SelectItem("", assessmentSettingMessages.getString("extendedTime_select_group"));
    for (int i = 1; i <= items.length; i++) {
      itemsWithNoGroup[i] = items[i - 1];
    }

    return itemsWithNoGroup;
  }

  /**
   * Returns all groups for site
   *
   * @return
   */
  public SelectItem[] getGroupsForSite() {
    SelectItem[] groupSelectItems = new SelectItem[0];
    TreeMap sortedSelectItems = new TreeMap();
    Site site;
    try {
      site = SiteService.getSite(toolManager.getCurrentPlacement().getContext());
      Collection groups = site.getGroups();
      if (groups != null && groups.size() > 0) {
        groupSelectItems = new SelectItem[groups.size()];
        Iterator groupIter = groups.iterator();
        while (groupIter.hasNext()) {
          Group group = (Group) groupIter.next();
          String title = group.getTitle();
          String groupId = group.getId();
          String uniqueTitle = title + groupId;
          sortedSelectItems.put(uniqueTitle.toUpperCase(), new SelectItem(group.getId(), title));
        }
        Set keySet = sortedSelectItems.keySet();
        groupIter = keySet.iterator();
        int i = 0;
        while (groupIter.hasNext()) {
          groupSelectItems[i++] = (SelectItem) sortedSelectItems.get(groupIter.next());
        }
      }
    } catch (IdUnusedException ex) {
      // No site available
    }
    return groupSelectItems;
  }

  public SelectItem[] getUsersWithoutException() {
    SelectItem[] users = getUsersInSite();
    if (users != null && users.length > 0) {
      List<SelectItem> usersList = new ArrayList(Arrays.asList(users));
      List<ExtendedTime> exTimes = getExtendedTimes();
      if (exTimes != null && !exTimes.isEmpty()) {
        List<String> usersWithException = new ArrayList<>();
        for (ExtendedTime exTime : exTimes) {
          if (!StringUtils.isEmpty(exTime.getUser())) {
            usersWithException.add(exTime.getUser());
          }
        }
        Iterator<SelectItem> iter = usersList.iterator();
        while (iter.hasNext()) {
          SelectItem item = iter.next();
          if (usersWithException.contains((String) item.getValue())) {
            iter.remove();
          }
        }
        users = usersList.toArray(new SelectItem[0]);
      }
    }
    return users;
  }

  /** @return */
  public SelectItem[] getUsersInSite() {
    SelectItem[] usersInSite = null;
    Site site;

    try {
      site = SiteService.getSite(toolManager.getCurrentPlacement().getContext());
      SectionAwareness sectionAwareness = PersistenceService.getInstance().getSectionAwareness();
      List enrollments = sectionAwareness.getSiteMembersInRole(site.getId(), Role.STUDENT);
      Map<String, String> studentTargets = new HashMap<>();
      Map<String, String> orderedStudents = new HashMap<>();

      // Add students to target set
      if (enrollments != null && enrollments.size() > 0) {
        for (Iterator iter = enrollments.iterator(); iter.hasNext(); ) {
          EnrollmentRecord enrollmentRecord = (EnrollmentRecord) iter.next();
          String userId = enrollmentRecord.getUser().getUserUid();
          String userDisplayName =
              enrollmentRecord.getUser().getSortName()
                  + " ("
                  + enrollmentRecord.getUser().getDisplayId()
                  + ")";
          studentTargets.put(userId, userDisplayName);
        }
      }

      // Order students map
      orderedStudents = ContextUtil.sortByValue(studentTargets);

      // Add in students to select item list
      int listSize = 1 + orderedStudents.size();
      usersInSite = new SelectItem[listSize];
      usersInSite[0] =
          new SelectItem("", assessmentSettingMessages.getString("extendedTime_select_User"));
      int selectCount = 1;
      for (Map.Entry<String, String> student : orderedStudents.entrySet()) {
        usersInSite[selectCount++] = new SelectItem(student.getKey(), student.getValue());
      }

    } catch (IdUnusedException ex) {
      // No site available
    }
    return usersInSite;
  }

  public ExtendedTime getExtendedTime() {
    return this.extendedTime;
  }

  public String getExtendedTimeStartString() {
    return tu.getDateTimeWithTimezoneConversion(this.extendedTime.getStartDate());
  }

  public void setExtendedTimeStartString(String exTimeStartString) {
    if (StringUtils.isEmpty(exTimeStartString)) {
      this.extendedTime.setStartDate(null);
    } else {
      Date tempDate =
          tu.parseISO8601String(ContextUtil.lookupParam(HIDDEN_EXTENDED_TIME_START_DATE_FIELD));
      if (tempDate != null) {
        this.extendedTime.setStartDate(tempDate);
      } else {
        log.error(
            "setExtendedTimeStartString could not parse hidden extended time start date: "
                + ContextUtil.lookupParam(HIDDEN_EXTENDED_TIME_START_DATE_FIELD));
      }
    }
  }

  public String getExtendedTimeDueString() {
    return tu.getDateTimeWithTimezoneConversion(this.extendedTime.getDueDate());
  }

  public void setExtendedTimeDueString(String exTimeDueString) {
    if (StringUtils.isEmpty(exTimeDueString)) {
      this.extendedTime.setDueDate(null);
    } else {
      Date tempDate =
          tu.parseISO8601String(ContextUtil.lookupParam(HIDDEN_EXTENDED_TIME_END_DATE_FIELD));
      if (tempDate != null) {
        this.extendedTime.setDueDate(tempDate);
      } else {
        log.error(
            "setExtendedTimeDueString could not parse hidden extended time end date: "
                + ContextUtil.lookupParam(HIDDEN_EXTENDED_TIME_END_DATE_FIELD));
      }
    }
  }

  public String getExtendedTimeRetractString() {
    return tu.getDateTimeWithTimezoneConversion(this.extendedTime.getRetractDate());
  }

  public void setExtendedTimeRetractString(String exTimeRetractString) {
    if (StringUtils.isEmpty(exTimeRetractString)) {
      this.extendedTime.setRetractDate(null);
    } else {
      Date tempDate =
          tu.parseISO8601String(ContextUtil.lookupParam(HIDDEN_EXTENDED_TIME_RETRACT_DATE_FIELD));
      if (tempDate != null) {
        this.extendedTime.setRetractDate(tempDate);
      } else {
        log.error(
            "setExtendedTimeRetractString could not parse hidden extended time retract date: "
                + ContextUtil.lookupParam(HIDDEN_EXTENDED_TIME_RETRACT_DATE_FIELD));
      }
    }
  }

  public void setTransitoryExtendedTime(ExtendedTime newExTime) {
    this.transitoryExtendedTime = newExTime;
  }

  /**
   * Take the extended time entry and add it to the exception list if valid
   *
   * @return true if entry was added, false if not (due to being invalid)
   */
  public boolean addExtendedTime() {
    ExtendedTime entry = this.extendedTime;
    FacesContext context = FacesContext.getCurrentInstance();
    if (ExtendedTimeValidator.validateEntry(entry, context, this)) {
      this.extendedTimes.add(this.extendedTime);
      resetExtendedTime();
      return true;
    }
    return false;
  }

  public void deleteExtendedTime() {
    this.extendedTimes.remove(this.transitoryExtendedTime);
    this.transitoryExtendedTime = null;
  }

  public void editExtendedTime() {
    this.editingExtendedTime = true;
    this.extendedTime = new ExtendedTime(this.transitoryExtendedTime);
    // Remove from the list but keep transitory available for cancel
    this.extendedTimes.remove(this.transitoryExtendedTime);
  }

  public void saveEditedExtendedTime() {
    // Re-add after editing
    addExtendedTime();
  }

  public void cancelEdit() {
    // Reset the time back again
    this.extendedTime = this.transitoryExtendedTime;
    this.extendedTimes.add(this.extendedTime);
    resetExtendedTime();
  }

  public boolean getEditingExtendedTime() {
    return this.editingExtendedTime;
  }

  protected void resetExtendedTime() {
    this.extendedTime = new ExtendedTime(this.getAssessment().getData());
    // Pre-populate the extended time with the default assessment settings values
    this.extendedTime.setStartDate(this.getStartDate());
    this.extendedTime.setDueDate(this.getDueDate());
    this.extendedTime.setLateHandling(this.getLateHandling());
    this.extendedTime.setRetractDate(this.getRetractDate());
    if (this.getTimedAssessment()) {
      this.extendedTime.setTimeHours(this.getTimedHours());
      this.extendedTime.setTimeMinutes(this.getTimedMinutes());
    }
    this.transitoryExtendedTime = null;
    this.editingExtendedTime = false;
  }

  public Integer getTimeLimit() {
    return timedHours * 3600 + timedMinutes * 60 + timedSeconds;
  }

  public void setTimeLimit(Integer timeLimit) {
    this.timeLimit = timeLimit;
  }

  public void setTimedHours(Integer timedHours) {
    this.timedHours = (timedHours == null) ? 0 : timedHours;
  }

  public Integer getTimedHours() {
    return timedHours;
  }

  public void setTimedMinutes(Integer timedMinutes) {
    this.timedMinutes = (timedMinutes == null) ? 0 : timedMinutes;
  }

  public Integer getTimedMinutes() {
    return timedMinutes;
  }

  public void setTimedSeconds(Integer timedSeconds) {
    this.timedSeconds = timedSeconds;
  }

  public Integer getTimedSeconds() {
    return timedSeconds;
  }

  public boolean getTimedAssessment() {
    return timedAssessment;
  }

  public void setTimedAssessment(boolean timedAssessment) {
    this.timedAssessment = timedAssessment;
  }

  public void setTimeLimitDisplay(int time) {
    this.timedHours = time / 60 / 60;
    this.timedMinutes = (time / 60) % 60;
    this.timedSeconds = time % 60;
  }

  public void resetTimeLimitDisplay() {
    this.timedHours = 0;
    this.timedMinutes = 0;
    this.timedSeconds = 0;
  }

  // the following methods are used to take the internal format from
  // calendar picker and move it transparently in and out of the date
  // properties

  /**
   * date from internal string of calendar widget
   *
   * @param date Date object
   * @return date String "MM-dd-yyyy hh:mm:ss a"
   */
  private String getDisplayFormatFromDate(Date date) {
    if (date == null) {
      return StringUtils.EMPTY;
    }

    if (displayFormat == null) {
      setDisplayFormat(
          ContextUtil.getLocalizedString(
              "org.sakaiproject.tool.assessment.bundle.GeneralMessages",
              "output_data_picker_w_sec"));
    }

    try {
      return tu.getDisplayDateTime(displayFormat, date);
    } catch (Exception ex) {
      // we will leave it as an empty string
      log.warn("Unable to format date.", ex);
    }
    return StringUtils.EMPTY;
  }

  public String getStartDateInClientTimezoneString() {
    if (!this.isValidStartDate) {
      return this.originalStartDateString;
    } else {
      return userTimeService.dateTimeFormat(
          startDate, new ResourceLoader().getLocale(), DateFormat.MEDIUM);
    }
  }

  public String getStartDateString() {
    if (!this.isValidStartDate) {
      return this.originalStartDateString;
    } else {
      return getDisplayFormatFromDate(startDate);
    }
  }

  public void setStartDateString(String startDateString) {
    if (startDateString == null || startDateString.trim().equals("")) {
      this.isValidStartDate = true;
      this.startDate = null;
    } else {

      Date tempDate = tu.parseISO8601String(ContextUtil.lookupParam(HIDDEN_START_DATE_FIELD));

      if (tempDate != null) {
        this.isValidStartDate = true;
        this.startDate = tempDate;
      } else {
        log.error(
            "setStartDateString could not parse hidden start date: "
                + ContextUtil.lookupParam(HIDDEN_START_DATE_FIELD));
        this.isValidStartDate = false;
        this.originalStartDateString = startDateString;
      }
    }
  }

  public String getDueDateInClientTimezoneString() {
    if (!this.isValidDueDate) {
      return this.originalDueDateString;
    } else {
      return userTimeService.dateTimeFormat(
          dueDate, new ResourceLoader().getLocale(), DateFormat.MEDIUM);
    }
  }

  public String getDueDateString() {
    if (!this.isValidDueDate) {
      return this.originalDueDateString;
    } else {
      return getDisplayFormatFromDate(dueDate);
    }
  }

  public void setDueDateString(String dueDateString) {
    if (dueDateString == null || dueDateString.trim().equals("")) {
      this.isValidDueDate = true;
      this.dueDate = null;
    } else {

      Date tempDate = tu.parseISO8601String(ContextUtil.lookupParam(HIDDEN_END_DATE_FIELD));

      if (tempDate != null) {
        this.isValidDueDate = true;
        this.dueDate = tempDate;
      } else {
        log.error(
            "setDueDateString could not parse hidden date field: "
                + ContextUtil.lookupParam(HIDDEN_END_DATE_FIELD));
        this.isValidDueDate = false;
        this.originalDueDateString = dueDateString;
      }
    }
  }

  public String getRetractDateString() {
    if (!this.isValidRetractDate) {
      return this.originalRetractDateString;
    } else {
      return getDisplayFormatFromDate(retractDate);
    }
  }

  public String getFeedbackDateInClientTimezoneString() {
    if (!this.isValidFeedbackDate) {
      return this.originalFeedbackDateString;
    } else {
      return userTimeService.dateTimeFormat(
          feedbackDate, new ResourceLoader().getLocale(), DateFormat.MEDIUM);
    }
  }

  public String getFeedbackDateString() {
    if (!this.isValidFeedbackDate) {
      return this.originalFeedbackDateString;
    } else {
      return getDisplayFormatFromDate(feedbackDate);
    }
  }

  public void setFeedbackDateString(String feedbackDateString) {
    if (feedbackDateString == null || feedbackDateString.trim().equals("")) {
      this.isValidFeedbackDate = true;
      this.feedbackDate = null;
    } else {

      Date tempDate = tu.parseISO8601String(ContextUtil.lookupParam(HIDDEN_FEEDBACK_DATE_FIELD));

      if (tempDate != null) {
        this.isValidFeedbackDate = true;
        this.feedbackDate = tempDate;
      } else {
        log.error(
            "setFeedbackDateString could not parse hidden date field: "
                + ContextUtil.lookupParam(HIDDEN_FEEDBACK_DATE_FIELD));
        this.isValidFeedbackDate = false;
        this.originalFeedbackDateString = feedbackDateString;
      }
    }
  }

  public String getFeedbackEndDateInClientTimezoneString() {
    if (!this.isValidFeedbackEndDate) {
      return this.originalFeedbackEndDateString;
    } else {
      return userTimeService.dateTimeFormat(
          feedbackEndDate, new ResourceLoader().getLocale(), DateFormat.MEDIUM);
    }
  }

  public String getFeedbackEndDateString() {
    if (!this.isValidFeedbackEndDate) {
      return this.originalFeedbackEndDateString;
    } else {
      return getDisplayFormatFromDate(feedbackEndDate);
    }
  }

  public void setFeedbackEndDateString(String feedbackEndDateString) {
    if (StringUtils.isBlank(feedbackEndDateString)) {
      this.isValidFeedbackEndDate = true;
      this.feedbackEndDate = null;
    } else {

      Date tempDate =
          tu.parseISO8601String(ContextUtil.lookupParam(HIDDEN_FEEDBACK_END_DATE_FIELD));

      if (tempDate != null) {
        this.isValidFeedbackEndDate = true;
        this.feedbackEndDate = tempDate;
      } else {
        log.error(
            "setFeedbackEndDateString could not parse hidden date field {}.",
            ContextUtil.lookupParam(HIDDEN_FEEDBACK_DATE_FIELD));
        this.isValidFeedbackEndDate = false;
        this.originalFeedbackEndDateString = feedbackEndDateString;
      }
    }
  }

  /**
   * Get the latest of two dates (nulls aren't considered)
   *
   * @param a Date A
   * @param b Date B
   * @return the latest date ignoring nulls
   */
  private Date getLatestDate(Date a, Date b) {
    return (a == null) ? b : (b == null ? a : (a.after(b) ? a : b));
  }

  /**
   * Get the latest due/retract date between the core assessment and any exceptions
   *
   * @return the latest due/retract date between the core assessment and any exceptions
   */
  public Date getLatestSubmissionDate() {
    Date latest = getLatestDate(dueDate, retractDate);
    for (ExtendedTime entry : getExtendedTimes()) {
      Date entryLatest = getLatestDate(entry.getDueDate(), entry.getRetractDate());
      latest = getLatestDate(latest, entryLatest);
    }
    return latest;
  }

  public boolean getIsFeedbackAfterLatest() {
    if (!this.feedbackDelivery.equals("2")) return true;
    if (this.feedbackDate == null) return false;
    Date latestSubmissionDate = getLatestSubmissionDate();
    return feedbackDate.equals(latestSubmissionDate) || feedbackDate.after(latestSubmissionDate);
  }

  public Date getFinalSubmissionDeadline() {
    return (AssessmentAccessControlIfc.ACCEPT_LATE_SUBMISSION.toString().equals(getLateHandling()))
        ? retractDate
        : dueDate;
  }

  public void resetOriginalDateString() {
    this.originalStartDateString = "";
    this.originalDueDateString = "";
    this.originalRetractDateString = "";
    this.originalFeedbackDateString = "";
    this.originalFeedbackEndDateString = "";
  }

  public void resetIsValidDate() {
    this.isValidStartDate = true;
    this.isValidDueDate = true;
    this.isValidRetractDate = true;
    this.isValidFeedbackDate = true;
    this.isValidFeedbackEndDate = true;
  }

  public void setDisplayFormat(String displayDateFormat) {
    this.displayFormat = new SimpleDateFormat(displayDateFormat, new ResourceLoader().getLocale());
  }

  public String getGroupName(String groupId) {
    String name = "";
    if (!StringUtils.isEmpty(groupId)) {
      try {
        Group group =
            SiteService.getSite(toolManager.getCurrentPlacement().getContext()).getGroup(groupId);
        name = group.getTitle();
      } catch (IdUnusedException e) {
        log.debug("Could not find group '{}' from assessment settings", groupId);
      }
    }
    return name;
  }

  public String getExtendedEntryUserDisplayString(String userId) {
    StringBuilder sb = new StringBuilder();
    if (!StringUtils.isEmpty(userId)) {
      try {
        User user = UserDirectoryService.getUser(userId);
        sb.append(user.getSortName());
        if (!StringUtils.isEmpty(user.getEid())) {
          sb.append(" (").append(user.getEid()).append(")");
        } else {
          sb.append(" (").append(userId).append(")");
        }
      } catch (UserNotDefinedException e) {
        log.debug("Could not find user '{}' from assessment settings", userId);
      }
    }
    return sb.toString();
  }
}
