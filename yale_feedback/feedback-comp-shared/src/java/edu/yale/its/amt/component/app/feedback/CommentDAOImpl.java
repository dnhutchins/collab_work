/**
 * ******************************************************************************** $URL:
 * https://sakai-svn.its.yale.edu/svn/feedback/branches/2-6/feedback-comp-shared/src/java/edu/yale/its/amt/component/app/feedback/CommentDAOImpl.java
 * $ $Id: CommentDAOImpl.java 3248 2008-06-04 14:52:28Z afz2 $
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

import edu.yale.its.amt.app.feedback.CommentDAO;
import edu.yale.its.amt.app.feedback.FeedbackComment;
import java.sql.SQLException;
import java.util.*;
import org.hibernate.Criteria;
import org.hibernate.HibernateException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.criterion.Expression;
import org.springframework.orm.hibernate3.HibernateCallback;
import org.springframework.orm.hibernate3.HibernateTemplate;

/** @author afz2 */
public class CommentDAOImpl implements CommentDAO {

  private HibernateTemplate hibernateTemplate = null;
  private SessionFactory hibernateSessionFactory = null;

  /** Creates a new instance of CommentDAOImpl */
  public CommentDAOImpl() {}

  /** Inject Hibernate Template Dependency Obsolete ORPHAN not used */
  //   public void setHibernateTemplate(HibernateTemplate hibTemplate) {
  //      this.hibernateTemplate = hibTemplate;
  //   }

  /** Inject Hibernate Session Factory Creates HibernateTemplate */
  public void setSessionFactory(SessionFactory hibFactory) {
    this.hibernateSessionFactory = hibFactory;
    this.hibernateTemplate = new HibernateTemplate(this.hibernateSessionFactory);
  }

  /** Adds or Updates a Comment */
  public void addUpdateComment(FeedbackComment icomm) {

    // Hibernate update
    this.hibernateTemplate.saveOrUpdate(icomm);
  }

  /** Returns a list of Comments for a specific site */
  public List listComments(String siteid) {

    return hibernateTemplate.find(
        " from FeedbackCommentImpl com "
            + " where com.siteId = ? "
            + " order by com.commentId desc",
        siteid);
  }

  /** Sets hidden flag for a given set of Comment ids */
  public void hideComments(final Set toHide) {

    HibernateCallback hcb =
        new HibernateCallback() {
          public Object doInHibernate(Session session) throws HibernateException, SQLException {
            Criteria crit = session.createCriteria(FeedbackCommentImpl.class);
            crit.add(Expression.in("commentId", toHide));
            List found = crit.list();

            Iterator it = found.iterator();
            while (it.hasNext()) {
              FeedbackCommentImpl imp = (FeedbackCommentImpl) it.next();
              //             System.out.println("hideComments() hiding id:" + imp.getCommentId());
              imp.setHidden(new Boolean(true));
            }
            return null;
          }
        };

    hibernateTemplate.execute(hcb);
  }

  /** Flags a specified list of comments as having been "seen" */
  public void readComments(final Set toFlag) {

    HibernateCallback hcb =
        new HibernateCallback() {
          public Object doInHibernate(Session session) throws HibernateException, SQLException {
            Criteria crit = session.createCriteria(FeedbackCommentImpl.class);
            crit.add(Expression.in("commentId", toFlag));
            List found = crit.list();

            Iterator it = found.iterator();
            while (it.hasNext()) {
              FeedbackCommentImpl imp = (FeedbackCommentImpl) it.next();
              //             System.out.println("hideComments() flagging id:" + imp.getCommentId());
              imp.setStatusCode("V");
            }
            return null;
          }
        };

    hibernateTemplate.execute(hcb);
  }

  /** Returns a Comment given its id No Persistance ( Not Referenced yet ) */
  public FeedbackComment findComment(Integer commentId) {

    FeedbackComment fbc = new FeedbackCommentImpl();

    return fbc;
  }
}
