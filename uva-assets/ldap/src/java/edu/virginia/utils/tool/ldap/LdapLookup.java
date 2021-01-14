package edu.virginia.utils.tool.ldap;

import static org.springframework.ldap.query.LdapQueryBuilder.query;

import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.TreeMap;
import javax.naming.NamingEnumeration;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import org.springframework.ldap.core.AttributesMapper;
import org.springframework.ldap.core.LdapTemplate;

public class LdapLookup {

  private LdapTemplate ldapTemplate;

  public void setLdapTemplate(LdapTemplate ldapTemplate) {
    this.ldapTemplate = ldapTemplate;
  }

  public List<Map<String, String>> performUidSearch(String uid) {
    return ldapTemplate.search(
        query().where("objectclass").is("person").and("uid").is(uid),
        (AttributesMapper<Map<String, String>>)
            (Attributes attrs) -> {
              Map<String, String> map = new TreeMap<>();
              NamingEnumeration<? extends Attribute> attributesEnum = attrs.getAll();
              while (attributesEnum.hasMore()) {
                Attribute attr = attributesEnum.next();
                // Photos come back as binary data, so we encode them to display
                if ("uvaUniversityIdPhoto".equals(attr.getID())
                    || "uvaUniversityIdPhotoThumb".equals(attr.getID())) {
                  NamingEnumeration attributeEnum = attr.getAll();
                  String encodedValue =
                      Base64.getEncoder().encodeToString((byte[]) attributeEnum.next());
                  map.put(attr.getID(), encodedValue);
                } else {
                  NamingEnumeration attributeEnum = attr.getAll();
                  StringJoiner joiner = new StringJoiner(", ");
                  while (attributeEnum.hasMore()) {
                    String value = (String) attributeEnum.next();
                    joiner.add(value);
                  }
                  map.put(attr.getID(), joiner.toString());
                }
              }
              return map;
            });
  }
}
