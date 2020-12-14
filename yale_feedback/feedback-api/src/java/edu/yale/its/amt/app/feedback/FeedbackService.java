/**
 * ******************************************************************************** $URL:
 * https://sakai-svn.its.yale.edu/svn/feedback/branches/2-6/feedback-api/src/java/edu/yale/its/amt/app/feedback/FeedbackService.java
 * $ $Id: FeedbackService.java 4266 2009-05-21 13:13:14Z afz2 $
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

import java.util.List;
import java.util.Set;

/** @author afz2 */
public interface FeedbackService {

  /** Init Method */
  public void init();

  /** Destroy Method -- added 4/2015 by UVa; Sakai 10.2 support */
  public void destroy();

  /** Retrieves collection of comment records for the current site */
  public List getComments();

  /** Retrieves the current Sakai userid */
  public String getUserId();

  /** Retrieves the current Sakai Site Id */
  public String getSiteId();

  /** retrieves a specified tool Configuration parameter */
  public String getToolConfigParm(String parmname);

  /** Adds a new comment to the current Site */
  public boolean addComment(String text);

  /** Sends email immediately when an anonymous comment is submitted. Contributed by UVa. */
  public boolean sendEmailNotification(String commentText);

  /** Sets the "hidden" flag for a given set of Comment Ids */
  public void hideComments(Set cIds);

  /** Sets the status flag to indicate that the comment was read for a given set of Comment Ids */
  public void readComments(Set cIds);

  /** Checks Current User for "Viewer" privilege */
  public boolean isViewer();

  /** Checks Current User for "Delete" privilege */
  public boolean isDeleter();

  /** Checks Current User for "Author" privilege */
  public boolean isAuthor();

  /** Checks Current User for "Superuser" privilege */
  public boolean isAdmin();

  /** Checks Current User for Instructor Role */
  public boolean isInstructor();

  /** Determine if Current site is recording a Timestamp with each new comment added */
  public boolean isDoingTimestamps();
}
