/**
 * ********************************************************************************
 *
 * <p>Copyright (c) 2017 The Sakai Foundation
 *
 * <p>Original developers:
 *
 * <p>Unicon
 *
 * <p>Licensed under the Educational Community License, Version 2.0 (the "License"); you may not use
 * this file except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.osedu.org/licenses/ECL-2.0
 *
 * <p>Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * <p>********************************************************************************
 */
package org.sakaiproject.rubrics;

import javax.validation.Valid;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

@Data
@Configuration
@Validated
@ConfigurationProperties(prefix = "rubrics")
public class RubricsConfiguration {

  public static final String RUBRICS_TOKEN_SIGNING_SHARED_SECRET_PROPERTY =
      "rubrics.integration.token-secret";
  public static final String RUBRICS_TOKEN_SIGNING_SHARED_SECRET_DEFAULT = "12345678900909091234";

  @Valid private RubricsInstanceConfiguration instance;
}
