/**
 * ******************************************************************************** $URL:
 * https://sakai-svn.its.yale.edu/svn/feedback/branches/2-6/feedback-app/src/java/edu/yale/its/amt/tool/feedback/FeedbackUI.java
 * $ $Id: FeedbackUI.java 4378 2009-07-30 18:06:11Z gl256 $
 * **********************************************************************************
 *
 * <p>Copyright (c) 2007, 2008 Yale University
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

/*
 * FeedbackUI.java
 *
 * Created on October 24, 2006, 10:05 AM
 *
 * Main session bean for all jsf communication
 *
 */

package edu.yale.its.amt.tool.feedback;

import edu.yale.its.amt.app.feedback.FeedbackComment;
import edu.yale.its.amt.app.feedback.FeedbackService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import javax.faces.application.FacesMessage;
import javax.faces.component.UIData;
import javax.faces.context.ExternalContext;
import javax.faces.context.FacesContext;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.sakaiproject.authz.api.PermissionsHelper;
import org.sakaiproject.site.cover.SiteService;
import org.sakaiproject.tool.api.ToolSession;
import org.sakaiproject.tool.cover.SessionManager;

/** @author afz2 */
public class FeedbackUI {

  private FeedbackService service = null;

  // Cached comments for user
  private List comms = null;

  // maximum Comment length
  private int maxCommentLength = 0;

  // Debugging message buffer
  private StringBuffer message = new StringBuffer();

  // Ref to last viewed comment
  private FeedbackCommentDecorator viewedComment = null;

  // logger
  private static Log logger = LogFactory.getLog(FeedbackUI.class);

  /** Creates a new instance of FeedbackUI */
  public FeedbackUI() {}

  /** init method (stub) * */
  public void init() {}

  /** destroy method (stub) * */
  public void destroy() {}

  public void setViewedComment(FeedbackCommentDecorator vcd) {
    this.viewedComment = vcd;
  }

  public FeedbackCommentDecorator getViewedComment() {
    return this.viewedComment;
  }

  /** Inject Feedbak Service Dependency */
  public void setFeedbackService(FeedbackService iserv) {
    this.service = iserv;
  }

  private UIData commentsData;

  /*
   * inject JSF DataTable of Decorated comments
   */
  public void setCommentsList(UIData clist) {
    this.commentsData = clist;
  }

  /*
   * JSF DataTable of Decorated comments
   */
  public UIData getCommentsList() {
    return this.commentsData;
  }

  /** Holds value of property userName. ORPHAN */
  private String userName;

  /**
   * Getter for property userName.
   *
   * @return Value of property userName.
   */
  public String getUserName() {
    if (this.userName == null) {
      this.userName = "?";
    }
    return this.userName;
  }

  /**
   * Setter for property userName.
   *
   * @param userName New value of property userName.
   */
  public void setUserName(String userName) {
    this.userName = userName;
  }

  /** exposes count of retrieved comments */
  public boolean isPopulated() {
    getComments();
    if (comms != null) {
      if (comms.size() > 0) {
        return true;
      } else {
        return false;
      }
    } else {
      return false;
    }
  }

  /** Expose stored tool parameter :: maximum length of comment text in bytes */
  public int getMaxCommentLength() {

    if (maxCommentLength == 0) {
      String maxLen = service.getToolConfigParm("feedback.maxlength");
      if (maxLen != null) {
        int maxLength = Integer.parseInt(maxLen);
        if (maxLength > 0) {
          maxCommentLength = maxLength;
        }
      } else {
        maxCommentLength = 254;
      }
    }

    return maxCommentLength;
  }

  /** Navigation Control */
  public String entrySwitch() {

    String result = null;

    if (service == null) {
      message.append(" service is null");
      result = "main";
    } else if (service.isViewer()) {
      result = "main";
      setComments(null); // Invalidate the cache
      getComments();
    } else if (service.isAuthor()) {
      result = "main";
    } else {
      result = "gonope";
    }

    return result;
  }

  /** */
  public String showComment() {

    this.viewedComment = (FeedbackCommentDecorator) commentsData.getRowData();
    updateReadStatus(this.viewedComment);
    return "gosingle";
  }

