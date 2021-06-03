/**
 * ******************************************************************************** $URL$ $Id$
 * **********************************************************************************
 *
 * <p>Copyright (c) 2003, 2004, 2005, 2006, 2007, 2008, 2009 The Sakai Foundation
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
package org.sakaiproject.search.api;

import java.util.List;

/** @author ieb */
public interface SearchAggregatedResult {

  /**
   * An absolute URL to the resource (no host, protocol or port)
   *
   * @return
   */
  String getSiteUrl();

  /**
   * The title of the resource, usually including the type (eg Wiki Page, Resource)
   *
   * @return
   */
  String getSiteTitle();

  /**
   * get the siteId for this document
   *
   * @return
   */
  String getSiteId();

  /**
   * get the List od SearchResults
   *
   * @return
   */
  List<SearchResult> getResults();
}
