<%@ taglib uri="http://java.sun.com/jsf/html" prefix="h" %>
<%@ taglib uri="http://java.sun.com/jsf/core" prefix="f" %>
<%@ taglib uri="http://myfaces.apache.org/tomahawk" prefix="t"%>
<%@ taglib uri="http://www.sakaiproject.org/samigo" prefix="samigo" %>
<%@ taglib uri="http://java.sun.com/upload" prefix="corejsf" %>

      <div class="form_label">
       <h:messages styleClass="sak-banner-error" rendered="#{! empty facesContext.maximumSeverity}" layout="table"/>
       <p id="importAssessmentDescription"><h:outputText value="#{authorImportExport.import_instructions}" escape="false"/></p>
      </div>
      <br />

     <h:panelGroup>
       <h:outputLabel id="importAssessmentFileLabel" for="importAssessmentFileSelect.upload" styleClass="form_label" value="#{authorImportExport.choose_file} "/>
       <%-- target represents location where import will be temporarily stored
            check valueChangeListener for final destination --%>
       <corejsf:upload id="importAssessmentFileSelect" target="jsf/upload_tmp/qti_imports/#{person.id}" valueChangeListener="#{xmlImport.importAssessment}"/>
     </h:panelGroup>
     <f:verbatim>&nbsp;</f:verbatim>
       <fieldset id="importFileTypeFieldset">
         <legend id="importFileTypeLegend">
           <h:outputText value="#{authorImportExport.file_is}"/>
         </legend>
         <div class="form-group">
           <t:selectOneRadio id="sourceType" layout="spread" value="1">
             <f:selectItem itemLabel="#{authorImportExport.from_samigo}" itemValue="1"/>
             <f:selectItem itemLabel="#{authorImportExport.from_respondus}" itemValue="2"/>
           </t:selectOneRadio>
           <!-- SAM-2487 mark them up manually -->
           <ul class="creation-mode-list no-list">
             <li>
               <t:radio renderLogicalId="true" for="sourceType" index="0" />
             </li>
             <li>
               <t:radio renderLogicalId="true" for="sourceType" index="1" />
             </li>
           </ul>
         </div>
       </fieldset>
    <br/>
    <div id="importAssessmentFileWarning" class="sak-banner-warn">
       <h:outputText escape="false" value="#{authorImportExport.importExport_warning2}"/>
    </div>
    <br/>