  /** Can user Post Comments.. passthru to UI */
  public boolean isAuthor() {
    if (service != null) {
      return service.isAuthor();
    } else {
      return false;
    }
  }

  /** Can user View Comments.. passthru to UI */
  public boolean isViewer() {
    if (service != null) {
      return service.isViewer();
    } else {
      return false;
    }
  }

  /** reports whether owner has permission to delete comments */
  public boolean isDeleteEnabled() {
    if (service != null) {
      return service.isDeleter();
    } else {
      return false;
    }
  }

  /** Is user a superuser.. passthru to UI */
  public boolean isAdmin() {
    boolean result = false;
    if (service != null) {
      result = service.isAdmin();
    }
    return result;
  }

  /** Is user an instructor.. or an admin */
  public boolean isInstructor() {
    boolean result = false;
    if (service != null) {
      result = service.isAdmin();
      if (!result) {
        result = service.isInstructor();
      }
    }
    return result;
  }

  /** retrieve comments for site and decorate them for display */
  public List getComments() {

    if (comms == null) {

      List icomments = service.getComments();

      this.comms = new ArrayList(0);

      Iterator it = icomments.iterator();

      while (it.hasNext()) {
        FeedbackCommentDecorator fcd = new FeedbackCommentDecorator((FeedbackComment) it.next());

        if (!fcd.getComment().getHidden().booleanValue()) {
          comms.add(fcd);
        }
      }
    }

    return comms;
  }

  /** Set comments */
  public void setComments(List icomms) {
    this.comms = icomms;
  }

  /** add a comment record */
  public String addOne() {
    // add comment and re-display member screen
    if (!this.commentText.equals("")) { // have text to enter
      if (service.addComment(this.commentText)) {
        this.commentText = "";
        this.comms = null; // reset to catch the new one
        return "goadded";
      } else {
        return "goaddfailed";
      }
    }
    return entrySwitch();
  }

  /** Hide selected comments */
  public String hideComments() {

    Iterator it = comms.iterator();
    Set hideEm = new HashSet();

    while (it.hasNext()) {
      FeedbackCommentDecorator imp = (FeedbackCommentDecorator) it.next();
      // list of Comments to Hide
      if (imp.getComment().getHidden().booleanValue()) {
        hideEm.add(imp.getComment().getCommentId());
      }
    }

    if (service != null) {
      if (hideEm.size() > 0) {
        service.hideComments(hideEm);
      }
    } else {
      message.append(" Cannot update comments, No connection to Feedback Service. ");
    }

    // invalidate cached comments so they get re-loaded
    comms = null;

    return "main";
  }

  /** Acknowlege reading Comments */
  public String acknowlegeComments() {

    Iterator it = comms.iterator();
    Set readEm = new HashSet();

    // this.message.append(" Mod Comments");

    while (it.hasNext()) {
      FeedbackCommentDecorator imp = (FeedbackCommentDecorator) it.next();

      // List of Comments to flag as Viewed
      if (!imp.getComment().getStatusCode().equals("V")) {
        readEm.add(imp.getComment().getCommentId());
      }
    }

    if (service != null) {

      if (readEm.size() > 0) {
        service.readComments(readEm);
      }
    } else {
      FacesContext.getCurrentInstance()
          .addMessage(
              null,
              new FacesMessage(" Cannot update comments, No connection to Feedback Service. "));
      message.append(" Cannot update comments, No connection to Feedback Service. ");
    }

    FacesContext.getCurrentInstance()
        .addMessage(null, new FacesMessage(readEm.size() + " New Comments Read"));

    // invalidate cached comments so they get re-loaded
    comms = null;

    return "main";
  }

  private void updateReadStatus(FeedbackCommentDecorator comment) {
    if (comment == null || "V".equalsIgnoreCase(comment.getComment().getStatusCode())) {
      return;
    }

    Set readEm = new HashSet();
    readEm.add(comment.getComment().getCommentId());
    if (service != null) {
      service.readComments(readEm);
    } else {
      FacesContext.getCurrentInstance()
          .addMessage(
              null,
              new FacesMessage(" Cannot update comments, No connection to Feedback Service. "));
      message.append(" Cannot update comments, No connection to Feedback Service. ");
    }

    // set to be viewed.
    comment.getComment().setStatusCode("V");
  }

