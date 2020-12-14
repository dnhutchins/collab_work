/**
 * ******************************************************************************** $URL:
 * https://sakai-svn.its.yale.edu/svn/feedback/branches/2-6/feedback-app/src/java/edu/yale/its/amt/tool/feedback/FeedbackCommentDecorator.java
 * $ $Id: FeedbackCommentDecorator.java 4378 2009-07-30 18:06:11Z gl256 $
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
 * FeedbackCommentDecorator.java
 *
 * Created on October 24, 2006, 3:55 PM
 *
 * Decorator for Comment bean provides extra formatting for dates
 * also provides a UI flag whch substitutes for the lack of a date
 * also test status flag for new ( unviewed )
 */

package edu.yale.its.amt.tool.feedback;

import edu.yale.its.amt.app.feedback.FeedbackComment;
import java.text.SimpleDateFormat;
import javax.faces.component.UIData;

/** @author afz2 */
public class FeedbackCommentDecorator {

  private FeedbackComment comment = null;

  private int ABBREVLEN = 150; // 250

  /** Creates a new instance of FeedbackCommentDecorator */
  public FeedbackCommentDecorator(FeedbackComment icomment) {
    comment = icomment;
  }

  public FeedbackComment getComment() {
    return comment;
  }

  private UIData dataTable;

  /** Needed to determine CommentID being selected for detailed view */
  public void setDataTable(UIData idt) {
    this.dataTable = idt;
  }

  /** returns full comment text with html excaped and newlines translated */
  public String getFormattedComment() {
    return genFormattedText(comment.getTextBlock());
  }

  /** Escape incoming HTML but translate newlines to <br> */
  public String genFormattedText(String itext) {

    StringBuffer otext = new StringBuffer(itext.length() * 2);
    char ch;

    for (int i = 0; i < itext.length(); i++) {
      ch = itext.charAt(i);
      if (ch == '<') {
        otext.append("&lt;");
      } else if (ch == '>') {
        otext.append("&gt;");
      } else if (ch == '\n') {
        otext.append("<br>");
      } else {
        otext.append(ch);
      }
    }

    // Java 1.5 only otext.trimToSize();

    return otext.toString();
  }
  /** generates an abbreviated Text Block */
  public String getShortText() {
    String result = null;
    String Cid = "none";

    if (isTextAbbreviated()) {
      result = comment.getTextBlock().substring(0, ABBREVLEN) + " ... ";
    } else {
      result = comment.getTextBlock();
    }

    return genFormattedText(result);
  }

  /** Is the TextBlock longer than the abbreviation length */
  public boolean isTextAbbreviated() {
    if (comment.getTextBlock().length() > ABBREVLEN) {
      return true;
    } else {
      return false;
    }
  }

  /** Determines if datestamp is present */
  public boolean isDated() {
    java.util.Date pdate = comment.getPostDate();
    if (pdate != null) {
      return true;
    } else {
      return false;
    }
  }

  /** Determines if Comment is New ( not viewed ( and updated ) by Viewer ) */
  public boolean isNew() {
    String statusCode = comment.getStatusCode();
    if (statusCode.equals("V")) {
      return false;
    } else {
      return true;
    }
  }

  /** retrieves formatted datestamp */
  public String getDisplayDate() {
    java.util.Date pdate = comment.getPostDate();
    if (pdate != null) {
      SimpleDateFormat df = new SimpleDateFormat("EE MMM dd, yyyy h:mm a");
      return df.format(pdate);
    } else {
      return " ";
    }
  }

  public String getCommentStyle() {
    String style = "";
    if (isNew()) style = "font-weight:bold";
    return style;
  }
}
