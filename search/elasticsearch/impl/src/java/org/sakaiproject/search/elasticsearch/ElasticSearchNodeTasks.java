package org.sakaiproject.search.elasticsearch;

import java.util.ArrayList;
import java.util.List;
import org.elasticsearch.tasks.TaskInfo;
import org.sakaiproject.search.api.SearchNodeTask;
import org.sakaiproject.search.api.SearchNodeTasks;

public class ElasticSearchNodeTasks implements SearchNodeTasks {

  private List<SearchNodeTask> nodeTasks;

  public ElasticSearchNodeTasks(List<TaskInfo> taskList) {
    this.nodeTasks = new ArrayList<>();
    for (TaskInfo taskInfo : taskList) {
      this.nodeTasks.add(new ElasticSearchNodeTask(taskInfo));
    }
  }

  @Override
  public List<SearchNodeTask> getNodeTasks() {
    return this.nodeTasks;
  }
}
