#!/usr/bin/perl
#



# make sure user tomcat is running this
@pwrec = getpwnam('sakai');
die "genmycourses.pl: unix user 'sakai' must run this script\n" 
	if ($pwrec[2] != $<);


# make sure mysql-client command exists
if ( `which mysql` eq "" ) {
	print "Error: mysql client not found.\n";
	exit(1);
}

# tomcat-writable location for temporary my.cnf
$mycnfroot = "/tmp";

# properties file containing sakai's db connection info
$dbpropsfile = "/usr/local/sakai/properties/secrets.properties";
if ( ! -f $dbpropsfile ) {
	print "Error: $dbpropsfile not found.\n";
	exit(1);
}

$debugfile = "/dev/null";

@argv = @ARGV; # make our own copy
foreach $argv (@argv) {
	if ($argv eq '-h') {
		print "Usage: ./genmycourses.pl [keep] [newway | oldway] [n]\n";
		print "\tkeep  = keep the file /tmp/MCTable.txt after exit\n";
		print "\tkeepsql=keep /tmp/MCTable.sql file after exit\n";
		print "\tn     = use SIS from -n days ago to build mycourses table\n";
		print "\t       (a plus or minus (or no) sign has the same effect)\n";
		print "\toldway= generate the mycourses table with sql 'rename table'\n";
		print "\tnewway= generate the mycourses table with sql 'delete/replace' (default)\n";
		print "\tdebug = write certain statements to /tmp/mycourses.pl.debug\n";
		print "\t       (only useful in concert with the 'n' option)\n";
		print "\toutfile=<name>  gen /tmp/MCTable.txt but sub w/ specified file\n";
		print "\t       and insert that instead (useful for going back in time)\n";
		print "\t       (must also specify 'oldway')\n";
		
		exit(0);
	}
	if ($argv eq 'debug') { # keep the /tmp/MCTable.txt file 
		$debugfile = "/tmp/mycourses.pl.debug";
		print "debug selected\n"; # not normally used in production
		next;
	}
	if ($argv eq 'newway') { # use sql delete/sql replace approach to updte the table
		$newway = 1;
		next;
	}
	if ($argv eq 'oldway') { # use sql delete/sql replace approach to updte the table
		$oldway = 1;
		print "oldway selected\n"; # not normally used in production
		next;
	}
	if ($argv eq 'keep') { # keep the /tmp/MCTable.txt file 
		$keep = 1;
		print "keep selected\n"; # not normally used in production
		next;
	}
	if ($argv eq 'keepsql') { # keep the /tmp/MCTable.sql file 
		$keepsql = 1;
		print "keepsql selected\n"; # not normally used in production
		next;
	}
	if ($argv =~ /^[\-]{0,1}[0-9]{1,}$/) {
		$ndays = abs($argv);
		print "N specified\n"; # not normally used in production
		next;
	}
	# gen /tmp/MCTable.txt but sub w/ specified file
	# useful for going back in time
	if ($argv =~ /^outfile=/) { # gen /tmp/MCTable.txt but sub w/ specified file
				    # useful for going back in time
		$argv = substr($argv,8);
		if ($argv =~ /^[a-zA-Z0-9\/\._-]{1,}$/) {
			$outfilename = $argv;
			$differentoutfilename = 1;
			print "outfile=$argv selected\n"; # not normally used in production
			die "outfile $argv does not exist\n" 
				unless(-f "$argv");
			open(ARGV,"$argv") || die "can't open $argv\n";
			close(ARGV);
			next;
		} else {
			die "outfile name limited to the chars: A-Za-z0-9_./-\n";
		}
	}

}

die "Specify 'oldway' or 'newway', but not both\n" 
	if (($oldway == 1) && ($newway == 1));

die "outfile must also specify 'oldway'\n"
	if (($outfile ne "") && ($oldway == 1));

#default
$newway = 1 
	if (($oldway == 0) && ($newway == 0));


open(DEBUG,">$debugfile");

