/**
 * ******************************************************************************** $URL:
 * https://sakai-svn.its.yale.edu/svn/feedback/branches/2-6/feedback-api/src/java/edu/yale/its/amt/app/feedback/CommentDAO.java
 * $ $Id: CommentDAO.java 3248 2008-06-04 14:52:28Z afz2 $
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
public interface CommentDAO {

  /** Adds or Updates a Comment with Persistance */
  public void addUpdateComment(FeedbackComment icomm);

  /** Returns a list of Comments for a specific site WITHOUT Persistance */
  public List listComments(String siteid);

  /** Hides a list of Comments */
  public void hideComments(Set tohide);

  /** Flags a list of Comments as read */
  public void readComments(Set tohide);

  /** Returns a Comment given its id No Persistance */
  public FeedbackComment findComment(Integer commentId);
}
