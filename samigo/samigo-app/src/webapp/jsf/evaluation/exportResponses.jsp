<%@ page contentType="text/html;charset=utf-8" pageEncoding="utf-8" %>
<%@ taglib uri="http://java.sun.com/jsf/html" prefix="h" %>
<%@ taglib uri="http://java.sun.com/jsf/core" prefix="f" %>
<%@ taglib uri="http://www.sakaiproject.org/samigo" prefix="samigo" %>
<%@ taglib uri="http://sakaiproject.org/jsf2/sakai" prefix="sakai" %>

<!DOCTYPE html
  PUBLIC "-//W3C//DTD XHTML 1.0 Transitional//EN" "http://www.w3.org/TR/xhtml1/DTD/xhtml1-transitional.dtd">
<!--
<%--
***********************************************************************************
*
* Copyright (c) 2007 The Sakai Foundation.
*
* Licensed under the Educational Community License, Version 2.0 (the "License");
* you may not use this file except in compliance with the License.
* You may obtain a copy of the License at
*
*      http://www.osedu.org/licenses/ECL-2.0
*
* Unless required by applicable law or agreed to in writing, software
* distributed under the License is distributed on an "AS IS" BASIS,
* WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
* See the License for the specific language governing permissions and
* limitations under the License. 
*
**********************************************************************************/
--%>
-->
<f:view>
  <html xmlns="http://www.w3.org/1999/xhtml" lang="en" xml:lang="en">

  <head><%= request.getAttribute("html.head") %>
    <title>
      <h:outputText value="#{commonMessages.export_action}" />
    </title>
    <script type="text/javascript" src="/library/webjars/js-xlsx-style/0.8.6/dist/xlsx.full.min.js"></script>
    <script type="text/javascript" src="/library/webjars/jquery/1.11.3/jquery.min.js"></script>
    <script type="text/javascript" src="/library/webjars/jquery-ui/1.11.3/jquery-ui.min.js"></script>
    <script type="text/javascript" src="/library/webjars/FileSaver.js/0.0.2/FileSaver.min.js"></script>

      <script>
        samigoStrings = ${exportResponses.exportStrings};

        // Populate the question type discriptors, array of strings, where the index is the question type
        questionTypes = ["", samigoStrings.export_type_1, samigoStrings.export_type_2,
          samigoStrings.export_type_3, samigoStrings.export_type_4,
          samigoStrings.export_type_5, samigoStrings.export_type_6,
          samigoStrings.export_type_7, samigoStrings.export_type_8,
          samigoStrings.export_type_9, "", samigoStrings.export_type_11,
          samigoStrings.export_type_12, samigoStrings.export_type_13,
          samigoStrings.export_type_14, samigoStrings.export_type_15
        ];

        // Populate the answer detail field names, array of strings, where the index is the question type
        questionTextColumnName = ["", samigoStrings.export_option, samigoStrings.export_option,
          samigoStrings.export_option, samigoStrings.export_option,
          samigoStrings.export_model_answer, "", "", samigoStrings.export_answer,
          "", "", samigoStrings.export_value, samigoStrings.export_option,
          samigoStrings.export_selection, "", samigoStrings.export_value
        ];
      </script>

    <script type="text/javascript" src="/samigo-app/js/ssf.js"></script>
    <script type="text/javascript" src="/samigo-app/js/exportPreview.js"></script>
    <script type="text/javascript" src="/samigo-app/js/exportAssessment.js"></script>
    <link href="/library/skin/ui-tabs.css" rel="stylesheet">

  </head>

  <body onload="<%= request.getAttribute("html.body.onload") %>">
    <div class="portletBody">

      <!-- content... -->
      <h:form id="editTotalResults">
        <h:inputHidden id="publishedId" value="#{totalScores.publishedId}" />
        <h:inputHidden id="itemId" value="#{totalScores.firstItem}" />

        <!-- HEADINGS -->
        <%@ include file="/jsf/evaluation/evaluationHeadings.jsp" %>

        <h:panelGrid columns="1">
          <h:panelGroup>
            <f:verbatim>
              <h3>
            </f:verbatim>
            <h:outputText value="#{commonMessages.export_action}#{evaluationMessages.column} " escape="false" />
            <f:verbatim><span style="font-weight:normal !important;"></f:verbatim>
            <h:outputText value="#{exportResponses.assessmentName} " escape="false" />
            <f:verbatim></span></f:verbatim>
            <f:verbatim>
              </h3>
            </f:verbatim>
          </h:panelGroup>
        </h:panelGrid>

        <!-- Per UX, for formatting -->
        <div class="textBelowHeader">
          <h:outputText value="" />
        </div>

        <h:outputText value="<ul class='navIntraTool actionToolbar' role='menu'>" escape="false" />
        <h:outputText value="<li role='menuitem' class='firstToolBarItem'><span>" escape="false" />
        <h:commandLink title="#{evaluationMessages.t_submissionStatus}" action="submissionStatus" immediate="true">
          <h:outputText value="#{evaluationMessages.sub_status}" />
          <f:param name="allSubmissions" value="true" />
          <f:actionListener type="org.sakaiproject.tool.assessment.ui.listener.evaluation.SubmissionStatusListener" />
        </h:commandLink>

        <h:outputText value="</span><li role='menuitem'><span>" escape="false" />

        <h:commandLink title="#{evaluationMessages.t_totalScores}" action="totalScores" immediate="true">
          <f:actionListener type="org.sakaiproject.tool.assessment.ui.listener.evaluation.ResetTotalScoreListener" />
          <f:actionListener type="org.sakaiproject.tool.assessment.ui.listener.evaluation.TotalScoreListener" />
          <h:outputText value="#{commonMessages.total_scores}" />
        </h:commandLink>

        <h:outputText value="</span><li role='menuitem'><span>" rendered="#{totalScores.firstItem ne ''}"
          escape="false" />
        <h:commandLink title="#{evaluationMessages.t_questionScores}" action="questionScores" immediate="true"
          rendered="#{totalScores.firstItem ne ''}">
          <h:outputText value="#{evaluationMessages.q_view}" />
          <f:param name="allSubmissions" value="3" />
          <f:actionListener type="org.sakaiproject.tool.assessment.ui.listener.evaluation.ResetQuestionScoreListener" />
          <f:actionListener type="org.sakaiproject.tool.assessment.ui.listener.evaluation.QuestionScorePagerListener" />
          <f:actionListener type="org.sakaiproject.tool.assessment.ui.listener.evaluation.QuestionScoreListener" />
        </h:commandLink>

        <h:outputText value="</span><li role='menuitem'><span>" rendered="#{totalScores.firstItem ne ''}"
          escape="false" />

        <h:commandLink title="#{evaluationMessages.t_histogram}" action="histogramScores" immediate="true"
          rendered="#{totalScores.firstItem ne ''}">
          <h:outputText value="#{evaluationMessages.stat_view}" />
          <f:param name="hasNav" value="true" />
          <f:actionListener type="org.sakaiproject.tool.assessment.ui.listener.evaluation.HistogramListener" />
        </h:commandLink>

        <h:outputText value="</span><li role='menuitem'><span>" rendered="#{totalScores.firstItem ne ''}"
          escape="false" />

        <h:commandLink title="#{evaluationMessages.t_itemAnalysis}" action="detailedStatistics" immediate="true"
          rendered="#{totalScores.firstItem ne ''}">
          <h:outputText value="#{evaluationMessages.item_analysis}" />
          <f:param name="hasNav" value="true" />
          <f:actionListener type="org.sakaiproject.tool.assessment.ui.listener.evaluation.HistogramListener" />
        </h:commandLink>

        <h:outputText value="</span><li role='menuitem'><span class='current'>" escape="false" />
        <h:outputText value="#{commonMessages.export_action}" />

        <h:outputText value="</span><li role='menuitem'><span>" escape="false"
          rendered="#{totalScores.hasFileUpload}" />

        <h:commandLink title="#{evaluationMessages.t_title_download_file_submissions}" action="downloadFileSubmissions"
          immediate="true" rendered="#{totalScores.hasFileUpload}">
          <h:outputText value="#{evaluationMessages.title_download_file_submissions}" />
          <f:actionListener type="org.sakaiproject.tool.assessment.ui.listener.evaluation.ResetQuestionScoreListener" />
          <f:actionListener
            type="org.sakaiproject.tool.assessment.ui.listener.evaluation.DownloadFileSubmissionsListener" />
        </h:commandLink>

        <h:outputText value="</span></li></ul>" escape="false" />

        <f:verbatim><br /></f:verbatim>
        <h1 id="classicExport">Classic Export</h1>
        <div class="tier1">
          <h:panelGrid columns="1">
            <h:panelGroup>
              <h:outputText value="#{evaluationMessages.export_msg}" />
            </h:panelGroup>
            <h:outputText value=" " />
            <h:outputText value=" " />
            <h:panelGroup>
              <h:commandButton actionListener="#{exportResponses.exportExcel}" value="#{commonMessages.export_action}"
                id="exportButton" />
            </h:panelGroup>
          </h:panelGrid>
        </div>

        <f:verbatim><br /></f:verbatim>
        <f:verbatim><br /></f:verbatim>
        <h1 id="formattedExport">Formatted Export</h1>
	<div id="formattedExportWrap">
          <div id="formattedExportOptions">
            <fieldset aria-labelledby="formattedExport">
              <legend>Export Options</legend>
  	    <h4>Content Options</h4>
              <input type="checkbox" checked=true id="infoBlock" name="infoBlock" value="Info Block"
                onchange="buildExport()">
              <label for="infoBlock">Info Block</label>
              <input type="checkbox" checked=true id="oneLine" name="oneLine" value="Separate Parts"
                onchange="buildExport()">
              <label for="oneLine">Separate Parts</label>
              <input type="checkbox" checked=true id="showComments" name="showComments" value="Show Comments"
                onchange="buildExport()">
              <label for="showComments">Show Comments</label>
              <input type="checkbox" checked=true id="includeCorr" name="includeCorr" value="Question Correlation"
                onchange="buildExport()">
              <label for="includeCorr" id="includeCorrLabel">Question Correlation</label>
  	    <h4>Sheet Options</h4>
              <input type="checkbox" checked=true id="overviewResponses" name="overviewResponses" value="Overview"
                onchange="buildExport()">
              <label for="overviewResponses">Overview</label>
              <input type="checkbox" checked=true id="studentResponses" name="studentResponses" value="Student Responses"
                onchange="buildExport()">
              <label for="studentResponses">Student Responses</label>
              <input type="checkbox" checked=true id="questionDetails" name="questionDetails" value="Question Details"
                onchange="buildExport()">
              <label for="questionDetails">Question Details</label>
              <input type="checkbox" checked=true id="itemAnalysis" name="itemAnalysis" value="Item Analysis"
                onchange="buildExport()">
              <label for="itemAnalysis">Item Analysis</label>
            </fieldset>
            <button type="button" onclick='exportFile()' class="export" aria-labelledby="formattedExport">Export</button>
          </div>
          <fieldset aria-labelledby="formattedExport">
              <legend>Export Preview</legend>
          <div id="tab_holder" style="width: 85%">
            <div id="tabs">
              <ul id="preview_tab_items">
              </ul>
            </div>
          </div>
          </fieldset>
	</div>

      </h:form>

    </div>
    <!-- end content -->
  </body>

  </html>
</f:view>
