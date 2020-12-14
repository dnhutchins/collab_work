/**
 * ******************************************************************************** $URL:
 * https://sakai-svn.its.yale.edu/svn/feedback/branches/2-6/feedback-app/src/java/edu/yale/its/amt/tool/feedback/Messages.java
 * $ $Id: Messages.java 4266 2009-05-21 13:13:14Z afz2 $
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

import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import javax.faces.application.*;
import javax.faces.component.UIViewRoot;
import javax.faces.context.FacesContext;

/** @author afz2 */
public class Messages {

  public static FacesMessage getMessage(String bundleName, String resourceId, Object[] params) {
    FacesContext context = FacesContext.getCurrentInstance();
    Application app = context.getApplication();
    String appBundle = app.getMessageBundle();
    Locale locale = getLocale(context);
    ClassLoader loader = getClassLoader();
    String summary = getString(appBundle, bundleName, resourceId, locale, loader, params);
    if (summary == null) {
      summary = "???" + resourceId + "???";
    }
    String detail =
        getString(appBundle, bundleName, resourceId + "_detail", locale, loader, params);
    return new FacesMessage(summary, detail);
  }

  public static String getMessageString(String bundleName, String resourceId, Object[] params) {
    FacesContext context = FacesContext.getCurrentInstance();
    Application app = context.getApplication();
    String appBundle = app.getMessageBundle();
    Locale locale = getLocale(context);
    ClassLoader loader = getClassLoader();
    String ostring = getString(appBundle, bundleName, resourceId, locale, loader, params);
    if (ostring == null) {
      ostring = "???" + resourceId + "???";
    }
    return ostring;
  }

  public static String getString(
      String bundle1,
      String bundle2,
      String resourceId,
      Locale locale,
      ClassLoader loader,
      Object[] params) {

    String resource = null;
    ResourceBundle bundle;

    if (bundle1 != null) {
      bundle = ResourceBundle.getBundle(bundle1, locale, loader);
      if (bundle != null) {
        try {
          resource = bundle.getString(resourceId);
        } catch (MissingResourceException ex) {
        }
      }
    }
    if (resource == null) {
      bundle = ResourceBundle.getBundle(bundle2, locale, loader);
      if (bundle != null) {
        try {
          resource = bundle.getString(resourceId);
        } catch (MissingResourceException ex) {
        }
      }
    }

    if (resource == null) {
      return null;
    } // no match
    if (params == null) {
      return resource;
    }

    MessageFormat formatter = new MessageFormat(resource, locale);
    return formatter.format(params);
  }

  public static Locale getLocale(FacesContext context) {
    Locale locale = null;
    UIViewRoot viewRoot = context.getViewRoot();
    if (viewRoot != null) {
      locale = viewRoot.getLocale();
    }
    if (locale == null) {
      locale = Locale.getDefault();
    }
    return locale;
  }

  public static ClassLoader getClassLoader() {
    ClassLoader loader = Thread.currentThread().getContextClassLoader();
    if (loader == null) {
      loader = ClassLoader.getSystemClassLoader();
    }
    return loader;
  }
}