  /**
   * Update comments Flag any "deleted" comments as hidden also flag any "new" comments as "viewed"
   */
  public String modComments() {
    // iterate over the comms collection and assemble any commentIds
    // that need changes, then pass them to a new service method
    // which calls the dao.hideComments() method

    Iterator it = comms.iterator();
    Set hideEm = new HashSet();
    Set readEm = new HashSet();

    // this.message.append(" Mod Comments");

    while (it.hasNext()) {
      FeedbackCommentDecorator imp = (FeedbackCommentDecorator) it.next();

      // list of Comments to Hide
      if (imp.getComment().getHidden().booleanValue()) {
        hideEm.add(imp.getComment().getCommentId());
      }

      // List of Comments to flag as Viewed
      if (!imp.getComment().getStatusCode().equals("V")) {
        readEm.add(imp.getComment().getCommentId());
      }
    }

    if (service != null) {
      if (hideEm.size() > 0) {
        service.hideComments(hideEm);
      }
      if (readEm.size() > 0) {
        service.readComments(readEm);
      }
    } else {
      FacesContext.getCurrentInstance()
          .addMessage(
              null,
              new FacesMessage(" Cannot update comments, No connection to Feedback Service. "));
      message.append(" Cannot update comments, No connection to Feedback Service. ");
    }

    // invalidate cached comments so they get re-loaded
    comms = null;

    return "main";
  }

  /** Set Permissions */
  public String doPermissions() {

    String siteId = null;

    if (service != null) {
      siteId = service.getSiteId();
    }

    if ((siteId == null) || (siteId.equals(""))) {
      // logger.error(this + ".Yale FeedbackUI doPermission() no site
      // id");
      FacesContext.getCurrentInstance()
          .addMessage(null, new FacesMessage(" Cannot set permissions, No site ID. "));
      message.append(" Cannot set permissions, No site ID. ");
      return null;
    }

    String descrip =
        edu.yale.its.amt.tool.feedback.Messages.getMessageString(
            "edu.yale.its.amt.tool.feedback.bundle.Messages", "permissionsEdit", null);

    try {
      ToolSession currentToolSession = SessionManager.getCurrentToolSession();
      currentToolSession.setAttribute(PermissionsHelper.PREFIX, "feedback.");
      currentToolSession.setAttribute(
          PermissionsHelper.TARGET_REF, SiteService.siteReference(siteId));
      currentToolSession.setAttribute(PermissionsHelper.DESCRIPTION, descrip);
      ExternalContext context = FacesContext.getCurrentInstance().getExternalContext();
      context.redirect("sakai.permissions.helper.helper/tool");
    } catch (Exception e) {
      // logger.error(this + ".Yale Feedback PermissionUpdateRedirect - "
      // + e);
      FacesContext.getCurrentInstance()
          .addMessage(null, new FacesMessage(" Cannot access Permissions Helper. "));
      message.append(" Cannot access Permissions Helper. ");
    }

    return null;
  }

  /** Holds value of property commentText. */
  private String commentText;

  /**
   * Getter for property commentText.
   *
   * @return Value of property commentText.
   */
  public String getCommentText() {
    return this.commentText;
  }

  /**
   * Setter for property commentText.
   *
   * @param commentText New value of property commentText.
   */
  public void setCommentText(String commentText) {
    this.commentText = commentText;
  }

  /** Holds value of property isTimeStamped. */
  private boolean isTimeStamped;

  /**
   * Getter for property isTimeStamped.
   *
   * @return Value of property isTimeStamped.
   */
  public boolean getTimeStamped() {
    return this.isTimeStamped;
  }

  /**
   * Setter for property isTimeStamped.
   *
   * @param isTimeStamped New value of property isTimeStamped.
   */
  public void setTimeStamped(boolean isTimeStamped) {
    this.isTimeStamped = isTimeStamped;
  }

  /** Debugging message */
  public String getMessage() {
    return message.toString();
  }

  /** show Sakai user id */
  public String getUserId() {
    return this.service.getUserId();
  }
}
