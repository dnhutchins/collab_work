I included the mysql connector here, because it is the one this was all tested with.

Compile:
javac FixUrls.java

Example execution

java -cp ./mysql-connector-java-5.1.38-bin.jar:. FixUrls "stacs-docker-db1-nfs.its.virginia.edu:3306" "collab_20_test_snapshot" "collab_test" "<PASSWORD REDACTED>" "test_snapshot_verify_run.sql"

Docker execution environment example:

docker run -it -v "/path/to/fix_url:/mnt" java /bin/bash
