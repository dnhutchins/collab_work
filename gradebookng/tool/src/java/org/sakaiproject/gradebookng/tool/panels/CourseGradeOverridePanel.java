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
package org.sakaiproject.gradebookng.tool.panels;

import java.text.NumberFormat;
import java.text.ParsePosition;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.form.AjaxSubmitLink;
import org.apache.wicket.extensions.ajax.markup.html.modal.ModalWindow;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.basic.MultiLineLabel;
import org.apache.wicket.markup.html.form.DropDownChoice;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.panel.FeedbackPanel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.PropertyModel;
import org.apache.wicket.model.ResourceModel;
import org.apache.wicket.model.StringResourceModel;
import org.sakaiproject.gradebookng.business.GbCategoryType;
import org.sakaiproject.gradebookng.business.GbRole;
import org.sakaiproject.gradebookng.business.model.GbCourseGradeOverride;
import org.sakaiproject.gradebookng.business.model.GbUser;
import org.sakaiproject.gradebookng.business.util.CourseGradeFormatter;
import org.sakaiproject.gradebookng.tool.component.GbAjaxButton;
import org.sakaiproject.gradebookng.tool.component.GbFeedbackPanel;
import org.sakaiproject.gradebookng.tool.model.GbModalWindow;
import org.sakaiproject.gradebookng.tool.pages.GradebookPage;
import org.sakaiproject.service.gradebook.shared.CourseGrade;
import org.sakaiproject.service.gradebook.shared.GradebookInformation;
import org.sakaiproject.tool.gradebook.GradeMapping;
import org.sakaiproject.tool.gradebook.Gradebook;

/**
 * Panel for the course grade override window
 *
 * <p>Note that validation is disabled when final grade mode is activated.
 *
 * @author Steve Swinsburg (steve.swinsburg@gmail.com)
 */
@Slf4j
public class CourseGradeOverridePanel extends BasePanel {

  private static final long serialVersionUID = 1L;

  private final ModalWindow window;

  WebMarkupContainer overrideWrap;
  ListView<GbCourseGradeOverride> overrideView;

  public CourseGradeOverridePanel(
      final String id, final IModel<String> model, final ModalWindow window) {
    super(id, model);
    this.window = window;
  }

