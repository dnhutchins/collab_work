/**
 * $Id: $ $URL: $
 *
 * <p>************************************************************************* Copyright (c) 2013
 * The Apereo Foundation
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
 */
package org.sakaiproject.content;

import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.sakaiproject.component.api.ServerConfigurationService;
import org.sakaiproject.content.api.ContentHostingService;
import org.sakaiproject.content.api.ContentResource;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.exception.InUseException;
import org.sakaiproject.exception.PermissionException;
import org.sakaiproject.exception.TypeException;
import org.sakaiproject.time.api.Time;
import org.sakaiproject.time.api.TimeService;
import org.sakaiproject.tool.api.Session;
import org.sakaiproject.tool.api.SessionManager;

/**
 * Job to remove old delete content from content hosting. This is in a separate project as the
 * kernel (content hosting) can't bind to stuff outside it.
 *
 * @author buckett
 */
@Slf4j
public class CleanupDeletedContent implements Job {

  private ContentHostingService chs;
  private ServerConfigurationService scs;
  private TimeService ts;
  private SessionManager sm;

  public void setContentHostingService(ContentHostingService chs) {
    this.chs = chs;
  }

  public void setServerConfigurationService(ServerConfigurationService scs) {
    this.scs = scs;
  }

  public void setTimeService(TimeService ts) {
    this.ts = ts;
  }

  public void setSessionManager(SessionManager sm) {
    this.sm = sm;
  }

  public void execute(JobExecutionContext context) throws JobExecutionException {
    log.info("CleanupDeletedContent Job starting.");

    Session sakaiSession = sm.getCurrentSession();
    sakaiSession.setUserId("admin");
    sakaiSession.setUserEid("admin");

    long daysToKeep = scs.getInt("content.keep.deleted.files.days", 30);
    long yearsToIterate = scs.getInt("content.keep.deleted.files.iterate.years", 0);

    long currentTime = System.currentTimeMillis();

    if (yearsToIterate > 0) {
      // when processing in yearly batches, run from oldest batch to newest
      for (long y = yearsToIterate; (y * 365) > daysToKeep; y--) {
        long oDays = 365 * y;
        long nDays = ((365 * (y - 1)) <= daysToKeep) ? daysToKeep : (365 * (y - 1));

        Time after = ts.newTime(currentTime - (oDays * 1000 * 60 * 60 * 24));
        Time before = ts.newTime(currentTime - (nDays * 1000 * 60 * 60 * 24));

        processDeletedResourcesBetween(after, before);
      }
    } else {
      // when not processing batches (default) process all older than daysToKeep
      Time before = ts.newTime(currentTime - (daysToKeep * 1000 * 60 * 60 * 24));
      processDeletedResourcesBetween(null, before);
    }

    // log finish
    log.info("CleanupDeletedContent Job finished.");
  }

  private void processDeletedResourcesBetween(Time startTime, Time endTime) {

    String after = convertToMysqlDate(startTime);
    String before = convertToMysqlDate(endTime);

    List<ContentResource> deleted =
        (List<ContentResource>) chs.getAllDeletedResourcesBetween("/", after, before);
    if (startTime == null) {
      log.info(
          "Looking at {} resources, and removing anything older than {}", deleted.size(), before);
    } else {
      log.info(
          "Looking at {} resources, and removing anything between {} and {}",
          deleted.size(),
          after,
          before);
    }
    int removed = 0, attempted = 0;
    long totalSize = 0, removedSize = 0;
    for (ContentResource resource : deleted) {
      // We can't get at the deleted field in the DB but the modification
      // time is updated when it's deleted.
      long size = resource.getContentLength();
      totalSize += size;
      try {
        attempted++;
        chs.removeDeletedResource(resource.getId());
        removed++;
        removedSize += size;
      } catch (PermissionException e) {
        log.warn("Failed to remove due to lack of permission: " + resource.getId());
      } catch (IdUnusedException e) {
        log.warn("Failed to remove due to not beging able to find: " + resource.getId());
      } catch (TypeException e) {
        log.warn("Failed to remove due to type exception: " + resource.getId());
      } catch (InUseException e) {
        log.warn("Failed to remove due resource being in use: " + resource.getId());
      }
    }
    int failed = attempted - removed;
    log.info(
        "Out of {}(~{}) deleted resources, successfully removed {}(~{}), failed resources: {}",
        deleted.size(),
        formatSize(totalSize),
        removed,
        formatSize(removedSize),
        failed);
  }

  // return format YYYY-MM-DD hh:mm:ss
  private String convertToMysqlDate(Time time) {
    if (time == null) return null;

    return time.toStringLocal().substring(0, 4)
        + "-"
        + time.toStringLocal().substring(4, 6)
        + "-"
        + time.toStringLocal().substring(6, 8)
        + " "
        + time.toStringLocal().substring(8, 10)
        + ":"
        + time.toStringLocal().substring(10, 12)
        + ":"
        + time.toStringLocal().substring(12, 14);
  }

  static String formatSize(long size) {
    if (size >= 1L << 30) {
      return "" + (size / 1L >> 30) + "Gb";
    } else if (size >= 1L << 20) {
      return "" + (size / 1L >> 20) + "Mb";
    } else if (size >= 1L << 10) {
      return "" + (size / 1L >> 10) + "kb";
    } else {
      return "" + size + "b";
    }
  }
}
