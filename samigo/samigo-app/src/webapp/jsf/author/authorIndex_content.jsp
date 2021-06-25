<%@ taglib uri="http://java.sun.com/jsf/html" prefix="h" %>
<%@ taglib uri="http://java.sun.com/jsf/core" prefix="f" %>
<%@ taglib uri="http://myfaces.apache.org/tomahawk" prefix="t"%>
<%@ taglib uri="http://www.sakaiproject.org/samigo" prefix="samigo" %>
<!DOCTYPE html
    PUBLIC "-//W3C//DTD XHTML 1.0 Transitional//EN"
    "http://www.w3.org/TR/xhtml1/DTD/xhtml1-transitional.dtd">

<!--
* $Id$
<%--
**********************************************************************************
*
* Copyright (c) 2004, 2005, 2006 The Sakai Foundation.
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

<html xmlns="http://www.w3.org/1999/xhtml" lang="en" xml:lang="en">
<head><%= request.getAttribute("html.head") %>
    <title><h:outputText value="#{authorFrontDoorMessages.auth_front_door}" /></title>
</head>
<body onload="<%= request.getAttribute("html.body.onload") %>">
    <div class="portletBody container-fluid">

    <script type="text/JavaScript">includeWebjarLibrary('datatables');</script>
    <script type="text/JavaScript">includeWebjarLibrary('bootstrap-multiselect');</script>
    <script type="text/javascript" src="/samigo-app/js/info.js"></script>
    <script type="text/javascript" src="/samigo-app/js/naturalSort.js"></script>
    <link  href="/library/skin/ui-tabs.css" rel="stylesheet">
    <script type="text/javascript">
        $(document).ready(function() {
	    var selectedTab = 0;
	    <h:outputText rendered="#{author.justPublishedAnAssessment}" value="selectedTab = 1;" />
            $("#tabs").tabs({ active: selectedTab });
            jQuery.extend(jQuery.fn.dataTableExt.oSort, {
                "span-asc": function (a, b) {
                    return naturalSort($(a).find(".spanValue").text().toLowerCase(), $(b).find(".spanValue").text().toLowerCase(), false);
                },
                "span-desc": function (a, b) {
                    return naturalSort($(a).find(".spanValue").text().toLowerCase(), $(b).find(".spanValue").text().toLowerCase(), false) * -1;
                },
                "numeric-asc": function (a, b) {
                    var numA = parseInt($(a).text()) || 0;
                    var numB = parseInt($(b).text()) || 0;
                    return ((numB < numA) ? 1 : ((numB > numA) ? -1 : 0));
                },
                "numeric-desc": function (a, b) {
                    var numA = parseInt($(a).text()) || 0;
                    var numB = parseInt($(b).text()) || 0;
                    return ((numA < numB) ? 1 : ((numA > numB) ? -1 : 0));
                }
            });
      });
    </script>

    <!-- content... -->
        <!-- HEADINGS -->
        <h:form id="authorIndexForm">
          <%@ include file="/jsf/author/assessmentHeadings.jsp" %>
        </h:form>
        <h:panelGroup layout="block" styleClass="sak-banner-error" rendered="#{! empty facesContext.maximumSeverity}">
            <h:messages rendered="#{! empty facesContext.maximumSeverity}" layout="table"/>
        </h:panelGroup>

        <div class="samigo-container">
            <div class="page-header">
                <h1>
                    <h:outputText value="#{authorFrontDoorMessages.assessment_list}"/>
                </h1>
            </div>

            <div id="tabs">
	      <ul>
		<h:outputText escape="false" value="<li><a href=\"#tabs-1\" onclick=\"resizeFrame();\">" rendered="#{authorization.adminCoreAssessment}"/>
		<h:outputText escape="false" value="#{authorFrontDoorMessages.assessment_pending}:" rendered="#{authorization.adminCoreAssessment}"/>
		<h:outputText escape="false" value="<span class=\"samigo-tab-sub\">" rendered="#{authorization.adminCoreAssessment}"/>
		<h:outputText value="&#160;" escape="false" />
		<h:outputText escape="false" value="#{authorFrontDoorMessages.assessment_pending_sub}" rendered="#{authorization.adminCoreAssessment}"/>
		<h:outputText escape="false" value="</span></a></li>" rendered="#{authorization.adminCoreAssessment}"/>

		<h:outputText escape="false" value="<li><a href=\"#tabs-2\" onclick=\"resizeFrame();\">" rendered="#{authorization.adminPublishedAssessment}"/>
		<h:outputText escape="false" value="#{authorFrontDoorMessages.assessment_published_copies}:" rendered="#{authorization.adminPublishedAssessment}"/>
		<h:outputText escape="false" value="<span class=\"samigo-tab-sub\">" rendered="#{authorization.adminPublishedAssessment}"/>
		<h:outputText value="&#160;" escape="false" />
		<h:outputText escape="false" value="#{authorFrontDoorMessages.assessment_published_copies_sub}" rendered="#{authorization.adminPublishedAssessment}"/>
		<h:outputText escape="false" value="</span></a></li>" rendered="#{authorization.adminPublishedAssessment}"/>
	      </ul>
              <div id="tabs-1">
                <%@ include file="../author/authorIndex_workingCopies.jsp"%>
              </div>
              <div id="tabs-2">
                <%@ include file="../author/authorIndex_published.jsp"%>
              </div>
            </div>
        </div>
<!-- end content -->
</div>
</body>
</html>
