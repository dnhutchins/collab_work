/**
 * Copyright (c) 2003-2017 The Apereo Foundation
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
package org.sakaiproject.tool.gradebook;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Represents the grading events for a group of students in a particular gradebook
 *
 * @author <a href="mailto:jholtzman@berkeley.edu">Josh Holtzman</a>
 */
public class GradingEvents implements Serializable {
  private Map<String, List<GradingEvent>> studentsToEventsMap = new HashMap<>();

  /**
   * Returns a list of grading events, which may be empty if none exist.
   *
   * @param studentId
   * @return
   */
  public List<GradingEvent> getEvents(String studentId) {
    List<GradingEvent> list = studentsToEventsMap.get(studentId);
    if (list == null) {
      list = new ArrayList<>();
    }
    return list;
  }

  public List getEvents(String studentId, String filter) {
    List gradingEvents = (List) this.getEvents(studentId);
    List returnEvents = new ArrayList();

    if (gradingEvents != null) {
      for (Iterator geIter = gradingEvents.iterator(); geIter.hasNext(); ) {
        GradingEvent ge = (GradingEvent) geIter.next();
        if (Objects.equals(filter, ge.getFilter())) {

          returnEvents.add(ge);
        }
      }
    }

    return returnEvents;
  }

  public void addEvent(GradingEvent event) {
    String studentId = event.getStudentId();
    List<GradingEvent> list =
        studentsToEventsMap.computeIfAbsent(studentId, k -> new ArrayList<>());
    list.add(event);
  }
}
