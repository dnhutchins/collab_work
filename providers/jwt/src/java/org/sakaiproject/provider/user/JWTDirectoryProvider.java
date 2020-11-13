package org.sakaiproject.provider.user;

import java.util.Collection;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.sakaiproject.user.api.UserDirectoryProvider;
import org.sakaiproject.user.api.UserEdit;
import org.sakaiproject.util.JWTAuth;

/**
 * An implementation of sakai UserDirectoryProvider that authenticates by using a JSON Web Token
 * This is utilized for WebDAV and other similar logins where a web-based login flow is not possible
 * It handles authentication only -- user information lookup will be handled by higher-up providers
 * in the filter chain, such as JLDAP or similar
 */
public class JWTDirectoryProvider implements UserDirectoryProvider {
  private static Log M_log = LogFactory.getLog(JWTDirectoryProvider.class);

  public JWTDirectoryProvider() {}

  public void init() {
    M_log.debug("JWT init()");
  }

  public void destroy() {
    M_log.debug("JWT destroy()");
  }

  /** {@inheritDoc} */
  public boolean authenticateUser(String userId, UserEdit edit, String token) {
    JWTAuth jwt = new JWTAuth(userId);
    if (jwt == null) {
      M_log.error("JWT object is null, returning false");
      return false;
    }
    return jwt.validate(token);
  }

  /** {@inheritDoc} */
  public boolean findUserByEmail(UserEdit edit, String email) {
    return false;
  }

  /** {@inheritDoc} */
  public boolean getUser(UserEdit edit) {
    return false;
  }

  /** {@inheritDoc} */
  public void getUsers(Collection users) {}

  /** {@inheritDoc} */
  public boolean authenticateWithProviderFirst(String id) {
    return false;
  }
}
