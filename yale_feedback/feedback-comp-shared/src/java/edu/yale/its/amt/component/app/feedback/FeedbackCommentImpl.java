/**
 * ******************************************************************************** $URL:
 * https://sakai-svn.its.yale.edu/svn/feedback/branches/2-6/feedback-comp-shared/src/java/edu/yale/its/amt/component/app/feedback/FeedbackCommentImpl.java
 * $ $Id: FeedbackCommentImpl.java 3248 2008-06-04 14:52:28Z afz2 $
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
package edu.yale.its.amt.component.app.feedback;

import edu.yale.its.amt.app.feedback.FeedbackComment;

/** @author afz2 */
public class FeedbackCommentImpl implements FeedbackComment {

  private int maxTextLength = 2147483647;

  /** Creates a new instance of CommentBean */
  public FeedbackCommentImpl() {}

  /** Creates a new instance of CommentBean given just text and Site id */
  public FeedbackCommentImpl(String iSite, String iText) {
    if (iText != null) {
      this.textBlock = iText;
    } else {
      this.textBlock = "empty";
    }
    if (iSite != null) {
      this.siteId = iSite;
    } else {
      this.siteId = "none";
    }
    this.hide = new Boolean(false);
    // this.postDate = new Date();
    this.statusCode = "N";
    // trimText();
  }

  /** Holds value of property textBlock. */
  private String textBlock;

  /** Trim TextBlock to max length */
  private void trimText() {
    if (this.textBlock.length() > maxTextLength) { // Too long
      this.textBlock = this.textBlock.substring(0, maxTextLength);
    }
  }

  /**
   * Getter for property textBlock.
   *
   * @return Value of property textBlock.
   */
  public String getTextBlock() {
    return this.textBlock;
  }

  /**
   * Setter for property textBlock.
   *
   * @param textBlock New value of property textBlock.
   */
  public void setTextBlock(String textBlock) {
    this.textBlock = textBlock;
    trimText();
  }

  /** Holds value of property commentId. */
  private java.lang.Integer commentId;

  /**
   * Getter for property commentId.
   *
   * @return Value of property commentId.
   */
  public java.lang.Integer getCommentId() {
    return this.commentId;
  }

  /**
   * Setter for property commentId.
   *
   * @param commentId New value of property commentId.
   */
  public void setCommentId(java.lang.Integer commentId) {
    this.commentId = commentId;
  }

  /** Holds value of property siteId. */
  private String siteId;

  /**
   * Getter for property siteId.
   *
   * @return Value of property siteId.
   */
  public String getSiteId() {
    return this.siteId;
  }

  /**
   * Setter for property siteId.
   *
   * @param siteId New value of property siteId.
   */
  public void setSiteId(String siteId) {
    this.siteId = siteId;
  }

  /** Holds value of property statusCode. */
  private String statusCode;

  /**
   * Getter for property statusCode.
   *
   * @return Value of property statusCode.
   */
  public String getStatusCode() {
    return this.statusCode;
  }

  /**
   * Setter for property statusCode.
   *
   * @param statusCode New value of property statusCode.
   */
  public void setStatusCode(String statusCode) {
    this.statusCode = statusCode;
  }

  /** Holds value of property postDate. */
  private java.util.Date postDate;

  /**
   * Getter for property postDate.
   *
   * @return Value of property postDate.
   */
  public java.util.Date getPostDate() {
    return this.postDate;
  }

  /**
   * Setter for property postDate.
   *
   * @param postDate New value of property postDate.
   */
  public void setPostDate(java.util.Date postDate) {
    this.postDate = postDate;
  }

  /** Holds value of property delete. */
  private Boolean hide;

  /**
   * Getter for property delete.
   *
   * @return Value of property delete.
   */
  public Boolean getHidden() {
    return this.hide;
  }

  /**
   * Setter for property delete.
   *
   * @param delete New value of property delete.
   */
  public void setHidden(Boolean delete) {
    this.hide = delete;
  }
}
