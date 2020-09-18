<%@ page session="false" %>
<%@ page errorPage="error.jsp" %>
<%
  response.sendRedirect(request.getContextPath() + "/portal");
%>
