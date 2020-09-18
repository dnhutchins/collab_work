/**
 * ********************************************************************************
 *
 * <p>Copyright (c) 2015 The Sakai Foundation
 *
 * <p>Original developers:
 *
 * <p>New York University Payten Giles Mark Triggs
 *
 * <p>Licensed under the Educational Community License, Version 2.0 (the "License"); you may not use
 * this file except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.osedu.org/licenses/ECL-2.0
 *
 * <p>Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * <p>********************************************************************************
 */
package org.sakaiproject.pasystem.api;

/** The interface for the PA System service. */
public interface PASystem {

  public void init();

  public void destroy();

  /** Return the HTML to be appended to the bottom of each portal page. */
  public String getFooter();

  /** Return the popups sub-service. */
  public Popups getPopups();

  /** Return the banners sub-service */
  public Banners getBanners();

  /** Return an I18N translator for a given file and locale. */
  public I18n getI18n(ClassLoader loader, String resourceBase);
}
