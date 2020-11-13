package edu.virginia.sakai.providers;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Properties;
import org.apache.commons.httpclient.Cookie;
import org.apache.commons.httpclient.HttpClient;
import org.apache.commons.httpclient.cookie.CookiePolicy;
import org.apache.commons.httpclient.methods.PostMethod;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.htmlcleaner.HtmlCleaner;
import org.htmlcleaner.TagNode;
import org.sakaiproject.component.cover.ServerConfigurationService;
import org.sakaiproject.user.api.ExternalUserSearchUDP;
import org.sakaiproject.user.api.UserDirectoryProvider;
import org.sakaiproject.user.api.UserEdit;
import org.sakaiproject.user.api.UserFactory;
import org.sakaiproject.user.api.UsersShareEmailUDP;

/**
 * An implementation of sakai UserDirectoryProvider that authenticates by using an http client call
 * to a pubcookie login server. The intended and only foreseen purpose is to authenticate webdav
 * client calls to sakai webdav addresses. Otherwise it stays out of the way. Hence "Pc4Dav".
 *
 * <p>Our (University of Virgina) environment runs sakai tomcat under apache httpd server, with most
 * affiliated sakai users using true pubcookie for SSO sakai authentication when accessing the sakai
 * UI through their web browsers. (Pubcookie at the application server is implemented for apache,
 * but not for tomcat.) Again and to be clear, this usual user login to the sakai web application
 * uses the true and complete pubcookie handshake. So our sakai users have pubcookie web SSO to get
 * the most from browser logins, including the use of personal certs.
 *
 * <p>But webdav clients don't generally implement cookies, redirection, and so don't implement the
 * pubcookie protocol. So we were left to find another way to authenticate webdav access to sakai,
 * especially wanting users to be able to reuse an existing password, and not require yet another
 * password for them and us to manage.
 *
 * <p>Doing this Pc4Dav "pubcookie ping" was our best way to authenticate webdav for our own variety
 * of affiliated, non-guest sakai users. To be clear, this pc4dav provider is an incomplete use of
 * the pubcookie handshake (e.g., without any http redirection), with the provider code only
 * simulating the initial step of the pubcookie protocol. This is not a full implementation of
 * pubcookie for sakai or tomcat. You must use apache or another httpd for that.
 *
 * <p>The current implementation doesn't use the federating sakai provider to multiplex pc4dav with
 * another provider (jldap) of more / general use. Instead, the pc4dav provider wraps another
 * provider -- in our case jldap -- calling the equivalent jldap methods whose functions it itself
 * can't or shouldn't fulfill.
 */
