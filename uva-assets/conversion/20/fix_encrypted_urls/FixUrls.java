import java.io.BufferedWriter;
import java.io.FileWriter;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FixUrls {
  // The URLEncryption key, this is being removed so cleartext here, whatever
  static String key = "LiCnUBf7zY2npnw4";

  // The method used to decrypt the string
  public static byte[] xorBA(byte[] s1x, byte[] s2x) {
    if (s1x == null || s2x == null) return null;

    int s1l = s1x.length;
    int s2l = s2x.length;
    byte[] ret = new byte[s2l];

    for (int i = 0; i < s2l; i++) {
      ret[i] = (byte) (s2x[i] ^ s1x[i % s1l]);
    }

    return ret;
  }

  // Helper to handle the URL Safe encoding
  public static String base64FromUrlSafe(String s) {
    s = s.replace("-", "+");
    s = s.replace("_", "/");
    s = s.replace("~", "=");
    return s;
  }

  // Helper to take in an encrypted string and return the cleattext
  public static String decrypt_url(String encUrl) {
    byte[] encPathBA = Base64.getDecoder().decode(base64FromUrlSafe(encUrl));
    encPathBA = xorBA(key.getBytes(), encPathBA);
    return new String(encPathBA);
  }

  // Helper to escape URI segments.
  public static String encodePath(String input) {
    StringBuilder resultStr = new StringBuilder();
    for (char ch : input.toCharArray()) {
      if (isUnsafe(ch) && ch != 47) {
        resultStr.append('%');
        resultStr.append(toHex(ch / 16));
        resultStr.append(toHex(ch % 16));
      } else {
        resultStr.append(ch);
      }
    }
    return resultStr.toString();
  }

  private static char toHex(int ch) {
    return (char) (ch < 10 ? '0' + ch : 'A' + ch - 10);
  }

  private static boolean isUnsafe(char ch) {
    if (ch > 128 || ch < 0) return true;
    return " %$&+,/:;=?@<>#%".indexOf(ch) >= 0;
  }

  // Args are. DB Hostname, DB Name, DB User, DB Password, Output file name
  public static void main(String[] args) {
    Connection conn = null;
    Statement stmt = null;
    ResultSet rs = null;

    String dbHost = args[0];
    String db = args[1];
    String user = args[2];
    String password = URLEncoder.encode(args[3]);
    String fileName = args[4];

    // The Map of Columns to be converted, with an array containing the table name and primary key.
    Map<String, String[]> workTables = new HashMap<>();
    workTables.put(
        "ASN_ASSIGNMENT::INSTRUCTIONS",
        new String[] {"ASN_ASSIGNMENT", "ASSIGNMENT_ID", "INSTRUCTIONS", ""});
    workTables.put(
        "ASN_SUBMISSION::FEEDBACK_COMMENT",
        new String[] {"ASN_SUBMISSION", "SUBMISSION_ID", "FEEDBACK_COMMENT", ""});
    workTables.put(
        "ASN_SUBMISSION::FEEDBACK_TEXT",
        new String[] {"ASN_SUBMISSION", "SUBMISSION_ID", "FEEDBACK_TEXT", ""});
    workTables.put(
        "ASN_SUBMISSION::TEXT", new String[] {"ASN_SUBMISSION", "SUBMISSION_ID", "TEXT", ""});
    workTables.put(
        "ASN_SUBMISSION::VALUE",
        new String[] {"ASN_SUBMISSION_PROPERTIES", "SUBMISSION_ID", "VALUE", ""});
    workTables.put(
        "MAILARCHIVE_MESSAGE::BODY",
        new String[] {"MAILARCHIVE_MESSAGE", "MESSAGE_ID", "BODY", "CHANNEL_ID"});
    workTables.put("MFR_MESSAGE_T::BODY", new String[] {"MFR_MESSAGE_T", "ID", "BODY", ""});
    workTables.put(
        "MFR_OPEN_FORUM_T::EXTENDED_DESCRIPTION",
        new String[] {"MFR_OPEN_FORUM_T", "ID", "EXTENDED_DESCRIPTION", ""});
    workTables.put(
        "MFR_TOPIC_T::EXTENDED_DESCRIPTION",
        new String[] {"MFR_TOPIC_T", "ID", "EXTENDED_DESCRIPTION", ""});
    workTables.put(
        "POLL_POLL::POLL_DETAILS", new String[] {"POLL_POLL", "POLL_ID", "POLL_DETAILS", ""});
    workTables.put(
        "SAKAI_SITE::DESCRIPTION", new String[] {"SAKAI_SITE", "SITE_ID", "DESCRIPTION", ""});
    workTables.put(
        "SAKAI_SYLLABUS_DATA::asset", new String[] {"SAKAI_SYLLABUS_DATA", "id", "asset", ""});
    workTables.put("SAM_ANSWER_T::TEXT", new String[] {"SAM_ANSWER_T", "ANSWERID", "TEXT", ""});
    workTables.put(
        "SAM_ASSESSMENTBASE_T::description",
        new String[] {"SAM_ASSESSMENTBASE_T", "ID", "description", ""});
    workTables.put(
        "SAM_ITEMFEEDBACK_T::TEXT",
        new String[] {"SAM_ITEMFEEDBACK_T", "ITEMFEEDBACKID", "TEXT", ""});
    workTables.put(
        "SAM_ITEMGRADING_T::RATIONALE",
        new String[] {"SAM_ITEMGRADING_T", "ITEMGRADINGID", "RATIONALE", ""});
    workTables.put(
        "SAM_ITEMGRADING_T::ANSWERTEXT",
        new String[] {"SAM_ITEMGRADING_T", "ITEMGRADINGID", "ANSWERTEXT", ""});
    workTables.put(
        "SAM_ITEMTEXT_T::TEXT", new String[] {"SAM_ITEMTEXT_T", "ITEMTEXTID", "TEXT", ""});
    workTables.put(
        "SAM_ITEM_T::INSTRUCTION", new String[] {"SAM_ITEM_T", "ITEMID", "INSTRUCTION", ""});
    workTables.put(
        "SAM_PUBLISHEDANSWER_T::TEXT",
        new String[] {"SAM_PUBLISHEDANSWER_T", "ANSWERID", "TEXT", ""});
    workTables.put(
        "SAM_PUBLISHEDASSESSMENT_T::description",
        new String[] {"SAM_PUBLISHEDASSESSMENT_T", "ID", "description", ""});
    workTables.put(
        "SAM_PUBLISHEDITEMFEEDBACK_T::TEXT",
        new String[] {"SAM_PUBLISHEDITEMFEEDBACK_T", "ITEMFEEDBACKID", "TEXT", ""});
    workTables.put(
        "SAM_PUBLISHEDITEMTEXT_T::TEXT",
        new String[] {"SAM_PUBLISHEDITEMTEXT_T", "ITEMTEXTID", "TEXT", ""});
    workTables.put(
        "SAM_PUBLISHEDITEM_T::INSTRUCTION",
        new String[] {"SAM_PUBLISHEDITEM_T", "ITEMID", "INSTRUCTION", ""});
    workTables.put(
        "SAM_PUBLISHEDSECTION_T::description",
        new String[] {"SAM_PUBLISHEDSECTION_T", "SECTIONID", "description", ""});
    workTables.put(
        "SAM_SECTION_T::description",
        new String[] {"SAM_SECTION_T", "SECTIONID", "description", ""});
    workTables.put(
        "jforum_posts_text::post_text",
        new String[] {"jforum_posts_text", "post_id", "post_text", ""});
    workTables.put(
        "jforum_search_words::word", new String[] {"jforum_search_words", "word_id", "word", ""});
    workTables.put(
        "lesson_builder_comments::commenttext",
        new String[] {"lesson_builder_comments", "id", "commenttext", ""});
    workTables.put(
        "lesson_builder_items::html", new String[] {"lesson_builder_items", "id", "html", ""});
    workTables.put(
        "rwikicurrentcontent::content", new String[] {"rwikicurrentcontent", "id", "content", ""});
    workTables.put(
        "rwikihistorycontent::content", new String[] {"rwikihistorycontent", "id", "content", ""});
    workTables.put(
        "signup_meetings::description", new String[] {"signup_meetings", "id", "description", ""});

    int badCount = 0;
    int goodCount = 0;
    int emptyCount = 0;
    Date startTime = new Date(System.currentTimeMillis());

    BufferedWriter writer = null;
    try {
      writer = new BufferedWriter(new FileWriter(fileName));
    } catch (Exception ex) {
      System.out.println("File write error:" + ex);
    }

    try {
      conn =
          DriverManager.getConnection(
              "jdbc:mysql://"
                  + dbHost
                  + "/"
                  + db
                  + "?user="
                  + user
                  + "&password="
                  + password
                  + "&useSSL=false");

      stmt = conn.createStatement();

      // Loop over the columns that need conversion
      for (Map.Entry<String, String[]> entry : workTables.entrySet()) {
        String tableName = entry.getValue()[0];
        String pkName = entry.getValue()[1];
        String columnName = entry.getValue()[2];
        String secondaryKey = entry.getValue()[3];
        String thisTitle = entry.getKey();
        boolean hasSecond = false;
        if (!"".equals(secondaryKey)) hasSecond = true;
        String secondSQL = "";
        if (hasSecond) {
          secondSQL = "," + secondaryKey + " ";
        }
        System.out.println(
            "Starting Table/column: "
                + thisTitle
                + ", Pri Key: "
                + pkName
                + secondSQL
                + ", Status: "
                + goodCount
                + " successes, "
                + badCount
                + " failures, and "
                + emptyCount
                + " empties");

        // Find any records containing an xcontent (URL Encryption) link
        if (stmt.execute(
            "SELECT "
                + columnName
                + ","
                + pkName
                + secondSQL
                + " FROM "
                + tableName
                + " WHERE "
                + columnName
                + " LIKE '%access/xcontent/%'")) {
          rs = stmt.getResultSet();
          // Loop over the result records for this column/table
          while (rs.next()) {
            String workValue = rs.getString(columnName);
            String pkValue = rs.getString(pkName);
            String secondPkValue = "";
            String secondOutSQL = "";
            if (hasSecond) {
              secondPkValue = rs.getString(secondaryKey);
              secondOutSQL = " AND " + secondaryKey + " = '" + secondPkValue + "'";
            }
            Pattern pattern = Pattern.compile("/access/xcontent/[^/]*/");
            Matcher matcher = pattern.matcher(workValue);
            // Loop over matches within this record
            while (matcher.find()) {
              String original = matcher.group();
              String match = URLDecoder.decode(original);
              String encrypted = null;
              // Split the matched text on /, to extract the encrypted portion
              // e.g.
              // /access/xcontent/KxssGyVtAAEfaQpaFQpaDHlYd0Nhe19SVzsDDBFDFFV7WHcPY3RSBkJr/
              try {
                encrypted = match.split("/")[3];
              } catch (Exception ex) {
                if ("/access/xcontent//".equals(original)) {
                  emptyCount++;
                  try {
                    writer.write(
                        "UPDATE "
                            + tableName
                            + " SET "
                            + columnName
                            + " = REPLACE("
                            + columnName
                            + ", '"
                            + original
                            + "', '/access/content//') WHERE "
                            + pkName
                            + " = '"
                            + pkValue
                            + "'"
                            + secondOutSQL
                            + ";\r\n");
                  } catch (Exception exf) {
                    System.out.println("File write error:" + exf);
                  }
                } else {
                  badCount++;
                  System.out.println("----------------");
                  System.out.println("Failed on:");
                  System.out.println(original);
                  System.out.println("Couldn't split, bad count: " + badCount);
                }
                continue;
              }
              String decryped = null;
              // Decrypt the string
              // "KxssGyVtAAEfaQpaFQpaDHlYd0Nhe19SVzsDDBFDFFV7WHcPY3RSBkJr" becomes
              // "group/f6e084ed-8514-499e-b1ba-ca714a664182"
              try {
                decryped = decrypt_url(encrypted);
              } catch (Exception ex) {
                badCount++;
                System.out.println("----------------");
                System.out.println("Failed on:");
                System.out.println(original);
                System.out.println("Couldn't decode, bad count: " + badCount);
                continue;
              }
              goodCount++;
              // Write the conversion SQL to file
              try {
                writer.write(
                    "UPDATE "
                        + tableName
                        + " SET "
                        + columnName
                        + " = REPLACE("
                        + columnName
                        + ", '"
                        + original
                        + "', '/access/content/"
                        + encodePath(decryped)
                        + "/') WHERE "
                        + pkName
                        + " = '"
                        + pkValue
                        + "'"
                        + secondOutSQL
                        + ";\r\n");
              } catch (Exception ex) {
                System.out.println("File write error:" + ex);
              }
            }
          }
        }
      }
      try {
        writer.close();
      } catch (Exception ex) {
        System.out.println("File write error:" + ex);
      }
      SimpleDateFormat formatter = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss");
      Date endTime = new Date(System.currentTimeMillis());
      System.out.println(
          "Finished with "
              + goodCount
              + " successes, "
              + badCount
              + " failures, and "
              + emptyCount
              + " empties");
      System.out.println(
          "Started at: "
              + formatter.format(startTime)
              + ", Finished at: "
              + formatter.format(endTime));

    } catch (SQLException ex) {
      // handle any errors
      System.out.println("SQLException: " + ex.getMessage());
      System.out.println("SQLState: " + ex.getSQLState());
      System.out.println("VendorError: " + ex.getErrorCode());
    }
  }
}
