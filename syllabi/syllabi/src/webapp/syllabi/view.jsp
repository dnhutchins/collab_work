<% response.setContentType("text/html; charset=UTF-8"); %>
<jsp:useBean id="pubSyls" class="java.util.ArrayList" type="java.util.List" scope="request"/>
<jsp:useBean id="authSyls" class="java.util.ArrayList" type="java.util.List" scope="request"/>
<jsp:useBean id="rosters" class="java.util.ArrayList" type="java.util.List" scope="request"/>
<jsp:useBean id="authUrl" class="java.lang.String" scope="request"/>
<jsp:useBean id="siteId" class="java.lang.String" scope="request"/>
<jsp:useBean id="siteTitle" class="java.lang.String" scope="request"/>
<jsp:useBean id="rostersStyle" class="java.lang.String" scope="request"/>
<jsp:useBean id="isLoggedIn" class="java.lang.String" scope="request"/>

<html>

<head>
 <title>Class Syllabus</title>
 <style>
  .overall{
   width:932px;
  }
  div.banner{
   background-color:#184884; 
  }
  span.closewindow{
   position:absolute;
   left:814px;
   top:7px;
  }
  .closewindow{
   font-size:14px;
  }
  .content{
    margin-left:5%;
  }
  h3{
   font-family:Verdana,Arial,sans-serif;
  }
  .header{
   font-family:Verdana,Arial,sans-serif;
   font-size:14px;
   font-weight:bold;
   font-style:normal;
  }
  .rosters{
   list-style-type: none;
<%
   if((rostersStyle != null) && ! "".equals(rostersStyle)) {
%>
<%= rostersStyle %>
<%
   } else {
%>
   color:rgb(115,130,181);
<%
   }
%>
  }
  .blocklabel{
   font-family:Verdana,Arial,sans-serif;
   font-weight:bold;
   font-style:normal;
   color:rgb(255,255,255);
   background-color:rgb(115,130,181);
   text-indent:1px;
   padding-bottom:2px;
   padding-left:2px;
   padding-right:2px;
   border-top-width:0px;
   border-bottom-width:0px;
   border-left-width:0px;
   border-right-width:0px;
   border-top-style:none;
   border-bottom-style:none;
   border-left-style:none;
   border-right-style:none;
  }
  .itemblocklabel{
   background-color:rgb(115,130,181);
  }
  .alertblocklabel{
   background-color:#FF0000;
  }
  .block{
   color:rgb(0,0,0);
   background-color:rgb(255,255,255);
   border-width:0px;
   border-color:rgb(40,66,119);
   border-style:solid;
  }
 </style>

<!-- the following jsp conditional averts an indeterminate indirect -->
<!-- note that this conditional itself won't appear in browser source view of html page -->
<%
if((authUrl != null) && ! "".equals(authUrl)) {
%>
 <!-- vvvvv PUBLIC PAGE only vvvvv -->
 <script src="/library/js/headscripts.js"></script>
 <script type="text/javascript">
  includeLatestJQuery('syllabi view.jsp'); 
 </script>
<%
}
if(isLoggedIn == "true") {
%>
 <script type="text/javascript">
  $(document).ready(function() {
  var iframe = jQuery('<iframe height="0" width="0" frameborder="0" src="/library/uva-static/topWindowGoToAuthVersion.html"></iframe>');
  iframe.appendTo(document.body)
  });
 </script>

 <!-- ^^^^^ PUBLIC PAGE only ^^^^^ -->
<%
} //if
%>
</head>

<body bgcolor="#FFFFFF" leftmargin="0" topmargin="0" bottommargin="0" rightmargin="0" marginwidth="0" marginheight="0" >
<div class="overall">
<%
if((authUrl != null) && ! "".equals(authUrl)) {
%>
 <!-- vvv FOR PUBLIC PAGE ONLY, OF COURSE WORKSITE HAVING NETBADGED SYLLABUS ITEMS vvv -->
 <!-- LINK TO AUTH PAGE USED BY REDIRECTING JAVASCRIPT ABOVE -->
 <span class="hidden"><a id="goAuth" href="<%= authUrl %><%= siteId %>"></a></span>
 <!-- ^^^ FOR PUBLIC PAGE ONLY, OF COURSE WORKSITE HAVING NETBADGED SYLLABUS ITEMS ^^^ -->
<%
}
%>

