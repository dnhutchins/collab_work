/**
 * Copyright (c) 2003-2018 The Apereo Foundation
 *
 * <p>Licensed under the Educational Community License, Version 2.0 (the "License"); you may not use
 * this file except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://opensource.org/licenses/ecl2
 *
 * <p>Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.sakaiproject.gradebookng.business.importExport;

import java.io.Serializable;
import java.util.SortedSet;
import java.util.concurrent.ConcurrentSkipListSet;
import lombok.Getter;

/** Report for info pertaining to the grade override portion of spreadsheet imports */
public class OverrideSchemaReport implements Serializable {
  @Getter
  private final SortedSet<String>
      unknownSchemas; // schemas being imported that aren't in the gradebook

  @Getter
  private final SortedSet<String>
      schemasWithInvalidGrades; // schemas that have invalid values being imported

  public OverrideSchemaReport() {
    unknownSchemas = new ConcurrentSkipListSet<>();
    schemasWithInvalidGrades = new ConcurrentSkipListSet<>();
  }

  public void addUnknownSchema(String schemaUid) {
    if (schemaUid != null) {
      unknownSchemas.add(schemaUid);
    }
  }

  public void addSchemaWithInvalidGrades(String schemaUid) {
    if (schemaUid != null) {
      schemasWithInvalidGrades.add(schemaUid);
    }
  }

  public int getOmittedSchemaCount() {
    return unknownSchemas.size() + schemasWithInvalidGrades.size();
  }
}