# no longer needed:
# NOT USED ANYMORE--called by CMSyncJob now
if (1==0) {
	# The argument is either 'dev'|'test'|'prod'
	$arg = $argv[0];
	die "supply argument of 'dev', 'test', or 'prod'\n" if ($arg eq "");
	die "supply argument of 'dev', 'test', or 'prod'\n" 
		if (
		   ($arg !~ /^dev$/)
		&& ($arg !~ /^test$/)
		&& ($arg !~ /^prod$/)
		);
	
	# NOT USED ANYMORE--called by CMSyncJob now
	# for prod only,
	# look at catalina.out and search for records like:
	#2012-01-09 02:32:57,657  INFO QuartzScheduler_Worker-4 org.sakaiproject.coursemanagement.impl.job.FilesystemCMSyncJob - Finished CM Synchronization
	
	if ($arg eq 'prod') {
		die;
		open(LAST,"/tmp/last_mycourses_load.txt"); 
		$lastcata=<LAST>; chomp($lastcata); 
		close(LAST);
		
		# touch the file to keep it in /tmp
		open(LAST,">>/tmp/last_mycourses_load.txt"); close(LAST); 
		
		open(CATA,"/usr/local/tomcat/logs/catalina.out");
		while ($cata = <CATA>) {
			if ($cata =~ /FilesystemCMSyncJob - Finished CM Synchronization/) {
				chomp($cata);
				push(@cata,$cata);
			}
		}
		close(CATA);
		
		$catadate = substr($cata,0,19);
		exit(0) if ($catadate eq $lastcata);
	}

} # end of if (1==0) ..


# adjust output before/after sort; 1092 and 1096 collab terms are a special problem
#  NOTE: use of '2a' and '2b' in the term need to be as below, because we
#  are using a reverse (descending) sort for the 2nd field (term), and
#  want '1096' to be ahead of '2009_2' in final display (same for '1a' and '1b'
#  for '1092' and '2009_1'
#
# convert 2009_1 terms to 2009_1a
# convert 1092 terms to 2009_1b
# convert 2009_2 terms to 2009_2a
# convert 1096 terms to 2009_2b
# push tk terms to be lower than collab terms in the sorted list 
# 	('2009' -> '0009' will reverse sort below 109x
# sort
# convert 0009->2009
# convert 2009_2b->1096
# convert 2009_2a terms to 2009_2
# convert 2009_1b->1092
# convert 2009_1a terms to 2009_1
#  REMEMBER:
#  are using a reverse (descending) sort for the 2nd field (term)
#
#

$outfile = "/tmp/MCTable.txt";

# if we are not supplying a pre-built outfile to be loaded into the mycourses
# table, then build it:

