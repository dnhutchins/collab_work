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
     <sakai:view_container title="#{text.mainTitle}">
     <sakai:view_content>        
      <h:form id="loginform">
        <h3><h:outputText value="#{text.mainTitle}" /></h3>        
        <p class="instruction"><h:outputText value="#{text.loginDescript}" styleClass="label" escape="false"/></p>  
         <sakai:button_bar>
           <sakai:button_bar_item
           value="#{text.loginLoginButtonValue}" action="#{toolui.entrySwitch}" />           
         </sakai:button_bar> 
         <p class="attention"><h:outputText value="#{toolui.message}" styleClass="label"/></p>         
      </h:form>
     </sakai:view_content>
    </sakai:view_container>
  </f:view>
</html>
