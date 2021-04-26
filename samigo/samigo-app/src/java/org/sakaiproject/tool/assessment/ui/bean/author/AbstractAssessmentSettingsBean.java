package org.sakaiproject.tool.assessment.ui.bean.author;

import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.site.api.Group;
import org.sakaiproject.site.cover.SiteService;
import org.sakaiproject.tool.api.ToolManager;
import org.sakaiproject.user.api.UserNotDefinedException;
import org.sakaiproject.user.cover.UserDirectoryService;

@Slf4j
public abstract class AbstractAssessmentSettingsBean {

  @Resource(name = "org.sakaiproject.tool.api.ToolManager")
  protected ToolManager toolManager;

  public String getGroupName(String groupId) {
    String name = "";
    if (!StringUtils.isEmpty(groupId)) {
      try {
        Group group =
            SiteService.getSite(toolManager.getCurrentPlacement().getContext()).getGroup(groupId);
        name = group.getTitle();
      } catch (IdUnusedException e) {
        log.debug("Could not find group '{}' from assessment settings", groupId);
      }
    }
    return name;
  }

  public String getUserSortName(String userId) {
    String name = "";
    if (!StringUtils.isEmpty(userId)) {
      try {
        name = UserDirectoryService.getUser(userId).getSortName();
      } catch (UserNotDefinedException e) {
        log.debug("Could not find user '{}' from assessment settings", userId);
      }
    }
    return name;
  }
}