  @Override
  public void onInitialize() {
    super.onInitialize();

    this.setOutputMarkupId(true);

    final GradebookPage gradebookPage = (GradebookPage) getPage();

    // unpack model
    final String studentUuid = (String) getDefaultModelObject();

    // get the rest of the data we need
    // TODO this could all be passed in through the model if it was changed to a map, as per
    // CourseGradeItemCellPanel...
    final GbUser studentUser = this.businessService.getUser(studentUuid);
    final String currentUserUuid = getCurrentUserId();
    final Locale currentUserLocale = this.businessService.getUserPreferredLocale();
    final GbRole currentUserRole = getUserRole();
    final Gradebook gradebook = getGradebook();
    final boolean courseGradeVisible = this.businessService.isCourseGradeVisible(currentUserUuid);

    final HashMap<String, GradeMapping> availableGradeMappings =
        this.businessService.getUsedGradeMappings();

    final CourseGrade courseGrade =
        this.businessService.getCourseGrade(studentUuid, availableGradeMappings);
    final CourseGradeFormatter courseGradeFormatter =
        new CourseGradeFormatter(
            gradebook, currentUserRole, courseGradeVisible, false, false, false);

    final CourseGradeFormatter scoreFormatter =
        new CourseGradeFormatter(
            gradebook, currentUserRole, courseGradeVisible, true, false, false);

    // heading
    CourseGradeOverridePanel.this.window.setTitle(
        (new StringResourceModel(
                "heading.coursegrade",
                null,
                new Object[] {studentUser.getDisplayName(), studentUser.getDisplayId()}))
            .getString());

    // form model
    final Model<String> formModel = new Model<String>(courseGrade.getEnteredGrade());

    // form
    final Form<String> form = new Form<String>("form", formModel);

    form.add(new Label("studentName", studentUser.getDisplayName()));
    form.add(new Label("studentEid", studentUser.getDisplayId()));

    form.add(new Label("totalScore", scoreFormatter.format(courseGrade, null, false, true)));

    // scheme-based override table
    List<GbCourseGradeOverride> overrides =
        this.businessService.getGbCourseGradeOverridesForStudent(studentUuid);
    this.overrideWrap = new WebMarkupContainer("overrideWrap");
    this.overrideView =
        new ListView<GbCourseGradeOverride>("overrideView", overrides) {
          private static final long serialVersionUid = 1L;

          @Override
          protected void populateItem(final ListItem<GbCourseGradeOverride> item) {
            final GbCourseGradeOverride rowOverride = item.getModelObject();
            final String rowScheme = rowOverride.getScheme();
            final GradeMapping rowGradeMapping = availableGradeMappings.get(rowScheme);
            final List<String> gradeList = new ArrayList<String>();
            final String rowEnteredGrade = rowOverride.getGrade();
            final List<String> rosterList = rowOverride.getRosters();
            Collections.sort(rosterList);

            // scheme
            final Label scheme = new Label("scheme", rowGradeMapping.getName());
            item.add(scheme);

            // rosters
            String rosterDisplayString;
            if (rosterList.size() > 0) {
              final List<String> formattedRosters = new ArrayList();
              for (String roster : rosterList) {
                formattedRosters.add(businessService.formatRosterDisplay(roster));
              }
              rosterDisplayString = StringUtils.join(formattedRosters, "\n");
            } else {
              rosterDisplayString = "none";
            }
            final MultiLineLabel rosters = new MultiLineLabel("rosters", rosterDisplayString);
            item.add(rosters);

            // mapped letter grade
            HashMap<String, String> rowSchemeList = new HashMap();
            rowSchemeList.put(rowScheme, rowGradeMapping.getName());
            final Label mappedGrade =
                new Label(
                    "letter", courseGradeFormatter.format(courseGrade, rowSchemeList, true, false));
            item.add(mappedGrade);

            // override field (dropdown)
            // gradeList.add(null);
            if (rowGradeMapping != null) gradeList.addAll(rowGradeMapping.getGrades());
            final DropDownChoice<String> overrideField =
                new DropDownChoice<String>(
                    "overrideGrade", new PropertyModel<String>(rowOverride, "grade"), gradeList) {
                  @Override
                  protected String getNullValidDisplayValue() {
                    return "None";
                  }
                };
            overrideField.setNullValid(true);
            item.add(overrideField);

            // log link
            final Map<String, String> logModelData = new HashMap<>();
            logModelData.put("studentUuid", studentUuid);
            logModelData.put("gradingScheme", rowScheme);
            item.add(
                new GbAjaxButton("courseGradeOverrideLog") {
                  private static final long serialVersionUID = 1L;

                  @Override
                  public void onSubmit(final AjaxRequestTarget target, final Form<?> form) {
                    final GbModalWindow window = gradebookPage.getCourseGradeOverrideLogWindow();
                    window.setComponentToReturnFocusTo(this);
                    window.setContent(
                        new CourseGradeOverrideLogPanel(
                            window.getContentId(), Model.ofMap(logModelData), window));
                    window.showUnloadConfirmation(false);
                    window.show(target);
                  }
                });
          }
        };

    this.overrideWrap.add(this.overrideView);
    this.overrideWrap.setOutputMarkupId(true);
    form.add(overrideWrap);

    final GbAjaxButton submit =
        new GbAjaxButton("submit") {
          private static final long serialVersionUID = 1L;

          @Override
          public void onSubmit(final AjaxRequestTarget target, final Form<?> form) {
            final List<GbCourseGradeOverride> newCourseGradeOverrides =
                CourseGradeOverridePanel.this.overrideView.getModelObject();
            if (newCourseGradeOverrides == null) {
              return;
            }

            if (newCourseGradeOverrides.size() == 0) {
              return;
            }

            final GradebookInformation gbInfo =
                CourseGradeOverridePanel.this.businessService.getGradebookSettings();

            final String defaultGradingScheme = gbInfo.getSelectedGradingScaleUid();

            // validate the grade entered is a valid one for the selected grading schema
            // though we allow blank grades so the override is removed
            // Note: validation is not enforced for final grade mode
            boolean totalSuccess = false;
            boolean lastSuccess = true;
            for (GbCourseGradeOverride newCourseGradeOverride : newCourseGradeOverrides) {
              final String gradeScheme = newCourseGradeOverride.getScheme();
              String newGrade = newCourseGradeOverride.getGrade();
              if (StringUtils.isNotBlank(newGrade)) {
                String lookupScheme = gradeScheme;
                if (StringUtils.isBlank(lookupScheme)) {
                  lookupScheme = defaultGradingScheme;
                }
                final Map<String, Double> schema =
                    availableGradeMappings.get(lookupScheme).getGradeMap();
                if (!schema.containsKey(newGrade)) {
                  try {
                    newGrade = getGradeFromNumber(newGrade, schema, currentUserLocale);
                  } catch (NumberFormatException e) {
                    error(new ResourceModel("message.addcoursegradeoverride.invalid").getObject());
                    target.addChildren(form, FeedbackPanel.class);
                    return;
                  }
                }
              }

              // save
              final boolean success =
                  CourseGradeOverridePanel.this.businessService.updateCourseGrade(
                      studentUuid, gradeScheme, newGrade);

              if (success) {
                totalSuccess = lastSuccess && success;
              } else {
                error(new ResourceModel("message.addcoursegradeoverride.error").getObject());
                target.addChildren(form, FeedbackPanel.class);
              }

              lastSuccess = success;
            }

            if (totalSuccess) {
              String successMessage =
                  new StringResourceModel(
                          "message.addcoursegradeoverride.success",
                          null,
                          new Object[] {studentUser.getDisplayId()})
                      .getString();
              getSession().success(successMessage);
              setResponsePage(getPage().getPageClass());
            }
          }
        };
    form.add(submit);

    // feedback panel
    form.add(new GbFeedbackPanel("feedback"));

    // cancel button
    final GbAjaxButton cancel =
        new GbAjaxButton("cancel") {
          private static final long serialVersionUID = 1L;

          @Override
          public void onSubmit(final AjaxRequestTarget target, final Form<?> f) {
            CourseGradeOverridePanel.this.window.close(target);
          }
        };
    cancel.setDefaultFormProcessing(false);
    form.add(cancel);

    // revert link
    final AjaxSubmitLink revertLink =
        new AjaxSubmitLink("revertOverride", form) {
          private static final long serialVersionUID = 1L;

          @Override
          public void onSubmit(final AjaxRequestTarget target, final Form<?> f) {
            final boolean success =
                CourseGradeOverridePanel.this.businessService.updateCourseGrade(studentUuid, null);
            if (success) {
              getSession().success(getString("message.addcoursegradeoverride.success"));
              setResponsePage(getPage().getPageClass());
            } else {
              error(new ResourceModel("message.addcoursegradeoverride.error").getObject());
              target.addChildren(form, FeedbackPanel.class);
            }
          }

          @Override
          public boolean isVisible() {
            return StringUtils.isNotBlank(formModel.getObject());
          }
        };
    revertLink.setDefaultFormProcessing(false);
    form.add(revertLink);

    add(form);
  }

