import java.net.URLEncoder;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;

public class CheckUrls {

  static String key = "LiCnUBf7zY2npnw4";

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

  public static String base64FromUrlSafe(String s) {
    s = s.replace("-", "+");
    s = s.replace("_", "/");
    s = s.replace("~", "=");
    return s;
  }

  public String decrypt_url(String encUrl) {
    byte[] encPathBA = Base64.getDecoder().decode(base64FromUrlSafe(encUrl));
    encPathBA = xorBA(key.getBytes(), encPathBA);
    return new String(encPathBA);
  }

  public static void main(String[] args) {
    Connection conn = null;
    Statement stmt = null;
    ResultSet rs = null;

    String dbHost = args[0];
    String db = args[1];
    String user = args[2];
    String password = URLEncoder.encode(args[3]);

    Set<String> excludedTypes =
        new HashSet<>(
            Arrays.asList(
                "BIGINT",
                "BIT",
                "INT",
                "DATETIME",
                "DOUBLE",
                "TINYINT",
                "TIMESTAMP",
                "ENUM",
                "MEDIUMINT",
                "SMALLINT",
                "BIGINT UNSIGNED",
                "MEDIUMINT UNSIGNED",
                "SMALLINT UNSIGNED",
                "DATE",
                "CHAR",
                "TINYBLOB",
                "DECIMAL",
                "FLOAT",
                "LONGBLOB",
                "BLOB",
                "TIME",
                "INT UNSIGNED"));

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

      DatabaseMetaData metaData = conn.getMetaData();
      String[] types = {"TABLE"};
      ResultSet tables = metaData.getTables(null, null, "%", types);
      stmt = conn.createStatement();
      while (tables.next()) {
        String tableName = tables.getString("TABLE_NAME");
        ResultSet columns = metaData.getColumns(null, null, tableName, null);
        while (columns.next()) {
          String name = columns.getString("COLUMN_NAME");
          String type = columns.getString("TYPE_NAME");
          if (excludedTypes.contains(type)) continue;
          if (stmt.execute(
              "SELECT count(1) COUNT from "
                  + tableName
                  + " where "
                  + name
                  + " like '%access/xcontent/%'")) {
            rs = stmt.getResultSet();
            while (rs.next()) {
              int hitCount = Integer.parseInt(rs.getString("COUNT"));
              if (hitCount > 0) {
                System.out.println(
                    "Found " + hitCount + " hits in column " + name + " of table " + tableName);
              }
            }
          }
        }
      }

    } catch (SQLException ex) {
      // handle any errors
      System.out.println("SQLException: " + ex.getMessage());
      System.out.println("SQLState: " + ex.getSQLState());
      System.out.println("VendorError: " + ex.getErrorCode());
    }
  }
}
