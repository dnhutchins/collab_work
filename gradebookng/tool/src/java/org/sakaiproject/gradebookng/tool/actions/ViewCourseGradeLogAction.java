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
package org.sakaiproject.gradebookng.tool.actions;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.model.Model;
import org.sakaiproject.gradebookng.tool.model.GbModalWindow;
import org.sakaiproject.gradebookng.tool.pages.GradebookPage;
import org.sakaiproject.gradebookng.tool.panels.CourseGradeOverrideLogPanel;

public class ViewCourseGradeLogAction extends InjectableAction implements Serializable {

  private static final long serialVersionUID = 1L;

  public ViewCourseGradeLogAction() {}

  @Override
  public ActionResponse handleEvent(final JsonNode params, final AjaxRequestTarget target) {
    final String studentUuid = params.get("studentId").asText();

    final GradebookPage page = (GradebookPage) target.getPage();
    final GbModalWindow window = page.getUpdateCourseGradeDisplayWindow();

    final Map<String, String> logModelData = new HashMap<>();
    logModelData.put("studentUuid", studentUuid);

    window.setStudentToReturnFocusTo(studentUuid);
    window.setReturnFocusToCourseGrade();
    window.setContent(
        new CourseGradeOverrideLogPanel(window.getContentId(), Model.ofMap(logModelData), window));
    window.showUnloadConfirmation(false);
    window.show(target);

    return new EmptyOkResponse();
  }
}
