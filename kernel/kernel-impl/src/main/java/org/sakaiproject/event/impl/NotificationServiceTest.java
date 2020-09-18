/**
 * ******************************************************************************** $URL$ $Id$
 * **********************************************************************************
 *
 * <p>Copyright (c) 2006, 2008 Sakai Foundation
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
package org.sakaiproject.event.impl;

import org.sakaiproject.component.api.ServerConfigurationService;
import org.sakaiproject.db.api.SqlService;
import org.sakaiproject.event.api.EventTrackingService;
import org.sakaiproject.id.api.IdManager;
import org.sakaiproject.memory.api.MemoryService;

/**
 * NotificationServiceTest extends the db alias service providing the dependency injectors for
 * testing.
 */
public class NotificationServiceTest extends DbNotificationService {
  /** @return the EventTrackingService collaborator. */
  protected EventTrackingService eventTrackingService() {
    return null;
  }

  /** @return the ServerConfigurationService collaborator. */
  protected ServerConfigurationService serverConfigurationService() {
    return null;
  }

  /** @return the IdManager collaborator. */
  protected IdManager idManager() {
    return null;
  }

  /** @return the MemoryService collaborator. */
  protected SqlService sqlService() {
    return null;
  }

  /** @see org.sakaiproject.event.impl.BaseNotificationService#memoryService() */
  protected MemoryService memoryService() {
    return null;
  }
}