if ($differentoutfilename == 0) {

# make sure we can write to it
open(OF,">$outfile")
	||die "genmycourses.pl script failed.\nUnable to open output file.\n";
close(OF);


open(FF,"|sed 's/:2009_1:/:2009_1a:/'|sed 's/:1092:/:2009_1b:/' | sed 's/:2009_2:/:2009_2a:/' | sed 's/:1096:/:2009_2b:/' | sed 's/:200/:000/' | sort -t':' -k1,1 -k2,2r -k4,4 | sed 's/:000/:200/' | sed 's/:2009_2b:/:1096:/' | sed 's/:2009_2a:/:2009_2:/' | sed 's/:2009_1b:/:1092:/'| sed 's/:2009_1a:/:2009_1:/' |uniq >$outfile");

#open(FF,"| sed 's/:2009_2:/:2009_2a:/' | sed 's/:1096:/:2009_2b:/' | sed 's/:200/:000/' | sort -t':' -k1,1 -k2,2r | sed 's/:000/:200/' | sed 's/:2009_2b:/:1096:/' | sed 's/:2009_2a:/:2009_2:/' | uniq >/tmp/drsout.txt");

$dir = "/usr/local/sakai/content/cm/data";

# support files only
@supportdirs =
(
"/usr/local/sakai/content/cm/current-data/all"
#,"/usr/local/sakai/content/cm/current-data/support" # ignore
);

foreach $supportdir (@supportdirs) {
	opendir(DD,$supportdir);
	while ($d2 = readdir(DD)) {
		next if ($d2 !~ /^support/);
		$f = $supportdir . "/" . $d2;
		push(@supportfiles,$f);
	}
	closedir(DD);
}




# out_collab_crse_enrl_1126.xml.20111005-0040
$pat = "out_collab_crse_enrl_";

opendir(Y,$dir);
while ($y = readdir(Y)) {
	#print "$y\n";
	next unless ($y =~ /^1[0-9]{3,3}$/);
	opendir(D,"$dir/$y");
	while ($d = readdir(D)) {
		next if ($d =~ /\.[t]*gz$/); # skip zipped (.gz/.tgz) files
		if ($d =~ /^cm-[0-9]{5,5}\.xml$/) { 
			$cmterm = substr($d,3,5);
			next if ($cmterm gt "20092"); # summer 2009
			push(@specialTK,$d); 
			next; 
		}
		if ($d =~ /$pat/) {
			$cmterm = substr($d,21,4);
			next if ($cmterm lt "1098"); # fall 2009
			push(@d,$d);
			$thistermcount++;
			print DEBUG "$d\n";  # debug
		}
	}
	closedir(D);
	
	# drop -n days if the argument specifies it
	if ($ndays != 0) {
		if ($thistermcount > 0) {
			if ($thistermcount < $ndays) { # omit this term
				@d = @d[0..(scalar(@d)-$thistermcount-1)];
			}
			if ($thistermcount > $ndays) { # drop last n days of term
				@d = @d[0..(scalar(@d)-$ndays-1)];
			}
		}
	}
	$thistermcount = 0;
}
closedir(Y);

print DEBUG "\n\n";

@d = sort(@d);

foreach $d (@d) {

	$dd = $d;
	$dd =~ s/$pat//;
	$dd =~ s/\.xml.*$//;

	$term = $dd;

	$lastterm = $term if ($lastterm eq "");

	if ($lastterm ne $term) {
		push(@latestfiles,$lastd) if ($lastd ne "");
#		print "$lastterm:$term\n";
		print DEBUG "$lastd\n"; # debug
	}
	$lastterm = $term;
	$lastd = $d;
}
push(@latestfiles,$lastd) if ($lastd ne "");
print DEBUG "$lastd\n" if ($lastd ne "");  # debug

@latestfiles = (@latestfiles,@specialTK);  # do this when 'normal' 
					   #term files are resolved
@latestfiles = (@latestfiles,@supportfiles); # support files

foreach $latestfile (@latestfiles) {
	#print "$latestfile\n";
	@lfparts = split(/_/,$latestfile); # $lfparts[4] has year
	&r1();
}

close(FF);

# add sort-order (count) field for each user
open(FF,"$outfile");
@frecs = <FF>;
close(FF);

$oldp1 = "";
$count = 0;
foreach $f (@frecs) {
	($p1,$p2) = split(/:/,$f,2);
	$oldp1 = $p1 if ($oldp1 eq "");
	if ($p1 ne $oldp1) {
		$count = 0;
		$oldp1 = $p1;
	}
	$count++;
	$pcount = sprintf("%04d",$count);
	$f = "$p1:$pcount:$p2";
	push(@frecs2,$f);
}

open(FF,">$outfile");
foreach $f (@frecs2) {
	print FF $f;
}
close(FF);

} # end of if ($differentoutfilename == 0) 


# do this when we are dealing with a new sakaidb

