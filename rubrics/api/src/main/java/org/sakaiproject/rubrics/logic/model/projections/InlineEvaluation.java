/**
 * ********************************************************************************
 *
 * <p>Copyright (c) 2017 The Sakai Foundation
 *
 * <p>Original developers:
 *
 * <p>Unicon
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
package org.sakaiproject.rubrics.logic.model.projections;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.util.List;
import org.sakaiproject.rubrics.logic.model.CriterionOutcome;
import org.sakaiproject.rubrics.logic.model.Evaluation;
import org.sakaiproject.rubrics.logic.model.Metadata;
import org.sakaiproject.rubrics.logic.model.ToolItemRubricAssociation;
import org.springframework.data.rest.core.config.Projection;

@Projection(
  name = "inlineEvaluation",
  types = {Evaluation.class}
)
@JsonPropertyOrder({
  "id",
  "evaluatorId",
  "evaluatedItemId",
  "evaluatedItemOwnerId",
  "overallComment",
  "metadata",
  "toolItemRubricAssociation",
  "criterionOutcomes"
})
public interface InlineEvaluation {

  Long getId();

  String getEvaluatorId();

  String getEvaluatedItemId();

  String getEvaluatedItemOwnerId();

  String getOverallComment();

  ToolItemRubricAssociation getToolItemRubricAssociation();

  List<CriterionOutcome> getCriterionOutcomes();

  Metadata getMetadata();
}
