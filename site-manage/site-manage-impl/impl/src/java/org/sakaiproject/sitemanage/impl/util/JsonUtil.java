package org.sakaiproject.sitemanage.impl.util;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

@Slf4j
public final class JsonUtil {

  private JsonUtil() {
    // no instances
  }

  /**
   * Deserialise fragment to a list. If any errors, returns null.
   *
   * @param json
   * @param type
   * @return
   */
  public static <T extends Object> List<T> deserialiseList(final String json, Class<T> type) {
    try {
      final Gson gson =
          new GsonBuilder()
              .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_DASHES)
              .enableComplexMapKeySerialization()
              .create();

      Type listType = TypeToken.getParameterized(List.class, type).getType();

      return gson.fromJson(json, listType);
    } catch (JsonParseException e) {
      log.error("Error parsing JSON: {}", json);
      log.error("Exception:", e);
    }
    return null;
  }

  /**
   * Cleans the JSON string of anything that might break the parsing
   *
   * @param value
   * @return
   */
  public static String cleanJson(String value) {
    String rval = value;
    rval = StringUtils.remove(rval, "<br/>");
    // add extra rules here as desired
    return rval;
  }
}
