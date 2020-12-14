/**
 * ******************************************************************************** $URL:
 * https://sakai-svn.its.yale.edu/svn/feedback/branches/2-6/feedback-app/src/java/edu/yale/its/amt/tool/feedback/CommentConverter.java
 * $ $Id: CommentConverter.java 3248 2008-06-04 14:52:28Z afz2 $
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
 * CommentConverter.java
 *
 * Created on October 31, 2006, 2:07 PM
 *
 * This is a sample Converter Shell
 * It currently does not actually do anything but is included as a
 * placeholder for any conversion code that might be needed
 *
 */

package edu.yale.its.amt.tool.feedback;

import javax.faces.component.UIComponent;
import javax.faces.context.FacesContext;
import javax.faces.convert.*;

/** @author afz2 */
public class CommentConverter implements Converter {

  public Object getAsObject(FacesContext context, UIComponent component, String newValue)
      throws ConverterException {

    //     StringBuffer buffer = new StringBuffer(newValue);
    //     String equiv = "";
    //     if (buffer.indexOf("frig") != -1) {
    //        // FacesMessage message = edu.yale.its.amt.jsfplay.Messages.getMessage(
    //        //      "edu.yale.its.amt.messages","itsok",null);
    //        // message.setSeverity(FacesMessage.SEVERITY_ERROR);
    //        // throw new ConverterException(message);
    //
    //        equiv =
    // edu.yale.its.amt.tool.feedback.Messages.getMessageString("edu.yale.its.amt.messages",
    //           "itsok",null);
    //
    //     }//
    //     buffer.append(" " + equiv );
    //     return buffer.toString();

    return newValue;
  }

  public String getAsString(FacesContext context, UIComponent component, Object value)
      throws ConverterException {

    String result = value.toString();

    return result;
  }
}
