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
package org.sakaiproject.tool.impl;

import org.sakaiproject.cluster.api.ClusterService;
import org.sakaiproject.id.api.IdManager;
import org.sakaiproject.thread_local.api.ThreadLocalManager;
import org.sakaiproject.tool.api.RebuildBreakdownService;
import org.sakaiproject.tool.api.ToolManager;

/**
 * SessionComponentTest extends the session component providing the dependency injectors for
 * testing.
 */
public class SessionComponentTest extends SessionComponent {
  /** @return the ThreadLocalManager collaborator. */
  @Override
  protected ThreadLocalManager threadLocalManager() {
    return null;
  }

  /** @return the IdManager collaborator. */
  @Override
  protected IdManager idManager() {
    return null;
  }

  @Override
  protected ClusterService clusterManager() {
    return null;
  }

  /** @return the ToolManager collaborator. */
  @Override
  protected ToolManager toolManager() {
    // TODO Auto-generated method stub
    return null;
  }

  @Override
  protected RebuildBreakdownService rebuildBreakdownService() {
    return null;
  }
}
