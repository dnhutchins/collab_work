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
    <sakai:view_container title="#{text.bystanderTitle}">
     <sakai:view_content>
      <h:form>          
         <h2><h:outputText value="#{text.bystanderGreeting}" /></h2> 
         <h:outputText value="#{text.bystanderDescrip}" />
         <sakai:button_bar>
           <sakai:button_bar_item
           value="#{text.loginJumpTo}" action="main" />           
         </sakai:button_bar>         
      </h:form>    
     </sakai:view_content>
    </sakai:view_container>      
 </f:view>
</html>
