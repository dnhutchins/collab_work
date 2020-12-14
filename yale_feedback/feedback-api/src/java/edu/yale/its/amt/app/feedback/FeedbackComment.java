/**
 * ******************************************************************************** $URL:
 * https://sakai-svn.its.yale.edu/svn/feedback/branches/2-6/feedback-api/src/java/edu/yale/its/amt/app/feedback/FeedbackComment.java
 * $ $Id: FeedbackComment.java 3248 2008-06-04 14:52:28Z afz2 $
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
package edu.yale.its.amt.app.feedback;

/** @author afz2 */
public interface FeedbackComment {

  public String getTextBlock();

  public void setTextBlock(String textBlock);

  public java.lang.Integer getCommentId();

  public void setCommentId(java.lang.Integer commentId);

  public String getSiteId();

  public void setSiteId(String siteId);

  public String getStatusCode();

  public void setStatusCode(String statusCode);

  public java.util.Date getPostDate();

  public void setPostDate(java.util.Date postDate);

  public Boolean getHidden();

  public void setHidden(Boolean hidden);
}
