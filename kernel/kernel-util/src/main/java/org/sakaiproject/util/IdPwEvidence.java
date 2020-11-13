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
package org.sakaiproject.util;

/** IdPwEvidence is a utility class that implements the IdPwEvidence interface. */
public class IdPwEvidence implements org.sakaiproject.user.api.IdPwEvidence {
  /** The user identifier string. */
  protected String m_identifier = null;

  /** The password string. */
  protected String m_password = null;

  /** The remote address. */
  protected String m_remoteAddr = null;

  protected Boolean m_allowSuperUserLogin = false;

  /**
   * Construct, with identifier and password.
   *
   * @param identifier The user identifier string.
   * @param password The password string.
   */
  public IdPwEvidence(String identifier, String password, String remoteAddr) {
    m_identifier = identifier;
    m_password = password;
    m_remoteAddr = remoteAddr;
  }

  /**
   * Construct, with identifier, password, and allowSuperUserLogin flag.
   *
   * @param identifier The user identifier string.
   * @param password The password string.
   */
  public IdPwEvidence(
      String identifier, String password, String remoteAddr, Boolean allowSuperUserLogin) {
    m_identifier = identifier;
    m_password = password;
    m_remoteAddr = remoteAddr;
    m_allowSuperUserLogin = allowSuperUserLogin;
  }

  /** @inheritDoc */
  public String getIdentifier() {
    return m_identifier;
  }

  /** @inheritDoc */
  public String getPassword() {
    return m_password;
  }

  /** @inheritDoc */
  public String getRemoteAddr() {
    return m_remoteAddr;
  }

  /** @inheritDoc */
  public Boolean getAllowSuperUserLogin() {
    return m_allowSuperUserLogin;
  }

  @Override
  public boolean equals(Object o) {

    if (o == this) return true;

    if (!(o instanceof IdPwEvidence)) return false;

    IdPwEvidence e = (IdPwEvidence) o;

    return e.getIdentifier().equals(m_identifier)
        && e.getPassword().equals(m_password)
        && e.getRemoteAddr().equals(m_remoteAddr);
  }

  @Override
  public int hashCode() {
    int result = m_identifier.hashCode();
    result = 31 * result + m_password.hashCode();
    result = 31 * result + m_remoteAddr.hashCode();
    return result;
  }
}
