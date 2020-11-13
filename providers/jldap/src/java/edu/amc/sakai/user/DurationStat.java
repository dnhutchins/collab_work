/**
 * ******************************************************************************** $URL:
 * https://source.sakaiproject.org/svn/providers/tags/sakai-2.8.1/jldap/src/java/edu/amc/sakai/user/Duration.java
 * $ $Id: Duration.java 93969 2011-06-22 23:02:32Z ottenhoff@longsight.com $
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

import java.text.DecimalFormat;

/**
 * Aux class to support retrying code for JLDAPDirectoryProvider.
 *
 * @author Bill Niebel, University of Virginia
 */
class DurationStat {
  static DecimalFormat df = new DecimalFormat();
  long lastSeen = 0;
  long lastSeenAt = 0;

  long min = Long.MAX_VALUE;
  long minAt = 0;

  long max = 0;
  long maxAt = 0;

  long sum = 0;
  long n = 0;

  // sync thought not worth it
  boolean update(long current, long currentAt) {
    lastSeen = current;
    lastSeenAt = currentAt;
    n++;
    sum += current;
    boolean change = false;
    if (max < current) {
      max = current;
      maxAt = currentAt;
      change = true;
    }
    if (current < min) {
      min = current;
      minAt = currentAt;
      change = true;
    }
    return change;
  }

  public String toString() {
    double mean = 0.0;
    if (n > 0) {
      mean = sum / n;
    }
    String temp =
        "lastSeen("
            + lastSeenAt
            + ")="
            + df.format(lastSeen)
            + "\tmin("
            + minAt
            + ")="
            + df.format(min)
            + "\tmean("
            + n
            + ")="
            + df.format(mean)
            + "\tmax("
            + maxAt
            + ")="
            + df.format(max);
    return temp;
  }
}
