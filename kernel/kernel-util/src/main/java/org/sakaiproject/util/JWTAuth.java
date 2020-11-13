package org.sakaiproject.util;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import java.util.Date;
import org.apache.commons.lang3.time.DateUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.sakaiproject.component.cover.ServerConfigurationService;

/* Generates and validates JSON Web Tokens for user authentication */
public class JWTAuth {

  private static Log M_log = LogFactory.getLog(JWTAuth.class);
  private static final String JWT_issuer = "sakai";
  private boolean JWT_enabled = false;
  private String JWT_key = null;
  private int JWT_ttl = 0;
  private Date expiresAt = new Date();
  private String userId = null;

  public JWTAuth(String uid) {
    JWT_enabled = ServerConfigurationService.getBoolean("provider.jwt.enabled", false);
    JWT_key = ServerConfigurationService.getString("provider.jwt.key", null);
    JWT_ttl = ServerConfigurationService.getInt("provider.jwt.ttl", 0);
    userId = uid;
    expiresAt = DateUtils.addSeconds(expiresAt, JWT_ttl);
  }

  public boolean validate(String token) {

    M_log.debug("JWT auth validating userId " + userId);

    if (!JWT_enabled) {
      M_log.info("JWT auth not enabled, returning false");
      return false;
    }

    if ((JWT_key == null) || "".equals(JWT_key)) {
      M_log.error("JWT auth could not obtain JWT signing key from configuration");
      return false;
    }

    if ((userId == null) || "".equals(userId) || "null".equalsIgnoreCase(userId)) {
      M_log.warn("JWT auth failed due to null or empty userId");
      return false;
    }

    if ((token == null) || "".equals(token)) {
      M_log.warn("JWT auth validate failed due to null or empty token");
      return false;
    }

    DecodedJWT dToken = null;

    try {

      JWTVerifier verifier =
          JWT.require(Algorithm.HMAC256(JWT_key))
              .withIssuer(JWT_issuer)
              .withSubject(userId)
              .build();
      dToken = verifier.verify(token);

    } catch (Exception e) {
      M_log.info("JWT auth validate failed for userId " + userId + " with token " + token, e);
      return false;
    }

    M_log.info(
        "JWT auth validate succeeded for userId "
            + userId
            + " with token header and payload "
            + dToken.getHeader()
            + "."
            + dToken.getPayload());
    return true;
  }

  public String getToken() {
    M_log.debug("JWT auth getToken for userId " + userId);

    if (!JWT_enabled) {
      M_log.info("JWT auth not enabled, getToken returning null");
      return null;
    }

    if ((JWT_key == null) || "".equals(JWT_key)) {
      M_log.error("JWT auth could not obtain JWT signing key from configuration");
      return null;
    }

    if ((userId == null) || "".equals(userId) || "null".equalsIgnoreCase(userId)) {
      M_log.warn("JWT auth getToken failed due to null or empty userId");
      return null;
    }

    try {
      return JWT.create()
          .withIssuer(JWT_issuer)
          .withSubject(userId)
          .withExpiresAt(expiresAt)
          .sign(Algorithm.HMAC256(JWT_key));
    } catch (Exception e) {
      M_log.error("JWT auth getToken failed for userId " + userId, e);
      return null;
    }
  }

  public Date getTokenExpiration() {
    return expiresAt;
  }
}
