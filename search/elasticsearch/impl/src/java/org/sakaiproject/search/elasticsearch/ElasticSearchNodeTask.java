package org.sakaiproject.search.elasticsearch;

import org.elasticsearch.tasks.TaskInfo;
import org.sakaiproject.search.api.SearchNodeTask;

public class ElasticSearchNodeTask implements SearchNodeTask {

  private String ACTION;
  private String TYPE;
  private String PARENTTASKID;
  private String TASKID;
  private String RUNNINGTIMEMS;

  public ElasticSearchNodeTask(TaskInfo task) {
    this.ACTION = task.getAction();
    this.TYPE = task.getType();
    this.PARENTTASKID = String.valueOf(task.getParentTaskId().getId());
    this.TASKID = String.valueOf(task.getId());
    this.RUNNINGTIMEMS = String.valueOf(task.getRunningTimeNanos() / 1000 / 1000);
  }

  @Override
  public String getAction() {
    return this.ACTION;
  }

  @Override
  public String getType() {
    return this.TYPE;
  }

  @Override
  public String getParentTaskId() {
    return this.PARENTTASKID;
  }

  @Override
  public String getTaskId() {
    return this.TASKID;
  }

  @Override
  public String getRunningTimeMs() {
    return this.RUNNINGTIMEMS;
  }
}
