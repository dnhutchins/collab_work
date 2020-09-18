/**
 * Copyright (c) 2003-2012 The Apereo Foundation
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
package org.sakaiproject.lessonbuildertool.cc;

/**
 * ********* This code is based on a reference implementation done for the IMS Consortium. The
 * copyright notice for that implementation is included below. All modifications are covered by the
 * following copyright notice.
 *
 * <p>Copyright (c) 2011 Rutgers, the State University of New Jersey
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
 */

/**
 * ******************************************************************************** $URL:
 * http://ims-dev.googlecode.com/svn/trunk/cc/IMS_CCParser_v1p0/src/main/java/org/imsglobal/cc/LearningApplicationResourceParser.java
 * $ $Id: LearningApplicationResourceParser.java 227 2011-01-08 18:26:55Z drchuck $
 * *********************************************************************************
 *
 * <p>Copyright (c) 2010 IMS GLobal Learning Consortium
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 *
 * <p>Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * <p>********************************************************************************
 */

import org.jdom2.Element;

public class LearningApplicationResourceParser extends AbstractParser implements ContentParser {

  private static final String HREF = "href";

  public void parseContent(
      DefaultHandler handler,
      CartridgeLoader the_cartridge,
      Element the_resource,
      boolean isProtected)
      throws ParseException {
    handler.startLearningApplicationResource(the_resource.getAttributeValue(HREF), isProtected);
    processResource(the_resource, handler);
    handler.endLearningApplicationResource();
  }
}
