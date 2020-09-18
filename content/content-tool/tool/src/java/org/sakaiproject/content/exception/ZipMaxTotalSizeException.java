package org.sakaiproject.content.exception;

import org.sakaiproject.exception.SakaiException;

/**
 * ZipMaxTotalSizeException is thrown whenever the size of all files to be zipped exceeds the
 * maximum permitted in default.sakai.properties.
 */
public class ZipMaxTotalSizeException extends SakaiException {}
