--
-- quartz post-conversion cleanup queries for 20
-- remove vestigial quartz jobs that prevent sakai startup
-- 

-- these will need to go, no matter what (no longer in sakai)
delete from QRTZ_CRON_TRIGGERS where TRIGGER_NAME='daily 4:30am';
delete from QRTZ_TRIGGERS where JOB_NAME='Course Evals Active Update';
delete from QRTZ_JOB_DETAILS where JOB_NAME='Course Evals Active Update';
delete from QRTZ_CRON_TRIGGERS where TRIGGER_NAME='every minute';
delete from QRTZ_TRIGGERS where JOB_NAME='Scheduled Invocation Runner';
delete from QRTZ_JOB_DETAILS where JOB_NAME='Scheduled Invocation Runner';


-- enable these if delegated access hasn't been merged (COL-7032)
/*
delete from QRTZ_CRON_TRIGGERS where TRIGGER_NAME='daily 6am';
delete from QRTZ_TRIGGERS where JOB_NAME='DA Site Hierarchy Job';
delete from QRTZ_JOB_DETAILS where JOB_NAME='DA Site Hierarchy Job';
delete from QRTZ_CRON_TRIGGERS where TRIGGER_NAME='daily 5am';
delete from QRTZ_TRIGGERS where JOB_NAME='DA Site Properties Job';
delete from QRTZ_JOB_DETAILS where JOB_NAME='DA Site Properties Job';
*/


-- enable these if samigo auto-submit hasn't been patched
/*
delete from QRTZ_CRON_TRIGGERS where TRIGGER_NAME='every 5 mins';
delete from QRTZ_TRIGGERS where JOB_NAME='Samigo Auto-Submit';
*/


-- enable this if quartz jobs weren't cleanly disabled before collab shutdown (eg, loaded from a dump)
/*
delete from QRTZ_FIRED_TRIGGERS;
*/
