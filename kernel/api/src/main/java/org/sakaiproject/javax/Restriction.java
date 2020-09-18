/**
 * ******************************************************************************** $URL$ $Id$
 * **********************************************************************************
 *
 * <p>Copyright (c) 2008 Sakai Foundation
 *
 * <p>Licensed under the Educational Community License, Version 2.0 (the "License"); you may not use
 * this file except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.opensource.org/licenses/ECL-2.0
 *
 * <p>Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * <p>********************************************************************************
 */
package org.sakaiproject.javax;

/**
 * Defines a restriction in a search, this is like saying: where userId = '123'; OR where userId
 * like '%aaronz%';
 *
 * @author Aaron Zeckoski (azeckoski@gmail.com)
 */
public class Restriction {

  public static final int EQUALS = 0;
  public static final int GREATER = 1;
  public static final int LESS = 2;
  public static final int LIKE = 3;
  public static final int NULL = 4;
  public static final int NOT_NULL = 5;
  public static final int NOT_EQUALS = 6;

  /** the name of the field (property) in the persisted object */
  public String property;
  /** the value of the {@link #property} (can be an array of items) */
  public Object value;
  /**
   * the comparison to make between the property and the value, use the defined constants: e.g.
   * EQUALS, LIKE, etc...
   */
  public int comparison = EQUALS;

  /**
   * Simple restriction where the property must equal the value
   *
   * @param property the name of the field (property) in the persisted object
   * @param value the value of the {@link #property} (can be an array of items)
   */
  public Restriction(String property, Object value) {
    this.property = property;
    this.value = value;
  }

  /**
   * Restriction which defines the type of comparison to make between a property and value
   *
   * @param property the name of the field (property) in the persisted object
   * @param value the value of the {@link #property} (can be an array of items)
   * @param comparison the comparison to make between the property and the value, use the defined
   *     constants: e.g. EQUALS, LIKE, etc...
   */
  public Restriction(String property, Object value, int comparison) {
    this.property = property;
    this.value = value;
    this.comparison = comparison;
  }

  @Override
  public String toString() {
    return "restriction::prop:" + property + ",value:" + value + ",comp:" + comparison;
  }
}
