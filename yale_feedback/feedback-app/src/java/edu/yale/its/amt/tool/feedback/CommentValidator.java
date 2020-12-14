/**
 * ******************************************************************************** $URL:
 * https://sakai-svn.its.yale.edu/svn/feedback/branches/2-6/feedback-app/src/java/edu/yale/its/amt/tool/feedback/CommentValidator.java
 * $ $Id: CommentValidator.java 4378 2009-07-30 18:06:11Z gl256 $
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
package edu.yale.its.amt.tool.feedback;

import javax.faces.application.FacesMessage;
import javax.faces.component.UIComponent;
import javax.faces.component.UIInput;
import javax.faces.context.FacesContext;
import javax.faces.validator.*;

/** @author afz2 */
public class CommentValidator implements Validator {

  public void validate(FacesContext context, UIComponent toValidate, Object value) {

    boolean aOK = true;

    //      StringBuffer buffer = new StringBuffer(value.toString().toLowerCase());

    //      if (buffer.indexOf("shoot") >-1 )    { aOK=false; }
    //      if (buffer.indexOf("frig") >-1 )     { aOK=false; }
    //      if (buffer.indexOf("darn") >-1 )     { aOK=false; }
    //      if (buffer.indexOf("aint") >-1 )     { aOK=false; }
    //      if (buffer.indexOf("harvard") >-1 )  { aOK=false; }

    String str = (String) value;
    if (str.trim().length() < 1) {
      ((UIInput) toValidate).setValid(false);

      FacesMessage message = new FacesMessage();
      message.setDetail("Only space(s) as input is not allowed.");
      message.setSummary("Only space(s) as input is not allowed.");
      message.setSeverity(FacesMessage.SEVERITY_ERROR);
      throw new ValidatorException(message);
    }

    if (!aOK) {
      FacesMessage message =
          edu.yale.its.amt.tool.feedback.Messages.getMessage(
              "edu.yale.its.amt.messages", "memberCommentInvalid", null);
      message.setSeverity(FacesMessage.SEVERITY_ERROR);
      throw new ValidatorException(message);
    }
  }
}
