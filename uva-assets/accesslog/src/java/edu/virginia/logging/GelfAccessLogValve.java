package edu.virginia.logging.accesslogvalve;

import biz.paluch.logging.RuntimeContainer;
import biz.paluch.logging.gelf.intern.ErrorReporter;
import biz.paluch.logging.gelf.intern.GelfMessage;
import biz.paluch.logging.gelf.intern.GelfSender;
import biz.paluch.logging.gelf.intern.GelfSenderFactory;
import biz.paluch.logging.gelf.intern.sender.DefaultGelfSenderProvider;
import biz.paluch.logging.gelf.standalone.DefaultGelfSenderConfiguration;
import java.io.CharArrayWriter;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.connector.Request;
import org.apache.catalina.connector.Response;
import org.apache.catalina.valves.AccessLogValve;
import org.apache.juli.logging.Log;
import org.apache.juli.logging.LogFactory;

/**
 * @author <a href="mailto:dnh8f@virginia.edu>David Hutchins</a>
 * @since 21.10.14 08:13
 */
public class GelfAccessLogValve extends AccessLogValve {

  private static final Map<Class, String> names =
      Collections.unmodifiableMap(
          new HashMap<Class, String>() {
            {
              put(StringElement.class, "TITLE");
            }
          });

  public static final String SYSLOG_LEVEL = "6";

  private String host = "localhost";
  private int port = DefaultGelfSenderProvider.DEFAULT_PORT;
  private GelfSender gelfSender;
  private String facility = "access-log";
  private String prodstatus = "none";

  @Override
  public void log(Request request, Response response, long time) {

    if (gelfSender == null
        || !getState().isAvailable()
        || !getEnabled()
        || logElements == null
        || condition != null && null != request.getRequest().getAttribute(condition)
        || conditionIf != null && null == request.getRequest().getAttribute(conditionIf)) {
      return;
    }

    /**
     * XXX This is a bit silly, but we want to have start and stop time and duration consistent. It
     * would be better to keep start and stop simply in the request and/or response object and
     * remove time (duration) from the interface.
     */
    long start = request.getCoyoteRequest().getStartTime();
    Date date = new Date(start + time);

    GelfMessage message = new GelfMessage();
    message.setFacility(facility);
    message.setFullMessage(request.getMethod() + " " + request.getRequestURI());
    message.setShortMessage(request.getMethod() + " " + request.getRequestURI());
    message.setJavaTimestamp(start + time);
    message.setHost(RuntimeContainer.FQDN_HOSTNAME);
    message.setLevel(SYSLOG_LEVEL);
    message.addField("ProdStatus", prodstatus);
    String title = "";
    for (int i = 0; i < logElements.length; i++) {

      String name = names.get(logElements[i].getClass());

      CharArrayWriter result = new CharArrayWriter(128);
      logElements[i].addElement(result, date, request, response, time);
      if (name != null && name.equals("TITLE")) {
        title = result.toString();
        if (title.split(":").length == 1) {
          title = title.split(":")[0];
        }
        if (title.split(",").length == 2) {
          title = title.split(",")[1];
        }
      } else {
        message.addField(title, result.toString());
      }
    }

    gelfSender.sendMessage(message);
  }

  private void createSender() {
    DefaultGelfSenderConfiguration configuration =
        new DefaultGelfSenderConfiguration(
            new ErrorReporter() {
              private final Log log = LogFactory.getLog(getClass());

              @Override
              public void reportError(String message, Exception e) {
                log.error(message, e);
              }
            });
    configuration.setHost(host);
    configuration.setPort(port);

    gelfSender = GelfSenderFactory.createSender(configuration);
  }

  @Override
  protected synchronized void startInternal() throws LifecycleException {
    createSender();

    super.startInternal();
  }

  @Override
  protected synchronized void stopInternal() throws LifecycleException {
    if (gelfSender != null) {
      gelfSender.close();
      gelfSender = null;
    }
    super.stopInternal();
  }

  public String getHost() {
    return host;
  }

  public void setHost(String host) {
    this.host = host;
  }

  public int getPort() {
    return port;
  }

  public void setPort(int port) {
    this.port = port;
  }

  public void setFacility(String facility) {
    this.facility = facility;
  }

  public String getFacility() {
    return facility;
  }

  public void setProdstatus(String prodstatus) {
    this.prodstatus = prodstatus;
  }

  public String getProdstatus() {
    return prodstatus;
  }
}
