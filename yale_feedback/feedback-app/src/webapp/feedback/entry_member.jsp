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
    <sakai:view_container title="#{text.memberTitle}">
    	<style type="text/css">
				@import url("/yale-feedback-tool/feedback/css/feedback.css");
		</style>
		
     <sakai:view_content>    
      <h:form>
         <p class="instruction"><h:outputText value="#{text.memberDescrip}"/></p>         
         <h:outputText value="#{toolui.message}" />  
         <h:panelGrid columns="2">
            <!-- row one -->
            <h:outputText value="#{text.memberPrompt}" styleClass="label"/>
            <f:verbatim>&nbsp;</f:verbatim>            
            <!-- row two -->
            <h:inputTextarea id="comment" value="#{toolui.commentText}" required="true" rows="8" cols="80">
                <f:validator validatorId="commentValidator" /> 
               <f:converter converterId="commentConverter" />
               <f:validateLength maximum="#{toolui.maxCommentLength}"/>               
            </h:inputTextarea>
            <h:message for="comment" errorClass="issue"/>                        
         </h:panelGrid>         
         <sakai:button_bar>
           <sakai:button_bar_item
           value="#{text.memberAddButton}" action="#{toolui.addOne}" />           
           <sakai:button_bar_item
             value="#{text.back}" style="margin-left:10px;" action="main" immediate="true" />
         </sakai:button_bar>         
      </h:form>     
     </sakai:view_content>
    </sakai:view_container>
 </f:view>
</html>