public class Pc4DavDirectoryProvider
    implements UserDirectoryProvider, ExternalUserSearchUDP, UsersShareEmailUDP {
  private static Log M_log = LogFactory.getLog(Pc4DavDirectoryProvider.class);

  private String[] ignorePatterns = new String[0]; // properties strings

  private UserDirectoryProvider wrappedDirectoryProvider = null;

  String pubcookieLoginServerUrl = "";

  String replyParmName = "";

  String replyParmValue = "";

  String useridParmName = "";

  String passwordParmName = "";

  String requiredCookieName = "pubcookie_l";

  int httpConnectionTimeout = 0;

  String certTestServerUrl = "";

  String truststoreLocation = null; // needed for ssl connection to pubcookie login server

  String truststorePassword = null; // needed for ssl connection to pubcookie login server

  String duoCheckXPath = "";

  public Pc4DavDirectoryProvider() {}

  public void init() {
    ignorePatterns = ServerConfigurationService.getStrings("pc4dav.ignore");

    M_log.info("init()");
    M_log.info("init() pubcookieLoginServerUrl==" + getPubcookieLoginServerUrl());
    M_log.info("init() replyParmName==" + getReplyParmName());
    M_log.info("init() replyParmValue==" + getReplyParmValue());
    M_log.info("init() useridParmName==" + getUseridParmName());
    M_log.info("init() passwordParmName==" + getPasswordParmName());
    M_log.info("init() requiredCookieName==" + getRequiredCookieName());
    M_log.info("init() httpConnectionTimeout==" + getConnectionTimeout());

    M_log.info("init() opt. certTestServerUrl==" + getCertTestServerUrl());

    M_log.info("init() opt. truststoreLocation==" + getTruststoreLocation());
    M_log.info("init() opt. truststorePassword==" + getTruststorePassword());

    if (ignorePatterns == null) {
      ignorePatterns = new String[0];
      M_log.info("init() null pc4dav.ignore patterns");
    } else {
      M_log.info("init() " + ignorePatterns.length + " pc4dav.ignore pattern/s");
      String outVal = "";
      for (int i = 0; i < ignorePatterns.length; i++) {
        if (outVal.length() > 0) outVal = outVal + " : ";
        outVal = outVal + ignorePatterns[i];
      }
      M_log.info("init() pc4dav.ignore patterns:" + outVal);
    }
    try {
      // set truststore with ca chain for server ssl certs (if we are using it)
      // only if java cacerts doesn't contain ca chain authorizing the
      // Pc4DavDirectoryProvider.server's certificate
      if ((getTruststoreLocation() != null)
          && (!"".equals(getTruststoreLocation()))
          && (getTruststorePassword() != null)
          && (!"".equals(getTruststorePassword()))) {
        M_log.info("init() setting truststore system properties . . .");
        M_log.info("init() using truststoreLocation==" + getTruststoreLocation());
        System.setProperty("javax.net.ssl.trustStore", getTruststoreLocation());
        System.setProperty("javax.net.ssl.trustStorePassword", getTruststorePassword());
        M_log.info("init() . . . truststore system properties set");
      } else if ((getTruststoreLocation() != null) || (getTruststorePassword() != null)) {
        M_log.warn(
            "init() truststore conf seems incomplete . . . will use cacerts instead for ssl connections");
      } else {
        M_log.info(
            "init() "
                + "truststore not configured . . . will use java cacerts for ssl connections");
      }
    } catch (Throwable t) {
      M_log.error("init(): exception setting up truststore for java", t);
      M_log.error("init(): continuing without truststore configured");
    }

    // in case there is no test pubcookie login server, the following http "ping" serves
    // to pre-test a new ssl server cert on an alternate server,
    // before it's put into production service on the pubcookie login server.
    if ((getCertTestServerUrl() != null) && !"".equals(getCertTestServerUrl())) {
      M_log.info("authenticateUser() trying cert test http \"ping\" . . .");
      HttpClient testclient = new HttpClient();
      PostMethod testpost = null;
      try {
        testpost = new PostMethod(getCertTestServerUrl());
        testclient
            .getHttpConnectionManager()
            .getParams()
            .setConnectionTimeout(getConnectionTimeout());
        int status = testclient.executeMethod(testpost);
        M_log.info("authenticateUser() cert test http \"ping\" connection status==" + status);
      } catch (IllegalArgumentException iae) {
        M_log.error("authenticateUser() cert test http \"ping\" IllegalArgumentException");
      } catch (IOException ioe) {
        M_log.error("authenticateUser() cert test http \"ping\" IOException");
      } finally {
        testpost.releaseConnection();
      }
      M_log.info("authenticateUser() . . . cert test http \"ping\" tried");
    } else {
      M_log.info("authenticateUser() cert test http \"ping\" not configured");
    }
    // end cert test http "ping"

  }

  public void destroy() {
    M_log.debug("destroy()");
  }

  private final boolean isSecureConnection() {
    boolean isSecureConnection = getPubcookieLoginServerUrl().startsWith("https:");
    return isSecureConnection;
  }

  /** {@inheritDoc} */
  public boolean authenticateUser(String userId, UserEdit edit, String password) {
    M_log.debug("authenticateUser() userId==" + userId + " edit==" + edit);

    boolean missingUserId = false;
    if ((userId == null) || "".equals(userId)) {
      missingUserId = true;
      M_log.error("authenticateUser() bad userid==" + userId);
    } else {
      M_log.debug("authenticateUser() good userid==" + userId);
    }

    boolean missingPassword = false;
    if ((password == null) || "".equals(password)) {
      missingPassword = true;
      M_log.error("authenticateUser() null or empty password");
    } else {
      M_log.debug("authenticateUser() password has contents");
    }

    boolean dontAuthzThisId = false;
    for (int i = 0; i < ignorePatterns.length; i++) {
      if (userId.matches(ignorePatterns[i])) {
        dontAuthzThisId = true;
        M_log.error(
            "authenticateUser() userid=="
                + userId
                + " ignored by Pc4DavDirectoryProvider on matching regex == "
                + ignorePatterns[i]);
        break;
      } else {
        M_log.debug(
            "authenticateUser() userid=="
                + userId
                + " does not match regex == "
                + ignorePatterns[i]);
      }
    }

    if (missingUserId || missingPassword || dontAuthzThisId || (edit == null)) {
      M_log.error("authenticateUser() can't or shouldn't call pubcookie login server to authz");
      return false;
    }

    boolean authenticated =
        false; // return value, changed to true only on login server returning correct cookie
    HttpClient client = new HttpClient();
    PostMethod post = new PostMethod(getPubcookieLoginServerUrl());
    try {
      post.addParameter(getUseridParmName(), userId);
      post.addParameter(getPasswordParmName(), password);
      post.addParameter(getReplyParmName(), getReplyParmValue());
      client.getHttpConnectionManager().getParams().setConnectionTimeout(getConnectionTimeout());
      client.getParams().setCookiePolicy(CookiePolicy.RFC_2109); // this is default
      int status = client.executeMethod(post);
      if (status != 200) {
        M_log.error("authenticateUser() pubcookie login server returned non-200 status==" + status);
      } else {
        M_log.debug("authenticateUser() status==" + status);
        Cookie[] cookies = client.getState().getCookies();
        if (cookies == null) {
          M_log.error("authenticateUser() null cookies array returned by pubcookie login server");
        } else {
          if (cookies.length > 0) {
            M_log.debug(
                "authenticateUser() "
                    + cookies.length
                    + " cookies returned by pubcookie login server");
          } else {
            M_log.debug("authenticateUser() no cookies returned by pubcookie login server");
          }
          for (int i = 0; i < cookies.length; i++) {
            Cookie cookie = cookies[i];
            if (cookie == null) {
              M_log.error("authenticateUser() null cookie returned by pubcookie login server");
            } else {
              String name = cookie.getName();
              String value = cookie.getValue();
              if ((name == null) || "".equals(name)) {
                M_log.error(
                    "authenticateUser() no-name cookie returned by pubcookie login server value=="
                        + value);
              } else if ((value == null) || "".equals(value)) {
                M_log.warn(
                    "authenticateUser() no-value cookie returned by pubcookie login server name=="
                        + name);
              } else {
                M_log.debug(
                    "authenticateUser() cookie returned by pubcookie login server name=="
                        + name
                        + " value=="
                        + value);
              }
              if (name != null && name.equals(getRequiredCookieName())) {
                M_log.debug(
                    "authenticateUser() required cookie returned by pubcookie login server");
                if (value != null
                    && value.length() >= 100
                    && value.indexOf(";") < 0
                    && value.indexOf("\n") < 0) {
                  M_log.debug("authenticateUser() good authz, with cookie value==[" + value + "]");
                  authenticated = true;
                } else {
                  M_log.debug(
                      "authenticateUser() bad authz, with cookie"
                          + "  length=="
                          + value.length()
                          + ", ;-pos=="
                          + value.indexOf(";")
                          + ", LF-pos=="
                          + value.indexOf("\n")
                          + "  value==["
                          + value
                          + "]");
                }
                break;
              } else {
                M_log.debug("authenticateUser() this is not the required cookie, so ignoring it");
              }
            }
          }
          if (!authenticated) {
            // we are still not authenticated, so check for presence of Duo
            // if it exists, primary authentication succeeded, which is good enough for us
            try {
              HtmlCleaner cleaner = new HtmlCleaner();
              TagNode node = cleaner.clean(post.getResponseBodyAsStream());
              if (node.evaluateXPath(getDuoCheckXPath()).length == 1) {
                M_log.info("authenticateUser() good authz by presence of Duo");
                authenticated = true;
              }
            } catch (Exception e) {
              M_log.warn("Duo check failed", e);
            }
          }
        }
      }
    } catch (IllegalArgumentException iae) {
      M_log.error("authenticateUser() IllegalArgumentException");
    } catch (IOException ioe) {
      M_log.error("authenticateUser() IOException");
    } finally {
      post.releaseConnection();
    }

    M_log.debug("authenticate() " + " returning " + authenticated);
    return authenticated;
  }

  /** {@inheritDoc} */
  public boolean findUserByEmail(UserEdit edit, String email) {
    M_log.debug(
        "findUserByEmail(UserEdit edit, String email) wrappedDirectoryProvider=="
            + wrappedDirectoryProvider);
    boolean findUserByEmail = wrappedDirectoryProvider.findUserByEmail(edit, email);
    M_log.debug(
        "findUserByEmail(UserEdit edit, String email) returning wrappedDirectoryProvider.findUserByEmail(edit, email)=="
            + findUserByEmail);
    return findUserByEmail;
  }

  /** {@inheritDoc} */
  public boolean getUser(UserEdit edit) {
    M_log.debug("getUser() wrappedDirectoryProvider==" + wrappedDirectoryProvider);
    boolean gotUser = wrappedDirectoryProvider.getUser(edit);
    M_log.debug("getUser() returning wrappedDirectoryProvider.getUser(edit)==" + gotUser);

    if (gotUser) {

      String sakaiHomePath = System.getProperty("sakai.home");
      File rsrc = new File(sakaiHomePath + "/" + "userTypeMap.properties");

      if (rsrc.exists()) {
        FileInputStream fileInputStream = null;
        try {
          Properties userTypePropMap = new Properties();
          fileInputStream = new FileInputStream(rsrc);
          userTypePropMap.load(fileInputStream);
          String fixType = userTypePropMap.getProperty(edit.getEid());

          String defaultType = userTypePropMap.getProperty("default");
          if (fixType != null) {
            edit.setType(fixType);
          } else {
            if (defaultType != null) {
              edit.setType(defaultType);
            }
          }
        } catch (IOException ioe) {
          M_log.warn("getUser() threw exception while doing user type mapping: " + ioe.toString());
        } finally {
          if (fileInputStream != null) {
            try {
              fileInputStream.close();
              fileInputStream = null;
            } catch (IOException e) {
              M_log.info("getUser(): error closing file: " + e);
            }
          }
        }
      } else {
        M_log.info("getUser(): userTypeMap.properties not found:" + rsrc.toString());
      }
    }

    return gotUser;
  }

  /** {@inheritDoc} */
  public void getUsers(Collection users) {
    M_log.debug("getUsers() wrappedDirectoryProvider==" + wrappedDirectoryProvider);
    wrappedDirectoryProvider.getUsers(users);
  }

  /** {@inheritDoc} */
  public boolean authenticateWithProviderFirst(String id) {
    M_log.debug(
        "authenticateWithProviderFirst() wrappedDirectoryProvider==" + wrappedDirectoryProvider);
    boolean authenticateWithProviderFirst =
        wrappedDirectoryProvider.authenticateWithProviderFirst(id);
    M_log.debug(
        "authenticateWithProviderFirst() returning wrappedDirectoryProvider.authenticateWithProviderFirst(id)=="
            + authenticateWithProviderFirst);
    return authenticateWithProviderFirst;
  }

  /** {@inheritDoc} */
  public Collection findUsersByEmail(String email, UserFactory factory) {
    M_log.debug("findUsersByEmail() wrappedDirectoryProvider==" + wrappedDirectoryProvider);
    if (wrappedDirectoryProvider instanceof UsersShareEmailUDP) {
      return ((UsersShareEmailUDP) wrappedDirectoryProvider).findUsersByEmail(email, factory);
    } else {
      M_log.warn("findUsersByEmail capability is not supported by your provider");
      return new ArrayList<UserEdit>();
    }
  }

  /** {@inheritDoc} */
  public List<UserEdit> searchExternalUsers(
      String criteria, int first, int last, UserFactory factory) {
    M_log.debug("searchExternalUsers() wrappedDirectoryProvider==" + wrappedDirectoryProvider);
    if (wrappedDirectoryProvider instanceof ExternalUserSearchUDP) {
      return ((ExternalUserSearchUDP) wrappedDirectoryProvider)
          .searchExternalUsers(criteria, first, last, factory);
    } else {
      M_log.warn("searchExternalUsers capability is not supported by your provider");
      return new ArrayList<UserEdit>();
    }
  }

  public void setWrappedDirectoryProvider(UserDirectoryProvider wrappedDirectoryProvider) {
    this.wrappedDirectoryProvider = wrappedDirectoryProvider;
  }

  public UserDirectoryProvider getWrappedDirectoryProvider() {
    return wrappedDirectoryProvider;
  }

  public void setPubcookieLoginServerUrl(String pubcookieLoginServerUrl) {
    this.pubcookieLoginServerUrl = pubcookieLoginServerUrl;
  }

  public String getPubcookieLoginServerUrl() {
    return pubcookieLoginServerUrl;
  }

  public void setReplyParmName(String replyParmName) {
    this.replyParmName = replyParmName;
  }

  public String getReplyParmName() {
    return replyParmName;
  }

  public void setReplyParmValue(String replyParmValue) {
    this.replyParmValue = replyParmValue;
  }

  public String getReplyParmValue() {
    return replyParmValue;
  }

  public void setUseridParmName(String useridParmName) {
    this.useridParmName = useridParmName;
  }

  public String getUseridParmName() {
    return useridParmName;
  }

  public void setPasswordParmName(String passwordParmName) {
    this.passwordParmName = passwordParmName;
  }

  public String getPasswordParmName() {
    return passwordParmName;
  }

  public void setRequiredCookieName(String requiredCookieName) {
    this.requiredCookieName = requiredCookieName;
  }

  public String getRequiredCookieName() {
    return requiredCookieName;
  }

  public void setConnectionTimeout(int httpConnectionTimeout) {
    this.httpConnectionTimeout = httpConnectionTimeout;
  }

  public int getConnectionTimeout() {
    return httpConnectionTimeout;
  }

  public void setCertTestServerUrl(String certTestServerUrl) {
    this.certTestServerUrl = certTestServerUrl;
  }

  public String getCertTestServerUrl() {
    return certTestServerUrl;
  }

  public void setTruststoreLocation(String truststoreLocation) {
    this.truststoreLocation = truststoreLocation;
  }

  public String getTruststoreLocation() {
    return truststoreLocation;
  }

  public void setTruststorePassword(String truststorePassword) {
    this.truststorePassword = truststorePassword;
  }

  public String getTruststorePassword() {
    return truststorePassword;
  }

  public void setDuoCheckXPath(String duoCheckXPath) {
    this.duoCheckXPath = duoCheckXPath;
  }

  public String getDuoCheckXPath() {
    return duoCheckXPath;
  }
}