$items = 0;
open(P,$dbpropsfile);
while ($p=<P>) {
	last if ($items == 4);
	chomp($p);
	next if ($p =~ /^\s/);
	next if ($p =~ /^\#/);

	($p1,$p2) = split(/=/,$p,2);

	if ($p1 =~ /^url\@javax\.sql\.BaseDataSource/) {
		$p2 =~ s/^jdbc:mysql:\/\///;
		$p2 =~ s/3306\///;
		$p2 =~ s/\?.*$//;
		($dbhost,$db) = split(/:/,$p2,2);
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

# create /usr/share/tomcat5/.my.cnf file with correct password in it
# only way to make mysql work as a client

umask(0177);

#die "/root/.my.cnf file already exists - aborting mycourses table load script\n"
#	if (-f "/usr/share/tomcat5/.my.cnf");
#open(M,">/root/.my.cnf.mycourses");
#open(M,">/usr/share/tomcat5/.my.cnf.mycourses");

open(M,">$mycnfroot/.my.cnf.mycourses");
print M
"
[client]

pass=\"$dbpass\"
";

close(M);
umask(0022);

# only proceed if file successfully created
if ( ! -f "$mycnfroot/.my.cnf.mycourses" ) {
	print "Error: unable to create mysql defaults file.\n";
	exit(1);
}

# see if the mycourses table exists and force 'oldway' if it doesn't
$alltablestime = time();

# for testing--drop table and see subsequent behavior
#$rc = system("echo 'drop table mycourses; show tables;' | mysql --defaults-file=$mycnfroot/.my.cnf.mycourses --skip-column-names -u $dbuser -h $dbhost $db | sed 's/\t/:/g' >/tmp/MCTable.alldbtables.$alltablestime.txt");

$rc = system("echo 'show tables;' | mysql --defaults-file=$mycnfroot/.my.cnf.mycourses --skip-column-names -u $dbuser -h $dbhost $db | sed 's/\t/:/g' >/tmp/MCTable.alldbtables.$alltablestime.txt");

open(AT,"/tmp/MCTable.alldbtables.$alltablestime.txt");
while ($atrec = <AT>) {
	chomp($atrec);
	if ($atrec eq 'mycourses') {
		$mycourses_table_exists = 1;
		last;
	}
}
close(AT);

#$mycoursetableexists+=0; die "$mycoursetableexists\n"; # for testing

unlink("/tmp/MCTable.alldbtables.$alltablestime.txt");
unless ($mycourses_table_exists) {
	$newway = 0; 
	$oldway = 1;
	print "mycourses table does not exist -- forcing oldway approach\n";
}


if ($newway == 1) {

$rc = system("echo 'select * from mycourses;' | mysql --defaults-file=$mycnfroot/.my.cnf.mycourses --skip-column-names -u $dbuser -h $dbhost $db | sed 's/\t/:/g' >/tmp/MCTable.current.txt");

if ($rc != 0) { print "genmycourses.pl script failed.\nProblem creating mycourses current table textfile\n"; unlink("$mycnfroot/.my.cnf.mycourses"); exit(1); }


# dump table from mysql and format into our text file format


# run a diff between current prod file and new prod file
open(M,"diff /tmp/MCTable.current.txt /tmp/MCTable.txt |")
	|| die "\ndiff on MCTable.current.txt and MCTable.txt failed";

@diffrecs = <M>;

close(M);


# note that the diff output is after a diff on two sorted files
# we can generate an sql 'delete' for each 'before' line and a sql 'replace'
# for each 'after' line

# but, we can read the array twice,
# note deletes and replaces, and ignore deletes which later have a replace

# this will cut the total number of sql statements by almost half, since
# most delete (before) recs are actually being inserted--replaced (after) recs

foreach $mt (@diffrecs) {
	$m = $mt;	# don't mess with the array contents
	chomp($m);
	if ($m =~ /^\-[a-z]/) { # old rec in diff--gen sql delete--do these first
		$m = substr($m,1);
		($userid,$seq,$term,$role,$roster,$title,$desc) =
			split(/:/,$m,7);
		$combinedkey = "$userid:$seq";
		$firstpassdeletekeys{$combinedkey} = 1; #note delete key existance

	} elsif ($m =~ /^\+[a-z]/) { # sql replace (will insert if missing)
		$m = substr($m,1);
		($userid,$seq,$term,$role,$roster,$title,$desc) =
			split(/:/,$m,7);
		#print SQLr ...
		# or save sql replaces for userid
		$combinedkey = "$userid:$seq";
		$firstpassdeletekeys{$combinedkey} = 0; # key will not be used
							# if encounterd on 2nd pass

	}
}


# record format looks like:
#aa2a:0001:2009_1:s:2009_1_C_E_623-T283_SCE_47283_ec:091 C_E623-T283 (SCE):UR VIBS

#read diff output and ignore all but diff '<' and '>' lines.
# files are already sorted so diff output is also sorted, 1st by
# old recs (to be deleted) and new recs (to be replaced (inserted))

open(SQL,">/tmp/MCTable.sql");
foreach $mt (@diffrecs) {
	$m = $mt;	# don't mess with the array contents
	chomp($m);
	if ($m =~ /^\-[a-z]/) { # old rec in diff--gen sql delete--do these first
		$m = substr($m,1);
		($userid,$seq,$term,$role,$roster,$title,$desc) =
			split(/:/,$m,7);

		# delete only if no replace will occur later 
		#  (determined in first pass)
		$combinedkey = "$userid:$seq";
		if ($firstpassdeletekeys{$combinedkey} == 1) {
		print SQL
			  "delete from mycourses "
			. "where computing_id = '$userid' and "
			. "mycourses_sort_order = '$seq';\n";
		}

	} elsif ($m =~ /^\+[a-z]/) { # sql replace (will insert if missing)
		$m = substr($m,1);
		($userid,$seq,$term,$role,$roster,$title,$desc) =
			split(/:/,$m,7);
		#print SQLr ...
		# or save sql replaces for userid
		$combinedkey = "$userid:$seq";
		print SQL
			  "replace into mycourses "
			. "set computing_id = '$userid', "
			. "mycourses_sort_order = '$seq', "
			. "term = '$term', role = '$role', "
			. "roster = '$roster', title = '$title', "
			. "description = '$desc';\n";
	}
}
#close(M);


# update the existing table with the new changes

$rc = system("mysql --defaults-file=$mycnfroot/.my.cnf.mycourses --skip-column-names -u $dbuser -h $dbhost $db </tmp/MCTable.sql");

if ($rc != 0) { print "genmycourses.pl script failed.\nProblem executing mycourses current table update sql in /tmp/MCTable.sql\n"; unlink("$mycnfroot/.my.cnf.mycourses"); exit(1); }


} else { # ($newway != 1)


$outfile = $outfilename if ($differentoutfilename == 1);

open(SQL,">/tmp/MCTable.sql");
print SQL
"
drop table if exists mycoursesnew;

create table mycoursesnew (
computing_id varchar(8) not null,
mycourses_sort_order varchar(4) not null,
term varchar(6) not null,
role varchar(1) not null,
roster varchar(255) not null,
title varchar(255) not null,
description varchar(255) not null,
primary key (computing_id, mycourses_sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

load data local infile '$outfile' replace into table mycoursesnew FIELDS TERMINATED BY ':';

create table if not exists mycourses (
computing_id varchar(8) not null,
mycourses_sort_order varchar(4) not null,
term varchar(6) not null,
role varchar(1) not null,
roster varchar(255) not null,
title varchar(255) not null,
description varchar(255) not null,
primary key (computing_id, mycourses_sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;


drop table if exists mycoursesold;

rename table mycourses to mycoursesold, mycoursesnew to mycourses;

drop table if exists mycoursesold;
";
close(SQL);

#print $sql;


$rc = system("mysql --defaults-file=$mycnfroot/.my.cnf.mycourses --skip-column-names -u $dbuser -h $dbhost $db </tmp/MCTable.sql");
if ($rc != 0) { print "genmycourses.pl script failed.\nProblem creating mycourses table\n"; unlink("$mycnfroot/.my.cnf.mycourses"); exit(1); }


} # end of if ($newway == 1)


unlink("/tmp/MCTable.sql") unless ($keepsql == 1);
unlink("/tmp/MCTable.current.txt");  # may not exist
unlink("/tmp/MCTable.txt") unless ($keep);
unlink("$mycnfroot/.my.cnf.mycourses");

print "genmycourses.pl script completed without error.\n";

exit(0);


# code for xml files before 1108
sub r1 { 
	@lfparts = split(/_/,$latestfile); # $lfparts[4] has year

	$sections = 0;
	$section = 0;
	$enrollmentsets = 0;
	$enrollmentset = 0;
	$count = 0;
	$writecount = 0;
	
	#
	#filename:
	#out_collab_crse_enrl_1126.xml.20111016-0040
	#
	#part 4:
	# 		1126.xml.20111016-0040
	$lf4term = substr($lfparts[4],0,4);   # 2011

	#if ($latestfile !~ /support|^cm/) {
	if(($latestfile !~ /support/) && ($latestfile !~ /^cm/)){

		#print "$latestfile: $lf4term\n";
		open(F,"$dir/$lf4term/$latestfile");
		@frecs = <F>;
		close(F);
	} elsif ($latestfile =~ /^cm/) { # this is an old toolkit/isis file
		$cmyear  = substr($latestfile,3,4); 
		$cmyear -= 1900; 
		$cmyear *= 10;

		$cmsem = substr($latestfile,7,1);
		$cmsem2 = 2 if ($cmsem == 1);
		$cmsem2 = 6 if ($cmsem == 2);
		$cmsem2 = 8 if ($cmsem == 3);

		$cmterm = $cmyear + $cmsem2;
		#print "$cmterm\n";

		open(F,"$dir/$cmterm/$latestfile");
		@frecs = <F>;
		close(F);
	} else {  # this is a support file--name is the full path
		open(F,"$latestfile");

		@frecs = ( );
		@frecs0 = ( );

		@cc = ();
		@co = ();
		@esets = ();
		@sections = ();

		$cc = 0;
		$co = 0;
		$esets = 0;
		$sections = 0;

		$ccstart = 0;
		$ccend = 0;
		$costart = 0;
		$coend = 0;
		$esetsstart = 0;
		$esetsend = 0;
		$sectionsstart = 0;
		$sectionsend = 0;

		$fcount = 0;
		while ($f = <F>) {

if (1==0) {
			if (($cc == 1) || ($f =~ /<canonical-courses>/)) 
				{ $cc = 1; push(@cc,$f); next;}
			if ($f =~ /<\/canonical-courses>/) { $cc = 0; push(@cc,$f); next; }

			if (($co == 1) || ($f =~ /<course-offerings>/)) 
				{ $co = 1; push(@co,$f); next;}
			if ($f =~ /<\/course-offerings>/) { $co = 0; push(@co,$f); next; }

			if (($esets == 1) || ($f =~ /<enrollment-sets>/)) 
				{ $esets = 1; push(@esets,$f); next; }
			if ($f =~ /<\/enrollment-sets>/) { $esets = 0; push(@esets,$f); next; }

			if (($sections == 1) || ($f =~ /<sections>/)) 
				{ $sections = 1; push(@sections,$f); next;}
			if ($f =~ /<\/sections>/) { $sections = 0; push(@sections,$f); next; }
}

			$ccstart = $fcount if ($f =~ /<canonical-courses>/);
			$ccend   = $fcount if ($f =~ /<\/canonical-courses>/);
			$costart = $fcount if ($f =~ /<course-offerings>/);
			$coend   = $fcount if ($f =~ /<\/course-offerings>/);
			$esetsstart = $fcount if ($f =~ /<enrollment-sets>/);
			$esetsend   = $fcount if ($f =~ /<\/enrollment-sets>/);
			$sectionsstart = $fcount if ($f =~ /<sections>/);
			$sectionsend   = $fcount if ($f =~ /<\/sections>/);

			push(@frecs0,$f);
			$fcount++;
		}
		close(F);

		@frecs = (
			"<cm-data>\n",
			@frecs0[$ccstart..$ccend],
			@frecs0[$costart..$coend],
			@frecs0[$sectionsstart..$sectionsend],
			@frecs0[$esetsstart..$esetsend],
			"<\/cm-data>\n"
		);

		if (1==0) { # make 1==1 if you want to examine the data
		select(undef,undef,undef,1.1); # sleep 1.1s
		$ft = "support" . time() . $$;
		#print "/tmp/$ft\n";
		open(F2,">/tmp/$ft");
		foreach $f (@frecs) { print F2 $f; }
		close(F2);
		#unlink("/tmp/$ft");
		}
	}
	foreach $f (@frecs) {
		chomp($f); $count++;


		# sometimes, sections and/or esets have a description consisting
		# of just 5 digit sched number.  so we capture the course-offering 
		# desc dat and refer to it when we enounter that silliness later
		if ($course_offerings == 0) {
			if ($f =~ /<course-offerings>/) { $course_offerings = 1; next; }
		} else {
			if ($f =~ /<\/course-offerings>/) { $course_offerings = 0; next; }
			if ($course_offering == 0) {
				if ($f =~ /<course-offering>/) { $course_offering = 1; next; }
			} else {
				if ($f =~ /<\/course-offering>/) { $course_offering = 0; next; }
				$coid = $codesc = "";
				if ($f =~ /<eid>/) {$coid = &gettag("eid"); }
				if ($f =~ /<description>/) {
					$codesc = &gettag("description"); 
					$codesc =~ s/:/ /g;
					$codesc =~ s/\t/ /g;
					$codesc =~ s/ +$//;
				}
				if (($coid ne "") && ($codesc ne "")) {
					$codescs{$coid} = $codesc;
				}
				next;
			}
		}


		if ($sections == 0) {
			if ($f =~ /<sections>/) { $sections = 1; next; }
		} else {
			if ($f =~ /<\/sections>/) { $sections = 0; next; }
			if ($section == 0) {
				if ($f =~ /<section>/) { $section = 1; next; }
			} else {
				if ($f =~ /<\/section>/) { $section = 0; next; }

				if ($f =~ /<eid>/) {$sectioneid = &gettag("eid"); }
				if ($f =~ /<enrollment-set-eid>/) {
					$eseteid = &gettag("enrollment-set-eid");
					$sectionsByEset{$eseteid} = $sectioneid;
					if ($f =~ /<title>/) {
						$esettitle = &gettag("title"); 
						#$titlesByEset{$enrollmentseteid} = $esettitle;
						$titlesByEset{$eseteid} = $esettitle;
					}
#					if ($f =~ /<description>/) {
#						$esetdesc = &gettag("description");
#						$esetdesc =~ s/:/ /g;
#						$esetdesc =~ s/\t/ /g;
#						$esetdesc =~ s/ +$//;
#						#$descsByEset{$enrollmentseteid} = $esetdesc;
#
#						# if desc is a 5 digit number, substitute course-offering desc
#						if ($esetdesc =~ /^[0-9]{5,5}$/) {
#							$coid = $eseteid;
#							$coid =~ s/_eset/_MAIN/;
#							$esetdesc = $codescs{$coid};
#							if ($esetdesc eq "") {  # no desc anyway?
#								$coid = $eseteid;
#								$coid =~ s/_eset//;		# use the esetid less trainilg _eset
#								$esetdesc = $coid;
#							}
#							#print "desc substitution: $esetdesc\n";
#						}
#
#						$descsByEset{$eseteid} = $esetdesc;
#						#print "$esetdesc\n" if ($esetdesc=~ /</);
#					}

          # COL-6727
          # SIS no longer passes a section number as the <description>,
          # so we'll always default to the course offering description
					$coid = $eseteid;
					$coid =~ s/_eset/_MAIN/;
					$esetdesc = $codescs{$coid};
					if ($esetdesc eq "") { 
						$coid = $eseteid;
						$coid =~ s/_eset//;		# use the esetid less trailing _eset
						$esetdesc = $coid;
					}
					$descsByEset{$eseteid} = $esetdesc;
				}
	
				if ($members == 0) {
					if ($f =~ /<members>/) {$members = 1; next;}
				} else {
					if ($f =~ /<\/members>/) {$members = 0; next;}
					if ($member == 0) {
						if ($f =~ /<member>/) {$member = 1; next;}
					} else {
						if ($f =~ /<\/member>/) {$member = 0; next;}
						&checkForInstrs();
					} # member == 1?
				} # members == 1?
			} # section == 1?
		} # sections == 1?

		if ($enrollmentsets == 0) {
			if ($f =~ /<enrollment-sets>/) { $enrollmentsets = 1; next; }
		} else {
			if ($f =~ /<\/enrollment-sets>/) { $enrollmentsets = 0; next; }

			if ($enrollmentset == 0) {
				if ($f =~ /<enrollment-set>/) { $enrollmentset = 1; next; }
			} else {
				if ($f =~ /<\/enrollment-set>/){$enrollmentset = 0; next;}

				if ($f =~ /<eid>/) {$enrollmentseteid = &gettag("eid"); }
				if ($f =~ /<title>/) {
					$esettitle = &gettag("title"); 
					$esettitle =~ s/:/ /g; 
					$esettitle =~ s/\t/ /g; 
					$esettitle =~ s/ +$//; 
				}
				if ($f =~ /<description>/) {
					$esetdesc = &gettag("description"); 
					$esetdesc =~ s/:/ /g; 
					$esetdesc =~ s/\t/ /g; 
					$esetdesc =~ s/ +$//; 
				}

				# if desc is a 5 digit number use course-offering desc
				if ($esetdesc =~ /^[0-9]{5,5}$/) {
					$coid = $eseteid;
					$coid =~ s/_eset/_MAIN/;
					$esetdesc = $codescs{$coid};
					if ($esetdesc eq "") {  # no desc anyway?
						$coid = $eseteid;
						$coid =~ s/_eset//;		# use the esetid less trainilg _eset
						$esetdesc = $coid;
					}
					#print "desc substitution: $esetdesc\n";
				}

				if ($f =~ /<\/official-instructors>/) {$officialinstructors = 0; next;}
				if ($f =~ /<official-instructors>/) {$officialinstructors = 1; next;}

				&checkForInstrs("inEset") if ($officialinstructors == 1);

				if ($enrollments == 0) {
					if ($f =~ /<enrollments>/) {$enrollments = 1; next; }
				} else {
					if ($f =~ /<\/enrollments>/) {$enrollments = 0; next; }

					if ($enrollment == 0) {
						if ($f =~ /<enrollment>/) {$enrollment = 1; next; }
					} else {
						if ($f =~ /<\/enrollment>/) {$enrollment = 0; next; }

						if ($f =~ /<userEid>/) {$usereid = &gettag("userEid"); $usereid =~ s/ //g; $usereid = "" if ($usereid =~ /^[0-9]{1,}/);}
						if ($f =~ /<status>/) {$status = &gettag("status");}

						if ($status eq 'enrolled') {
							$sectioneid = $sectionsByEset{$enrollmentseteid};
						
							if ($sectioneid ne "") {
								if ($usereid ne "") {
									$sectionterm =substr($sectioneid,0,4);
									$sectionterm =substr($sectioneid,0,6) if ($sectioneid =~ /^200/);
									#print FF "s:$usereid:$sectioneid\n";
									die "genmycourses.pl script failed.\nNull fields not allowed:\n==>$usereid:$sectionterm:s:$sectioneid:$esettitle:$esetdesc<==\n" if (($usereid eq "") || ($sectionterm eq "") || ($sectioneid eq "") || ($esettitle eq "") || ($esetdesc eq ""));
									print FF "$usereid:$sectionterm:s:$sectioneid:$esettitle:$esetdesc\n";
									$usereid = ""; # kludge to avoid repeat prints ...
									$writecount++;
								}
							} else {
								print "NO sectEid for EsetEid: $enrollmentseteid:\n\ts:$usereid:$sectioneid\n";
							}
						} # enrolled?
					} # enrollment == 1
				} # enrollments == 1
			} # enrollment-set == 1
		} # enrollment-sets == 1
	} # for loop
	#print "$latestfile: $count:$writecount\n";
} # end of sub r1

sub gettag {
	$tag = $_[0];
	return if ($tag eq "");
	$tag =~ s/<//;
	$tag =~ s/>//;
	
	$ff = $f;

	$ff =~ s/<\/$tag>.*$//;
	$ff =~ s/^.*<$tag>//;

	return($ff);
}

sub checkForInstrs {
	$where = $_[0];
	if ($f =~ /<official-instructor>/) {
		if ($where eq 'inEset') {
			$officialinstructor = &gettag("official-instructor"); 
			$officialinstructor =~ s/ //g;
			$officialinstructor = "" if ($officialinstructor =~ /^[0-9]{1,}/);
		}
	} elsif ($f =~ /<userEid>/) {
		$officialinstructor = &gettag("userEid"); 
		$officialinstructor =~ s/ //g;
		$officialinstructor = "" if ($officialinstructor =~ /^[0-9]{1,}/);
		#print "$latestfile: $count:$writecount\n";
		#print "$sectioneid:$officialinstructor\n"; exit;
		# $f = <F>; # get next record
		# OK IF Secondary and TA included
		# if ($f =~ /<role>/) { $role = &gettag("role"); } 
	} 

	# if in section, just use what has been set
	# if in eset, override
	if ($where eq 'inEset') {
		$sectioneid = $sectionsByEset{$enrollmentseteid};
		# NO: next 2 override good data with bad data--keep as is
		#$esettitle = $titlesByEset{$enrollmentseteid};
		#$esetdesc = $descsByEset{$enrollmentseteid};
	}
	if ($sectioneid ne "") {
		if ($officialinstructor ne "") {
			$sectionterm = substr($sectioneid,0,4);
			$sectionterm =substr($sectioneid,0,6) if ($sectioneid =~ /^200/);
			#print FF "i:$officialinstructor:$sectioneid\n";
			#print FF "$officialinstructor:$sectionterm:i:$sectioneid\n";
			die "genmycourses.pl script failed.\nNull fields not allowed:\n==>$officialinstructor:$sectionterm:i:$sectioneid:$esettitle:$esetdesc<==\n" if (($officialinstructor eq "") || ($sectionterm eq "") || ($sectioneid eq "") || ($esettitle eq "") || ($esetdesc eq ""));
			print FF "$officialinstructor:$sectionterm:i:$sectioneid:$esettitle:$esetdesc\n";
			$officialinstructor = ""; # kludge to avoid repeat prints ...
			$writecount++;
		}
	} else {
		if ($where eq 'inEset') {
			print "NO sectEid for EsetEid: $enrollmentseteid:\n\ti:$officialinstructor:$sectioneid\n";
		} else {
			print "NO sectEid for:\n\ti:$officialinstructor:$sectioneid\n";
		}
	}
}
