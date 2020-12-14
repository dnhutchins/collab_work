<%@page contentType="text/html"%>
<%@page pageEncoding="UTF-8"%>

<%@ taglib uri="http://java.sun.com/jsf/core" prefix="f" %>
<%@ taglib uri="http://java.sun.com/jsf/html" prefix="h" %>
<%@ taglib uri="http://sakaiproject.org/jsf/sakai" prefix="sakai" %>

<!DOCTYPE HTML PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN"
   "http://www.w3.org/TR/html4/loose.dtd">

<html>
 <f:view>
    <f:loadBundle basename="edu.yale.its.amt.tool.feedback.bundle.Messages" var="text"/>
    <sakai:view_container title="#{text.ownerTitle}">
    	<style type="text/css">
				@import url("/yale-feedback-tool/feedback/css/feedback.css");
		</style>
     <sakai:view_content>    
      <h:form>
         <p class="instruction"><h:outputText value="#{text.ownerDescrip}" escape="false"/></p>                  
         <sakai:button_bar>
           <sakai:button_bar_item rendered="#{toolui.deleteEnabled}"
           value="#{text.ownerDoHides}" action="#{toolui.hideComments}" />           
           <sakai:button_bar_item rendered="#{toolui.viewer}" 
           value="#{text.ownerAcknowlege}" action="#{toolui.acknowlegeComments}" />           
           <sakai:button_bar_item rendered="#{toolui.author}"
           value="#{text.ownerAddComment}" action="gomember" />  
           <sakai:button_bar_item rendered="#{toolui.instructor}"
           value="#{text.ownerDoPermissions}" action="#{toolui.doPermissions}" />         
           <sakai:button_bar_item
           value="#{text.ownerCancel}" action="gologin" />           
         </sakai:button_bar>         
         <h:messages />
         <h:dataTable binding="#{toolui.commentsList}" id="comlist"  rowClasses="oddRow,evenRow"
         			  columnClasses="chkBxCol, commentTxtCol, newReadCol, dateCol"
         			  styleClass="feedbackTable" style="width:100%;" 
                     value="#{toolui.comments}" var="item">            
           
            <h:column>
               <f:facet name="header">
                 <h:outputText value="#{text.commentDelete}" /> 
               </f:facet>
               <h:selectBooleanCheckbox value="#{item.comment.hidden}" disabled="#{!toolui.deleteEnabled}" style="vertical-align: bottom;" />
            </h:column>
            
            <h:column>
               <f:facet name="header">
                  <h:outputText value="#{text.commentText}" />
               </f:facet>               
               <h:outputText escape="false" value="#{item.shortText}" />
               <h:commandLink rendered="#{item.textAbbreviated}" 
                value="#{text.ownerViewComment}"  action="#{toolui.showComment}"/>               
            </h:column>
            
            <h:column>
               <f:facet name="header"> 
                 <h:outputText value="#{text.ownerNewHeader}" />
               </f:facet> 
               <h:outputText rendered="#{item.new}" style="color: #FF0000"
                    value="#{text.ownerNewComment}" />
               <h:outputText rendered="#{!item.new}" 
                    value=" " />
            </h:column>   
            
            <h:column>
               <f:facet name="header">
                  <h:outputText value="#{text.commentDate}" />
               </f:facet> 
               <h:outputText rendered="#{item.dated}" 
                    value="#{item.displayDate}" />
               <h:outputText rendered="#{!item.dated}" 
                    value="#{text.noDate}" />
            </h:column>
            
         </h:dataTable> 
 
      </h:form>    
     </sakai:view_content>
    </sakai:view_container>      
 </f:view>
</html>