  /**
   * Helper to format the points display
   *
   * @param courseGrade the {@link CourseGrade}
   * @param gradebook the {@link Gradebook} which has the settings
   * @return fully formatted string ready for display
   */
  private String formatPoints(final CourseGrade courseGrade, final Gradebook gradebook) {

    String rval;

    // only display points if not weighted category type
    final GbCategoryType categoryType = GbCategoryType.valueOf(gradebook.getCategory_type());
    if (categoryType != GbCategoryType.WEIGHTED_CATEGORY) {

      final Double pointsEarned = courseGrade.getPointsEarned();
      final Double totalPointsPossible = courseGrade.getTotalPointsPossible();

      if (pointsEarned != null && totalPointsPossible != null) {
        rval =
            new StringResourceModel(
                    "coursegrade.display.points-first",
                    null,
                    new Object[] {pointsEarned, totalPointsPossible})
                .getString();
      } else {
        rval = getString("coursegrade.display.points-none");
      }
    } else {
      rval = getString("coursegrade.display.points-none");
    }

    return rval;
  }

  /**
   * Helper to accept numerical grades and get the scale value. Returns the scale whose value equals
   * to the numeric value received, or if it doesn't exists, the highest value lower.
   *
   * @param newGrade the grade to convert
   * @param schema the current schema of Gradebook
   * @param currentUserLocale the locale to format the grade with the right decimal separator
   * @return fully formatted string ready for display
   */
  private String getGradeFromNumber(
      String newGrade, Map<String, Double> schema, Locale currentUserLocale) {
    Double currentGradeValue = new Double(0.0);
    Double maxValue = new Double(0.0);
    try {
      NumberFormat nf = NumberFormat.getInstance(currentUserLocale);
      ParsePosition parsePosition = new ParsePosition(0);
      Number n = nf.parse(newGrade, parsePosition);
      if (parsePosition.getIndex() != newGrade.length())
        throw new NumberFormatException("Grade has a bad format.");
      Double dValue = n.doubleValue();

      for (Entry<String, Double> entry : schema.entrySet()) {
        Double tempValue = entry.getValue();
        if (dValue.equals(tempValue)) {
          return entry.getKey();
        } else {
          if (maxValue.compareTo(tempValue) < 0) maxValue = tempValue;
          if ((dValue.compareTo(tempValue) > 0) && (tempValue.compareTo(currentGradeValue) >= 0)) {
            currentGradeValue = tempValue;
            newGrade = entry.getKey();
          }
        }
        if (dValue < 0) throw new NumberFormatException("Grade cannot be lower than 0.");
        if (dValue.compareTo(maxValue) > 0 && dValue > 100)
          throw new NumberFormatException(
              "Grade exceeds the maximum number allowed in current scale.");
      }
      return newGrade;
    } catch (NumberFormatException e) {
      throw new NumberFormatException("Grade is not a number, neither a scale value.");
    }
  }
}
