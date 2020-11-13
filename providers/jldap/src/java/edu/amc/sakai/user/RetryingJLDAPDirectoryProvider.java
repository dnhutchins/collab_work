/**
 * ******************************************************************************** $URL:
 * https://source.sakaiproject.org/svn/providers/tags/sakai-2.9.1/jldap/src/java/edu/amc/sakai/user/RetryingJLDAPDirectoryProvider.java
 * $ $Id: RetryingJLDAPDirectoryProvider.java 110799 2012-07-26 18:04:51Z ottenhoff@longsight.com $
 * **********************************************************************************
 *
 * <p>Copyright (c) 2003, 2004, 2005, 2006, 2007, 2008, 2009 The Sakai Foundation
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
package edu.amc.sakai.user;

import com.novell.ldap.LDAPConnection;
import com.novell.ldap.LDAPException;
import java.util.List;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

/**
 * An implementation of a Sakai UserDirectoryProvider that authenticates/retrieves users from a LDAP
 * directory. This extends JLDAPDirectoryProvider with retrying code.
 *
 * @author Bill Niebel, University of Virginia (retrying code)
 */
public class RetryingJLDAPDirectoryProvider extends JLDAPDirectoryProvider {
  /** Class-specific logger */
  private static Log M_log = LogFactory.getLog(RetryingJLDAPDirectoryProvider.class);

  public RetryingJLDAPDirectoryProvider() {
    if (M_log.isDebugEnabled()) {
      M_log.debug("instantating RetryingJLDAPDirectoryProvider");
    }
  }

  private int maxRetries = 2;

  public void setMaxRetries(int maxRetries) {
    this.maxRetries = maxRetries;
    System.out.println("setting maxRetries==" + this.maxRetries); // log not dependably ready to use
  }

  public int getMaxRetries() {
    return maxRetries;
  }

  private int statLogPeriod = 100;

  public void setStatLogPeriod(int statLogPeriod) {
    this.statLogPeriod = statLogPeriod;
    System.out.println(
        "setting statLogPeriod==" + this.statLogPeriod); // log not dependably ready to use
  }

  public int getStatLogPeriod() {
    return statLogPeriod;
  }

