CREATE TABLE `yu_anonymous_feedback` (
  `comment_id` int(11) NOT NULL auto_increment,
  `hidden` bit(1) default NULL,
  `post_date` datetime default NULL,
  `site_id` varchar(255) default NULL,
  `status_code` varchar(255) default NULL,
  `text_block` longtext,
  PRIMARY KEY  (`comment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8