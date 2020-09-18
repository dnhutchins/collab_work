/**
 * ******************************************************************************** $URL$ $Id$
 * **********************************************************************************
 *
 * <p>Copyright (c) 2013 The Sakai Foundation
 *
 * <p>Licensed under the Educational Community License, Version 2.0 (the "License"); you may not use
 * this file except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.opensource.org/licenses/ECL-2.0
 *
 * <p>Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * <p>********************************************************************************
 */
package org.sakaiproject.userauditservice.api;

import java.util.List;

/** UserAuditRegistrationService controls calls relating to tracking user auditing. */
public interface UserAuditRegistration {
  /** One character key a tool will use to show where the change came from */
  public String getDatabaseSourceKey();

  /** The text to register that will be associated with the databaseSourceKey */
  public String getSourceText(String[] parameter);

  /**
   * Processes a list of String[] to add records into the database about
   *
   * @param userAuditList List of String[] to process
   */
  public void addToUserAuditing(List<String[]> userAuditList);

  /**
   * Method to delete all the user auditing log entries for a site. Used when deleting a site
   *
   * @param siteId String site id to delete user auditing logs
   */
  public void deleteUserAuditingFromSite(String siteId);

  /**
   * This method will allow registering tools to supply their own location for resource loaders
   *
   * @param location
   * @return
   */
  public Object getResourceLoader(String location);
}