  /**
   * Execute a directory search with retries using the specified filter and connection. Maps each
   * resulting {@link LDAPEntry} to a {@link LdapUserData}, returning a {@link List} of the latter.
   *
   * <p>This method overrides original method in super class, and so is called in usual code where
   * there is no use of "super.searchDirectory()" prefix in method call. This inserts retry code
   * over the current, overriding method in the extended class. The original method is called n > 0
   * times in this new code using the "super.searchDirectory()" prefix in that method call.
   *
   * @param filter the search filter
   * @param conn an optional {@link LDAPConnection}
   * @param mapper result interpreter. Defaults to {@link #defaultLdapEntryMapper} if <code>null
   *     </code>
   * @param searchResultPhysicalAttributeNames attributes to retrieve. May be <code>null</code>, in
   *     which case defaults to {@link LdapAttributeMapper#getSearchResultAttributes()}.
   * @param searchBaseDn base DN from which to begin search. May be <code>null</code>, in which case
   *     defaults to assigned <code>basePath</code>
   * @param maxResults maximum number of retrieved LDAP objects. Ignored if &lt;= 0
   * @return An empty {@link List} if no results. Will not return <code>null</code>
   * @throws LDAPException if thrown by the search
   * @throws RuntimeExction wrapping any non-{@link LDAPException} {@link Exception}
   */
  protected List<LdapUserData> searchDirectory(
      String filter,
      LDAPConnection conn,
      LdapEntryMapper mapper,
      String[] searchResultPhysicalAttributeNames,
      String searchBaseDn,
      int maxResults)
      throws LDAPException {

    List results = null;
    int nthRetry = -1;
    int nNullResults = 0;
    int nConnectFailures = 0;
    int nSearchFailures = 0;
    int nMapFailures = 0;
    StringBuffer track = new StringBuffer();
    outer:
    try {
      nSearches++;
      inner:
      while (true) {
        nthRetry++;
        track.append(nthRetry);
        try {
          try {
            results =
                super.searchDirectory(
                    filter,
                    conn,
                    mapper,
                    searchResultPhysicalAttributeNames,
                    searchBaseDn,
                    maxResults);
            if (null == results) { // just in case:  handle same as exception
              M_log.warn(
                  "searchDirectory() null return on filter==" + filter + ", retry==" + nthRetry);
              throw new LDAPException();
            }
          } catch (LDAPConnectionException e) {
            track.append("c");
            throw (e);
          } catch (LDAPSearchException e) {
            track.append("s");
            throw (e);
          } catch (LDAPMapException e) {
            track.append("m");
            throw (e);
          } catch (LDAPException e) {
            track.append("?");
            throw (e);
          }
          track.append("!");
          M_log.debug("searchDirectory() success on filter==" + filter + ", retry==" + nthRetry);
          break inner; // 1st way to exit loop:  success on this iteration
        } catch (LDAPException e) {
          M_log.warn("searchDirectory() exception on filter==" + filter + ", retry==" + nthRetry);
          if (nthRetry >= maxRetries) {
            throw e; // 2nd way to exit loop:  failure on last iteration
          }
          conn = null; // don't reuse a failed connection as it might need reset from time-out
          // calling code handles its conn/pool management as before.
        }
      }
    } finally {
      String msg = "searchDirectory() processing of filter==" + filter + ": " + track;
      /* "track" msg legend:
      	numeral indicates which (re)try:  0=initial try, 1=1st retry, 2=2nd retry, etc.
      	!= overall success of current (re)try
      	anything else indicates failure by processing phase it occurred in:
      	c= during get connection
      	s= during do search
      	m= during map attributes, ldap to sakai
      	?= didn't determine
      	asynchronous underlying implementation makes phase indication more suggestive than definitive.  however this is,
      	underlying reason seems always to be a connection timeout caught too late to handle gracefully
         track examples:
      	0! = success on initial try (now usual w/ connection validator/s configured)
      	0m1! = failure on initial try during mapping phase, success on 1st retry
      */
      if ("0!".equals(track.toString())) { // be quiet unless curious
        M_log.debug(msg); // success w/o retry needed
      } else {
        M_log.warn(msg); // failure or success w/ retry needed
      }

      if (M_log.isDebugEnabled() || (0 == (nSearches % statLogPeriod))) {
        if (connectNewSuccess.n > 0) {
          msg = "ldap connection duration stats (new conn successes): " + connectNewSuccess;
          if (M_log.isDebugEnabled()) {
            M_log.debug(msg);
          } else {
            M_log.warn(msg);
          }
        }
        if (connectNewFailure.n > 0) {
          msg = "ldap connection duration stats (new conn failures): " + connectNewFailure;
          if (M_log.isDebugEnabled()) {
            M_log.debug(msg);
          } else {
            M_log.warn(msg);
          }
        }

        if (searchParmSuccess.n > 0) {
          msg = "ldap search duration stats (parm conn successes): " + searchParmSuccess;
          if (M_log.isDebugEnabled()) {
            M_log.debug(msg);
          } else {
            M_log.warn(msg);
          }
        }
        if (searchParmFailure.n > 0) {
          msg = "ldap search duration stats (parm conn failures): " + searchParmFailure;
          if (M_log.isDebugEnabled()) {
            M_log.debug(msg);
          } else {
            M_log.warn(msg);
          }
        }
        if (searchNewSuccess.n > 0) {
          msg = "ldap search duration stats (new conn successes): " + searchNewSuccess;
          if (M_log.isDebugEnabled()) {
            M_log.debug(msg);
          } else {
            M_log.warn(msg);
          }
        }
        if (searchNewFailure.n > 0) {
          msg = "ldap search duration stats (new conn failures): " + searchNewFailure;
          if (M_log.isDebugEnabled()) {
            M_log.debug(msg);
          } else {
            M_log.warn(msg);
          }
        }

        if (mapParmSuccess.n > 0) {
          msg = "ldap map duration stats (parm conn successes): " + mapParmSuccess;
          if (M_log.isDebugEnabled()) {
            M_log.debug(msg);
          } else {
            M_log.warn(msg);
          }
        }
        if (mapParmFailure.n > 0) {
          msg = "ldap map duration stats (parm conn failures): " + mapParmFailure;
          if (M_log.isDebugEnabled()) {
            M_log.debug(msg);
          } else {
            M_log.warn(msg);
          }
        }
        if (mapNewSuccess.n > 0) {
          msg = "ldap map duration stats (new conn successes): " + mapNewSuccess;
          if (M_log.isDebugEnabled()) {
            M_log.debug(msg);
          } else {
            M_log.warn(msg);
          }
        }
        if (mapNewFailure.n > 0) {
          msg = "ldap map duration stats (new conn failures): " + mapNewFailure;
          if (M_log.isDebugEnabled()) {
            M_log.debug(msg);
          } else {
            M_log.warn(msg);
          }
        }
      }
    }
    return results;
  }
}
