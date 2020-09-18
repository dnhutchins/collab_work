/**
 * Copyright (c) 2003 The Apereo Foundation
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
package org.sakaiproject.component.app.scheduler.jobs.cm.processor.sis;

import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.sakaiproject.component.app.scheduler.jobs.cm.processor.ProcessorState;

@Slf4j
public class SectionCategoryProcessor extends AbstractCMProcessor {

  public void processRow(String[] data, ProcessorState state) throws Exception {
    log.debug("Reconciling section cateogory {}", data[0]);

    List<String> sectionCategories = cmService.getSectionCategories();

    if (!sectionCategories.contains(data[0])) {
      cmAdmin.addSectionCategory(data[0], data[1]);
    }
  }

  public String getProcessorTitle() {
    return "Section Category Processor";
  }
}
