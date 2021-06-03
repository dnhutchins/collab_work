/**
 * ******************************************************************************** $URL$ $Id$
 * **********************************************************************************
 *
 * <p>Copyright (c) 2003, 2004, 2005, 2006, 2008 The Sakai Foundation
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
package org.sakaiproject.search.api;

import java.util.List;
import java.util.Map;

public interface SearchClusterStatus {
  public String getClusterName();

  public String getClusterStatus();

  public String getIndexStatus();

  public Map<String, SearchNodeTasks> getClusterTasks();

  public String getIndexName();

  public String getIndexShards();

  public String getIndexReplicas();

  public String getClusterNodes();

  public String getClusterInitShards();

  public String getClusterUnassignedShards();

  public String getClusterActiveShards();

  public String getClusterRelocatingShards();

  public List<String> getFailures();
}
