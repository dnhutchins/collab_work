#!/usr/bin/perl
use DBD::mysql;
use Getopt::Long;
use JSON;

# set $sakaidbname, $sakaidbhost and $sakaidbport:
$dbpropsfile = "/usr/local/sakai/properties/secrets.properties";
if ( ! -f $dbpropsfile ) {
        print STDERR "ERROR: $dbpropsfile not found.\n";
        exit(1);
}

open(P,$dbpropsfile);
while ($p=<P>) {
        last if ($items == 4);
        chomp($p);
        next if ($p =~ /^\s/);
        next if ($p =~ /^\#/);

        ($p1,$p2) = split(/=/,$p,2);

        if ($p1 =~ /^url\@javax\.sql\.BaseDataSource/) {
                # strip protocol and querystring off
                $p2 =~ s/^jdbc:mysql:\/\///;
                $p2 =~ s/\?.*$//;
                # remaining string is <dbhost>:<dbport>/<database>
                ($dbhp,$db) = split(/\//,$p2,2);
                ($dbhost,$dbport) = split(/:/,$dbhp,2);
                $items++; $items++; next;
        }

        if ($p1 =~ /^username\@javax\.sql\.BaseDataSource/) {
                $items++; $dbuser = $p2; next;
        }

        if ($p1 =~ /^password\@javax\.sql\.BaseDataSource/) {
                $items++; $dbpass = $p2; next;
        }
}
close(P);

# only proceed if we got db connection info
if ( $dbhost eq "" || $db eq "" || $dbuser eq "" || $dbpass eq "" ) {
        print "Error parsing database connection properties.\n";
        exit(1);
}

$DB = $db;
$DBUSER = $dbuser;
$DBPASS = $dbpass;
$DBHOST = $dbhost;
$DBPORT = $dbport;

#----------------------------------------------------------------------------
# Validate Arguments
#----------------------------------------------------------------------------
GetOptions(
	"help" =>\$showhelp,
	"json" => \$json,
	"table" => \$table,
	"session:s" => \$session,
	"course:s" => \$course,
	"user:s" => \$user,
	"listsessions" => \$listsessions,
	"whichterm:s" => \$termselected,
	"instructors" => \$showinstructors,
	"enrollments" => \$showenrollments
) || &usage();

if ($json + $table > 1) {
    print STDERR "ERROR: -json and -table output methods are mutually exclusive!\n\n";
    &usage();	
}

if ($showinstructors+$showenrollments+$listsessions > 1) {
    print STDERR "ERROR: -instructors and -enrollments and -listsessions are mutually exclusive!\n\n";
    &usage();	
}

if ($showinstructors) {
    $showtype = "instructors";
}
elsif ($showenrollments) {
    $showtype = "enrollments";
} 
elsif ($listsessions) {
    $showtype = "sessions";
}
else {
    print STDERR "ERROR: one of -instructors, -enrollments, or -listsessions must be specified. \n";
    &usage;
}



sub usage()
{
    print STDERR << "EOF";
  Usage:
        getcmdata.pl -i [-j|-t]  [-s <session>|-c <course>| -u <user>]
	getcmdata.pl -e [-j|-t]  [-s <session>|-c <course>| -u <user>]
	getcmdata.pl -l [-j|-t]  
	
	-h         : show help
	
	OUTPUT TYPE (mutually exclusive)
	-i	     : show instructors
	-e	     : show enrollment roster
	-l	     : list sessions

	OUTPUT FORMAT (mutually exclusive)
	-j	     : output in json format
	-t	     : output in html table format
	
	PARAMETERS
	-c course  <enrollment set id>
	-s session <academic session>  e.g. "1098"
	-u user    <instructor or enrollee>
	
EOF
    
exit 1;
    
}

sub getCourses() {
    
    my $sql = "select SESS.TITLE,ES.ENTERPRISE_ID,count(EN.USER_ID) AS CNT " .
	"from CM_ENROLLMENT_SET_T ES inner join CM_MEMBER_CONTAINER_T M on (M.MEMBER_CONTAINER_ID = ES.COURSE_OFFERING) " .
	"inner join CM_ACADEMIC_SESSION_T SESS on (M.ACADEMIC_SESSION = SESS.ACADEMIC_SESSION_ID) " .
	"inner join CM_ENROLLMENT_T EN on (EN.ENROLLMENT_SET = ES.ENROLLMENT_SET_ID) where SESS.TITLE=? ".
	"group by SESS.TITLE, ES.ENTERPRISE_ID";
    my $dbh = DBI->connect("DBI:mysql:$DB;host=$DBHOST;port=$DBPORT",$DBUSER,$DBPASS, { RaiseError => 1 } );
    
    my $sth = $dbh->prepare($sql);
    $sth->execute(@_);
    my $result = $sth->fetchall_arrayref({});
    
    for $ev (@$result) {
	my %r;
	
	$r{termtitle} = $ev->{TITLE};
	$r{id} = $ev->{ENTERPRISE_ID};
	$r{count} = $ev->{CNT};
	
	push(@resultarray, \%r);
    }
    
    $dbh->disconnect();
    
    return \@resultarray;
}


sub getData() {
    my ($term) = @_[0];
    my ($course) = @_[1];
    my ($user) = @_[2];
    my ($type) = @_[3];
    my @wheres = ();
    my @wheres2 = ();
    my @sqlargs = ();
    my @sqlargs2 = ();
    
    my $sqlbase, $postfix, $sqlbase2 = "";
    if ($type eq "instructors" ) {
	$sqlbase="select SESS.TITLE AS SESS_TITLE,SESS.ENTERPRISE_ID AS SESS_ID,ES.ENTERPRISE_ID,INST.INSTRUCTOR_ID,MEMB.USER_ID as MEMBER_ID,MEMB.ROLE as MEMBER_ROLE, MEMB.STATUS as MEMBER_STATUS, count(ENR.USER_ID) as ENRCOUNT " .
	    "from CM_ENROLLMENT_SET_T ES " .
	    "inner join CM_MEMBER_CONTAINER_T M on (M.MEMBER_CONTAINER_ID = ES.COURSE_OFFERING) " .
	    "inner join CM_MEMBER_CONTAINER_T SEC on (SEC.ENROLLMENT_SET = ES.ENROLLMENT_SET_ID) " .
	    "inner join CM_ACADEMIC_SESSION_T SESS on (M.ACADEMIC_SESSION = SESS.ACADEMIC_SESSION_ID) " .
	    "left outer join CM_OFFICIAL_INSTRUCTORS_T INST on (INST.ENROLLMENT_SET_ID = ES.ENROLLMENT_SET_ID) " .
            "left outer join CM_MEMBERSHIP_T MEMB on (MEMB.MEMBER_CONTAINER_ID = SEC.MEMBER_CONTAINER_ID) " .
	    "left outer join CM_ENROLLMENT_T ENR on (ES.ENROLLMENT_SET_ID = ENR.ENROLLMENT_SET and ENR.STATUS='enrolled' and ENR.STATUS='former' and ENR.DROPPED=b'0') ".
	    "where ";
	$postfix="group by SESS_TITLE, SESS_ID, ENTERPRISE_ID, INSTRUCTOR_ID, MEMBER_ID"; # DRS SAK-1904

	$sqlbase2="select SESS.TITLE as SESS_TITLE,SESS.ENTERPRISE_ID AS SESS_ID,ES.ENTERPRISE_ID, SITE.TITLE as SITE_TITLE, R.REALM_ID, RP.PROVIDER_ID " .
	    "from CM_MEMBER_CONTAINER_T SC inner join SAKAI_REALM_PROVIDER RP on (RP.PROVIDER_ID = SC.ENTERPRISE_ID) " .
	    "inner join CM_MEMBER_CONTAINER_T OC on (SC.COURSE_OFFERING = OC.MEMBER_CONTAINER_ID) " .
	    "inner join CM_ACADEMIC_SESSION_T SESS on (OC.ACADEMIC_SESSION = SESS.ACADEMIC_SESSION_ID) " .
	    "inner join SAKAI_REALM R on (RP.REALM_KEY = R.REALM_KEY) " . 
	    "inner join CM_ENROLLMENT_SET_T ES on (ES.ENROLLMENT_SET_ID = SC.ENROLLMENT_SET) " .
	    "left outer join CM_OFFICIAL_INSTRUCTORS_T INST on (INST.ENROLLMENT_SET_ID = ES.ENROLLMENT_SET_ID) " .
            "left outer join CM_MEMBERSHIP_T MEMB on (MEMB.MEMBER_CONTAINER_ID = SC.MEMBER_CONTAINER_ID) " .
            "inner join SAKAI_SITE SITE on (SUBSTRING(R.REALM_ID,7,36)= SITE.SITE_ID) ".
	    "where";
	$postfix2="";
    }
    elsif ($type eq "enrollments") {
	$sqlbase="select SESS.TITLE as SESS_TITLE,SESS.ENTERPRISE_ID AS SESS_ID,ES.ENTERPRISE_ID, ENR.* " .
	    "from CM_ENROLLMENT_SET_T ES inner join CM_MEMBER_CONTAINER_T M on (M.MEMBER_CONTAINER_ID = ES.COURSE_OFFERING) " .
	    "inner join CM_ACADEMIC_SESSION_T SESS on (M.ACADEMIC_SESSION = SESS.ACADEMIC_SESSION_ID) " .
	    "inner join CM_ENROLLMENT_T ENR on (ES.ENROLLMENT_SET_ID = ENR.ENROLLMENT_SET) " .
	    "where";
	$postfix="order by ENR.DROPPED, field(ENR.STATUS, 'enrolled', 'former', 'waiting', 'dropped')";
    }
    elsif ($type eq "sessions") {
	$sqlbase="select TITLE AS SESS_TITLE, ENTERPRISE_ID from CM_ACADEMIC_SESSION_T " .
	    "ORDER BY START_DATE DESC;"
    }
    else {
		print "ERROR: unknown query type = $type\n";
		&usage();
    }
    my $coursewhere = "ES.ENTERPRISE_ID=?";
    my $termwhere = "SESS.ENTERPRISE_ID=?";
    my $instructorwhere = "INST.INSTRUCTOR_ID=?";
    my $memberwhere = "MEMB.USER_ID=?";
    my $enrolleewhere = "ENR.USER_ID=?";

    if ($term) {
	push (@wheres, $termwhere);
	push (@sqlargs, $term);
	push (@wheres2, $termwhere);
	push (@sqlargs2, $term);
    }
    
    if ($course) {
	push (@wheres, $coursewhere);
	push (@sqlargs, $course);
	push (@wheres2, $coursewhere);
	push (@sqlargs2, $course);
    }
    
    if ($user) {
	if ($type eq "enrollments") {
	    push(@wheres, $enrolleewhere);
	    push(@sqlargs, $user);
	}
	elsif ($type eq "instructors") {
            push(@wheres, "(".$instructorwhere." or ".$memberwhere.")");
	    push(@wheres2, "(".$instructorwhere." or ".$memberwhere.")");
	    push(@sqlargs, $user);
            push(@sqlargs, $user);
	    push(@sqlargs2, $user);
            push(@sqlargs2, $user);
	}
    }
    
    $whereclause = join (" AND ", @wheres);
    $whereclause2 = join (" AND ", @wheres2);
    
    $sql = join(" ",$sqlbase,$whereclause,$postfix);

    $sql2 = join(" ",$sqlbase2,$whereclause2,$postfix2) if ($sqlbase2 && $whereclause2);

    if ($type ne "sessions" && $whereclause eq "") {
	exit 1;
    }

    if (!$listsessions && $term eq "" && $sessions eq "" && $user eq "") {
	# don't list all sessions for all users
	print "no dice. $term";
	exit 1;
    }
    
    my $dbh = DBI->connect("DBI:mysql:$DB;host=$DBHOST;port=$DBPORT",$DBUSER,$DBPASS, { RaiseError => 1 } );
    my $sth = $dbh->prepare($sql);
    $sth->execute(@sqlargs);
    my $result = $sth->fetchall_arrayref({});

    # Secondary query
    my $sth2;
    my $result2;
    if ($sql2) {
	$sth2 = $dbh->prepare($sql2);
	$sth2->execute(@sqlargs2);
	$result2 = $sth2->fetchall_arrayref({});
    }
    
    # INSTRUCTORS
    if ($type eq "instructors") {
	
	my %instructors=();
	my %enrcount=();

    	my $sth3;
    	my $result3;
    	my @sqlargs3 = ();
	my @wheres3 = ( );
	my $sql3 = "";
	my $thisenrolled = 0;
	my $thisformer = 0;
	my $thiswaiting = 0;
	my $thisdropped = 0;
	my $status = "";
	
	
	for $ev (@$result) {
	    my $id = $ev->{ENTERPRISE_ID}.":".$ev->{SESS_TITLE}.":".$ev->{SESS_ID};
	    $instructors{$id}->{$ev->{INSTRUCTOR_ID}}++;
            if ($ev->{MEMBER_ID}) {
                my $memberrole = "";
                my $memberstatus = substr($ev->{MEMBER_STATUS},0,1);
                my @memberrolesplit = split(/ /,$ev->{MEMBER_ROLE});
                foreach (@memberrolesplit) {
                    $memberrole .= substr($_,0,1);
                } 

                $instructors{$id}->{$ev->{MEMBER_ID}.":".$memberrole.":".$memberstatus}++;
            }

	    @sqlargs3 = ( );
	    @wheres3 = ( );
	    $sql3 = "";


	    # get eset data for each course to summarize counts
	    if ((($term ne "") || ($user ne "")) && ($type eq "instructors")) {
		    $sqlbase3="select SESS.TITLE as SESS_TITLE,SESS.ENTERPRISE_ID AS SESS_ID,ES.ENTERPRISE_ID, ENR.* " .
		    "from CM_ENROLLMENT_SET_T ES inner join CM_MEMBER_CONTAINER_T M on (M.MEMBER_CONTAINER_ID = ES.COURSE_OFFERING) " .
		    "inner join CM_ACADEMIC_SESSION_T SESS on (M.ACADEMIC_SESSION = SESS.ACADEMIC_SESSION_ID) " .
		    "inner join CM_ENROLLMENT_T ENR on (ES.ENROLLMENT_SET_ID = ENR.ENROLLMENT_SET) " .
		    "where";

		    $postfix3="order by ENR.DROPPED, field(ENR.STATUS, 'enrolled', 'former', 'waiting', 'dropped')";

		    my $term3 = substr($id,0,4);
		    $term3 = substr($id,0,6) if ($id =~ /^200[789]{1,1}_[123]{1,1}/);
		    $id3 = $id; $id3 =~ s/:.*$//;

		    push(@sqlargs3, $term3);	#1098,1098_CS_4753-1_ENGR_16369_eset 
		    push(@sqlargs3, $id3);
		    push (@wheres3, $termwhere);
		    push (@wheres3, $coursewhere);
		    $whereclause3 = join (" AND ", @wheres3);
		    $sql3 = join(" ",$sqlbase3,$whereclause3,$postfix3);
		    $sth3 = $dbh->prepare($sql3);
		    $sth3->execute(@sqlargs3);
		    $result3 = $sth3->fetchall_arrayref({});

		    $thisenrolled = 0;
		    $thisformer = 0;
		    $thiswaiting = 0;
		    $thisdropped = 0;
		    for $ev3 (@$result3) {
			# weird way to get this--have to get dropped from dropped key or else
			# other status' from normal key!
			$status = (ord($ev3->{DROPPED}))?"dropped":$ev3->{STATUS}; 
			$thisenrolled++ if ($status eq 'enrolled');
			$thisformer++ if ($status eq 'former');
			$thiswaiting++ if ($status eq 'waiting');
			$thisdropped++ if ($status eq 'dropped');
		    }
		
		    $enrcount{$id}="$thisenrolled\/$thisformer\/$thiswaiting\/$thisdropped";

	    }
	}

	for $it (sort keys %instructors) { # $it = 1108_ARCH_2010-101_ARCH_10287_eset:2010 Fall:1108
	    my %r = ();
	    ($r{id},$r{termtitle},$r{termid}) = split(/:/,$it);
		# id = 1108_ARCH_2010-101_ARCH_10287_eset
		# termtitle = 2010 Fall
		# termid = 1108
	    $r{instructor} = join(" ",sort keys %{$instructors{$it}});
		# keys are agc9a:PI:A
	    $r{sites} = $worksites{$it};
		# 1108_ARCH_2010-101_ARCH_10287_eset:2010 Fall:1108 has agc9a:PI:A 
	}

	for $ev (@$result2) {
	    my $id = $ev->{ENTERPRISE_ID}.":".$ev->{SESS_TITLE}.":".$ev->{SESS_ID};
	    $worksites{$id}->{$ev->{REALM_ID}} = $ev->{SITE_TITLE} if ($ev->{REALM_ID}=~/\/site\/[a-z0-9\-]+$/);
	}

	for $it (sort keys %instructors) {
	    my %r = ();
	    ($r{id},$r{termtitle},$r{termid}) = split(/:/,$it);
	    $r{instructor} = join(" ",sort keys %{$instructors{$it}});
	    $r{sites} = $worksites{$it};
	    $r{enrcount} = $enrcount{$it};
	    push(@resultarray, \%r);
	}
	
    }
    elsif ($type eq "enrollments") {
	# ENROLLMENTS
	my %enrollments=();
	my %enrcount=();
	
	for $ev (@$result) {
	    # CREATED_DATE ENTERPRISE_ID STATUS CREDITS GRADING_SCHEME SESS_TITLE CREATED_BY DROPPED LAST_MODIFIED_BY USER_ID VERSION SESS_ID LAST_MODIFIED_DATE
	    my %r = ();
	    $r{id} = $ev->{ENTERPRISE_ID};
	    $r{title} = $ev->{SESS_TITLE};
	    $r{session} = $ev->{SESS_ID};
	    $r{user} = $ev->{USER_ID};
	    $r{dropped} = (ord($ev->{DROPPED}))?"dropped":$ev->{STATUS};
	    $r{moddate} = $ev->{LAST_MODIFIED_DATE};
	    $r{createddate} = $ev->{CREATED_DATE};
	    $r{createdby} = $ev->{CREATED_BY};
	    $r{credits} = $ev->{CREDITS};
	    $r{scheme} = $ev->{GRADING_SCHEME};
	    push(@resultarray, \%r);
	}
	
    }
    elsif ($type eq "sessions") {
	for $ev (@$result) {
	    my %r = ();
	    $r{session} = $ev->{SESS_TITLE};
	    $r{id} = $ev->{ENTERPRISE_ID};
	    push(@resultarray, \%r);
	}
    }
    
    
    $dbh->disconnect();
    
    return \@resultarray;
    
} # end getData() 


# main processing
my $r = &getData($session, $course, $user, $showtype);

if ($json) {
    print encode_json($r);
}
elsif ($table) {
    # HTML TABLE

    # sakai backend action method
    $sakai_action = "eventSubmit_doCmData=1&";

    my $html_to_print = "";

    if ($showtype eq "instructors" ) {
	
	my $total_eset_count = @$r;
	my $eset_with_assoc_site_count = 0;
	my @distinct_site_ids = ();

	foreach my $n ( @$r ) {
	    
	    my @users = ();
	    my $userdata,$sitedata = "";
	    
	    @users = split(/ /,$n->{instructor});

	    for my $user (@users) {
                (my $userId, my $userRole, my $userAccess) = split(/:/,$user);
                my $userDisplay = $userId;
                $userDisplay .= " (" if ($userRole || $userAccess);
                $userDisplay .= $userRole if ($userRole);
                $userDisplay .= "-" if ($userRole && $userAccess);
                $userDisplay .= $userAccess if ($userAccess);
                $userDisplay .= ")" if ($userRole || $userAccess);
		$userdata .= "<a href=\"?".$sakai_action."user=".$userId."&term=".$n->{termid}."&type=instructors \" >".$userDisplay."</a> ";
	    }

	    @sites = split(/ /,$n->{sites});
            if (@sites > 0) {
		$eset_with_assoc_site_count++;
	    }

	    for my $url (keys %{$n->{sites}}) {
		$sitedata .= "<a href=\"/portal".$url."\" target=\"_blank\"/>".$n->{sites}->{$url}."</a> ";
	    	if (! (grep{$_ eq $url} @distinct_site_ids) ) {
			push(@distinct_site_ids, $url);
		}
	    }

	    $html_to_print .= "<tr>";
	    $html_to_print .= sprintf "<td><a href=\"?%sterm=%s\">%s</a></td>",$sakai_action,$n->{termid},$n->{termtitle};
	    $html_to_print .= sprintf "<td><a href=\"?%scourse=%s&term=%s&type=enrollments\">%s</a></td>",$sakai_action,$n->{id}, $n->{termid},$n->{id};
	    $html_to_print .= sprintf "<td><a href=\"?%scourse=%s&term=%s&type=enrollments\">%s</a></td>",$sakai_action,$n->{id}, $n->{termid},$n->{enrcount};
	    $html_to_print .= sprintf "<td>%s</td>",$userdata;
	    $html_to_print .= sprintf "<td>%s</td>",$sitedata;
	    $html_to_print .= "</tr>\n";
	}
	
	$html_to_print .= "</tbody>\n";
	$html_to_print .= "</table>\n";

	print "<table id=\"eventtable\" class=\"tablesorter\">\n";
        print "<thead><tr><th style=\"width: 7em\">term</th><th>enrollment_set ($total_eset_count total / $eset_with_assoc_site_count in sites)</th><th>enrolled/former<br>&nbsp;&nbsp;/waiting/dropped</th><th>instructors</th><th>course sites (".@distinct_site_ids.")</th></tr></thead>\n";
        print "<tbody>\n";

	print $html_to_print;

    }
    elsif ($showtype eq "enrollments") {
	print "<table id=\"eventtable\" class=\"tablesorter\">\n";
	print "<thead><tr><th>term</th><th>course</th><th>student</th><th>enrollment</th><th>credits</th><th>grading</th><th>last modified</th><th>created</th></thead>\n";
	
	print "<tbody>\n";
	foreach my $n ( @$r ) {
	    
	    print "<tr>";
	    printf "<td><a href=\"?%sterm=%s\">%s</a></td>",$sakai_action,$n->{session},$n->{title};
	    printf "<td><a href=\"?%scourse=%s&term=%s&type=enrollments\">%s</a></td>",$sakai_action,$n->{id}, $n->{session},$n->{id};
	    printf "<td><a href=\"?%sterm=%s&type=enrollments&user=%s\">%s</a></td>",$sakai_action,$n->{session},$n->{user},$n->{user};
	    printf "<td>%s</td>",$n->{dropped};
	    printf "<td>%s</td>",$n->{credits};
	    printf "<td>%s</td>",$n->{scheme};
	    printf "<td>%s</td>",$n->{moddate};
	    printf "<td>%s</td>",$n->{createddate};
	    print "</tr>\n";
	}
	
	print "</tbody>\n";
	print "</table>\n";
    }

    elsif ($showtype eq "sessions") {
	
	# HTML OPTION LIST GENERATION
	for my $e (@$r) {
	    print "<option value=\"$e->{id}\"";
	    if ( $e->{id} eq $termselected ) { 
		print " selected=\"selected\"";
	    }
	    print ">$e->{session}</option>\n";
	}	
    }
}
