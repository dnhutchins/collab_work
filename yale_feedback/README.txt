This project was created by Yale University. 

Compatibility:
	
The Sign-up tool is currently compatible with Sakai versions from 2.3 to 2.6.  Appropriate build files are provided for both Maven 1 and Maven 2.
Requirements to run Sign-up tool:

	Sakai 2.3 or higher.
	Java JDK 1.5 version or higher.
	Tomcat 5.5.20 version or higher.
	
Database: 
  the database consists of a single table and a sequence file. 
  The table name is: yu_anonymous_feedback 

If a MySQL Database is used, set the auto.ddl property value from false to true in the sakai.properties.
or use the script anon_feedback.sql in feedback-app/src/sql/mysql 

Configuration: 
  see yale.feedback.xml
    Parameters: 
      feedback.timestamps true/false are feedback enteries timestamped? 
        enabling this may make it possible to determine who created an entry by comparing login times to the timestamps.
        
      feedback.maxlength defines maximum size of a single comment in bytes. 
        Comments are text only and stored in the database.
        
    Permissions: 
      The following permissions are needed for site members to use the tool:
        ( Superusers are automatically allowed all functions ) 
      
      feedback.create  User can post anonymous feedback in the site
      
      feedback.view    User can see posted feedback entries, they can also acknowlege
        comments. 
      
      feedback.delete  User can flag entries for deletion.  
        Entries are not actually deleted but are permanently hidden from view. 
        
     Tool behavior: 
      
       When a user accesses the tool, they see the Welcome screen. 
       
       When they click Continue, if they have view permission, they see the View screen, 
       which lists posted comments in reverse order.
        
       If they do not have view, but have create permission, they see the Create screen, 
       which allows them to type or paste text into a new comment.
       
       If they have neither, they see a refusal message.
       
       Note: If the user has both view and create, they will be shown the view screen
       but will have a "Create" button which will allow them to add comments. 
       This allows the creation of a sort of anonymous bulletin board, where users can 
       post comments as well as read all other posted comments.
       
       Longer comments ( more than 250 characters ) will be abbreviated 
       and include a "View Entire Comment" button which will display the comment 
       on a separate screen.    
       
       Note: the maximum comment length, currently 250 bytes, is hard-coded 
       in FeedbackCommentDecorator.java   
     

Customize the UI:
You can customize the UI labels messages by modifying the messages.properties file	
	
