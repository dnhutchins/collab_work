/**
 * ******************************************************************************** $URL$ $Id$
 * **********************************************************************************
 *
 * <p>Copyright (c) 2005, 2006, 2008 Sakai Foundation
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
package org.sakaiproject.authz.api;

/**
 * GroupNotDefinedException is thrown whenever an attempt is made to access an Authz group with an
 * id that is not defined.
 */
public class GroupNotDefinedException extends Exception {
  private String m_id = null;

  public GroupNotDefinedException(String id) {
    m_id = id;
  }

  public String getId() {
    return m_id;
  }

  public String toString() {
    return super.toString() + " id=" + m_id;
  }
}