<div class="banner"><img src="/library/skin/morpheus-default/images/uvacollab-logo.svg"><span class="closewindow"><form><input type="button" onclick="javascript:window.close();" class="closewindow" value="Close Window"/></form></span></div>
<div class="content">
<h3>Syllabus for Roster(s):</h3>
<div class="header">
<ul class="rosters">
<%
if((rosters != null) && ! rosters.isEmpty()) { // vvv --------------------------------  vvv *****
%>
<%
 java.util.Iterator rosterIt = rosters.iterator();
 while(rosterIt.hasNext()) { // vvv -------------------------  vvv *****
  String roster = (String) rosterIt.next();
%>
            <li><%= roster %></li>
<%
 }
}
%>
</ul>
<div>In the UVaCollab course site:&nbsp;&nbsp;&nbsp;<span class="rosters" style="font-style:italic"><%= siteTitle %></span></div>
</div><!--header-->
<div><!--instructor markup-->
<%
// *** vvv FOR EITHER PUBLIC OR AUTH PAGE, OF A COURSE WORKSITE HAVING PUBLIC SYLLABUS ITEMS vvv ***
if(! pubSyls.isEmpty()) { // vvv -------------------------------- guard pub syllabus items vvv *****
 java.util.Iterator pubSylIt = pubSyls.iterator();
 boolean firsttime = true;
 while(pubSylIt.hasNext()) { // vvv ------------------------- loop over pub syllabus items vvv *****
  org.sakaiproject.api.app.syllabus.GatewaySyllabus gs = (org.sakaiproject.api.app.syllabus.GatewaySyllabus) pubSylIt.next();
  String sylTitle = gs.getSyllabusData().getTitle();
  String sylText = gs.getSyllabusData().getAsset();
  // *** vvv FOR EACH PUBLIC SYLLABUS ITEM vvv ***
  if (firsttime) {
   firsttime = false;
%>
<%
  }
%>
           <h4 class="blocklabel itemblocklabel" align="left"><%= sylTitle %></h4>
           <div align="left" class="block"><%= sylText %></div>
<%
  if (! gs.getAttachList().isEmpty()) { // vvv -------------- guard pub attachments (1of2) vvv *****
%>
               <h4 class="textBlockHeader">Attachments</h4>
<%
   java.util.Iterator attIt = gs.getAttachList().iterator();
   if (attIt.hasNext()) { // vvv ---------------------------- guard pub attachments (2of2) vvv *****
%>
               <div class="textBlock"
                <ul class="attachList indnt3">
<%
    while (attIt.hasNext()) { // vvv --------------------------- loop over pub attachments vvv *****
     org.sakaiproject.api.app.syllabus.SyllabusAttachment attach
     = (org.sakaiproject.api.app.syllabus.SyllabusAttachment) attIt.next();
     String url = attach.getUrl();
     String name = attach.getName();
%>
                 <li><a target="_blank" href="<%= url %>"><%= name %></a></li>
<%
    } // ^^^ ------------------------------------------------- looped over pub attachments ^^^ *****
%>
                </ul>
               </div>
<%
   } // ^^^ ----------------------------------------------- guarded pub attachments (2of2) ^^^ *****
  } // ^^^ ------------------------------------------------ guarded pub attachments (1of2) ^^^ *****
 } // ^^^ ------------------------------------------------- looped over pub syllabus items ^^^ *****
} // ^^^ ------------------------------------------------------ guarded pub syllabus items ^^^ *****
%>
<%
if((authUrl != null) && ! "".equals(authUrl)) { // vvv pub page,  for course with nb items vvv *****
%>
           <h4 class="blocklabel alertblocklabel" align="left">More Items Available</h4>
           <div class="block">
<%
 if(pubSyls.isEmpty()) { // vvv ------------------------------- without pub syllabus items vvv *****
%>
         <p>There are no public syllabus items for this course.  <a
         href="<%= authUrl %><%= siteId %>/restricted"
         >Click here</a> to view the UVa-only syllabus items.  This link is restricted to
         UVa-members with Netbadge authentication.</p>
<%
 } // ^^^ ----------------------------------------------------- without pub syllabus items ^^^ *****
  else { // vvv -------------------------------------------------- with pub syllabus items vvv *****
%>
         <p>There are additional UVa-only syllabus items for this course.  <a
         href="<%= authUrl %><%= siteId %>/restricted"
         >Click here</a> to view all the public and UVa-only syllabus items.  This link
         is restricted to UVa-members with Netbadge authentication.</p>
<%
 } // ^^^ -------------------------------------------------------- with pub syllabus items ^^^ *****
%>
       </div>
<%
} // ^^^ ---------------------------------------------- pub page, for course with nb items ^^^ *****
// *** vvv FOR AUTH PAGE ONLY, SO FOR A COURSE WORKSITE HAVING NETBADGED SYLLABUS ITEMS vvv ***
if (! authSyls.isEmpty()) { // vvv ------------------------------- guard nb syllabus items vvv *****
 java.util.Iterator nbSylIt = authSyls.iterator();
 while (nbSylIt.hasNext()) { // vvv -------------------------- loop over nb syllabus items vvv *****
  org.sakaiproject.api.app.syllabus.GatewaySyllabus gs = (org.sakaiproject.api.app.syllabus.GatewaySyllabus) nbSylIt.next();
  String sylTitle = gs.getSyllabusData().getTitle();
  String sylText = gs.getSyllabusData().getAsset();
%>
       <span><a name="restricted"></a></span>
           <h4 class="blocklabel itemblocklabel" align="left"><%= sylTitle %></h4>
           <div align="left" class="block"><%= sylText %></div>
<%
  if (! gs.getAttachList().isEmpty()) { // vvv --------------- guard nb attachments (1of2) vvv *****
%>
               <h4 class="textBlockHeader">Attachments</h4>
<%
   java.util.Iterator attIt = gs.getAttachList().iterator();
   if (attIt.hasNext()) { // vvv ----------------------------- guard nb attachments (2of2) vvv *****
%>
               <div class="textBlock">
                <ul class="attachList indnt3">
<%
    while (attIt.hasNext()) { // vvv ---------------------------- loop over nb attachments vvv *****
     org.sakaiproject.api.app.syllabus.SyllabusAttachment attach
     = (org.sakaiproject.api.app.syllabus.SyllabusAttachment) attIt.next();
     String url = attach.getUrl();
     String prefix1 = "/access";
     String prefix2 = "content/attachment/";
     String prefix = prefix1 + "/" + prefix2;
     if (url.startsWith(prefix)) {
		url = prefix1 + "/sso/" + prefix2 + url.substring(prefix.length());
     }
     String name = attach.getName();
%>
                 <li><a target="_blank" href="<%= url %>"><%= name %></a></li>
<%
    } // ^^^ -------------------------------------------------- looped over nb attachments ^^^ *****
%>
                </ul>
               </div>
<%
   } // ^^^ ------------------------------------------------ guarded nb attachments (2of2) ^^^ *****
  } // ^^^ ------------------------------------------------- guarded nb attachments (1of2) ^^^ *****
 } // ^^^ -------------------------------------------------- looped over nb syllabus items ^^^ *****
}  // ^^^ ------------------------------------------------------ guarded nb syllabus items ^^^ *****
%>
</div><!--instructor markup-->
</div><!--content-->
</div><!--overall-->
</body>
</html>
