<%@page contentType="text/html"%>
<%@page pageEncoding="UTF-8"%>

<%@ taglib uri="http://java.sun.com/jsf/core" prefix="f" %>
<%@ taglib uri="http://java.sun.com/jsf/html" prefix="h" %>
<%@ taglib uri="http://sakaiproject.org/jsf/sakai" prefix="sakai" %>
<%@ taglib uri="http://myfaces.apache.org/tomahawk" prefix="t" %>

<!DOCTYPE HTML PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN"
   "http://www.w3.org/TR/html4/loose.dtd">

<html>
 <f:view>
    <f:loadBundle basename="edu.yale.its.amt.tool.feedback.bundle.Messages" var="text"/>
    <sakai:view_container title="#{text.ownerTitle}">
    	<style type="text/css">
				@import url("/yale-feedback-tool/feedback/css/feedback.css");
		</style>
		
		<h:form id="postComment">
			<sakai:tool_bar>
				<sakai:tool_bar_item id="menuPost" value="#{text.ownerAddComment}" action="gomember" rendered="#{toolui.author && toolui.viewer}"/>
				<sakai:tool_bar_item id="menuPermission" value="#{text.ownerDoPermissions}" action="#{toolui.doPermissions}" rendered="#{toolui.admin}"/>
			</sakai:tool_bar>
		</h:form>
		
     <sakai:view_content>         
     	<h3><h:outputText value="#{text.mainTitle}" /></h3>
     	<p class="instruction"><h:outputText value="#{text.loginDescript}" styleClass="label" escape="false"/></p>
        <!-- h:outputText value="#{text.ownerDescrip}" styleClass="instruction" escape="false" rendered="#{toolui.instructor}"/--> 
                 
       	<h:panelGroup rendered="#{toolui.viewer}" id="viewPerm">
	       	<h:form id="hasViewPerm">
	       		  <h:panelGrid columns="1" style="width:100%">
	       		  	  <!-- h:messages /-->              
		         <sakai:button_bar>
		           <sakai:button_bar_item id="deleteBtn" disabled="#{!toolui.deleteEnabled}" value="#{text.ownerDoHides}" action="#{toolui.hideComments}" />           		           
		           <sakai:button_bar_item id="markReadBtn" style="margin-left:10px;" rendered="#{toolui.viewer}" value="#{text.ownerAcknowlege}" action="#{toolui.acknowlegeComments}" />         
		         </sakai:button_bar>
		         			                  			      			         
		         <t:dataTable binding="#{toolui.commentsList}" id="comlist" 
		         			  value="#{toolui.comments}" var="item" 
		         			  rowClasses="oddRow,evenRow"
		         			  rowStyle="#{item.commentStyle}"
		         			  columnClasses="chkBxCol, commentTxtCol, newReadCol, dateCol"
		         			  styleClass="feedbackTable" style="width:100%;" >            
		           
		            <h:column>
		               <f:facet name="header">
		                 <h:outputText value="#{text.commentDelete}" /> 
		               </f:facet>
		               <h:selectBooleanCheckbox id="delChkBx" value="#{item.comment.hidden}" disabled="#{!toolui.deleteEnabled}" style="vertical-align: bottom;" />
		            </h:column>
		            
		            <h:column>
		               <f:facet name="header">
		                  <h:outputText value="#{text.commentText}" />
		               </f:facet>               
		               <h:commandLink id="linkToComment" action="#{toolui.showComment}">
		                	<h:outputText escape="false" value="#{item.shortText}" />
		                </h:commandLink>               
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
		            
		         </t:dataTable>
		         			         
		       </h:panelGrid>
		     </h:form>
	     </h:panelGroup>
		       
	     <h:panelGroup rendered="#{!toolui.viewer && toolui.author}" id="createOnly">
	     	<h:form id="onlyWithCreatePerm">
		       	<h:panelGrid columns="1" style="width:100%">
		       	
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
			           <sakai:button_bar_item id="postComment"
			           value="#{text.memberAddButton}" action="#{toolui.addOne}" /> 
			            <sakai:button_bar_item id="clearComment"
			           value="#{text.clearButton}" style="margin-left:10px;" action="main" immediate="true"/>           			           
			         </sakai:button_bar>
			          
			        </h:panelGrid>
		     </h:form>    
	      </h:panelGroup>
           
     </sakai:view_content>
    </sakai:view_container>      
 </f:view>
</html>
