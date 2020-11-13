/**
 * Copyright (c) 2003-2016 The Apereo Foundation
 *
 * <p>Licensed under the Educational Community License, Version 2.0 (the "License"); you may not use
 * this file except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://opensource.org/licenses/ecl2
 *
 * <p>Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.sakaiproject.login.filter;

import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.saml.SAMLCredential;
import org.springframework.security.saml.userdetails.SAMLUserDetailsService;

public class EppnSamlFilter implements SAMLUserDetailsService {
  @Override
  public Object loadUserBySAML(SAMLCredential cred) throws UsernameNotFoundException {
    // https://www.incommon.org/federation/attributesummary.html
    // original attribute was urn:oid:1.3.6.1.4.1.5923.1.1.1.6
    return cred.getAttributeAsString("urn:oid:0.9.2342.19200300.100.1.1");
  }
}
