/**
 * ******************************************************************************** $URL$ $Id$
 * **********************************************************************************
 *
 * <p>Copyright (c) 2007, 2008, 2009 The Sakai Foundation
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
package org.sakaiproject.tool.assessment.contentpackaging;

import java.io.UnsupportedEncodingException;
import java.net.URL;
import java.net.URLDecoder;
import java.util.Date;
import java.util.HashMap;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.sakaiproject.component.cover.ServerConfigurationService;
import org.sakaiproject.content.api.ContentHostingService;
import org.sakaiproject.exception.IdUnusedException;
import org.sakaiproject.exception.PermissionException;
import org.sakaiproject.exception.ServerOverloadException;
import org.sakaiproject.exception.TypeException;
import org.sakaiproject.tool.assessment.data.dao.assessment.AssessmentData;
import org.sakaiproject.tool.assessment.data.ifc.assessment.AnswerFeedbackIfc;
import org.sakaiproject.tool.assessment.data.ifc.assessment.AnswerIfc;
import org.sakaiproject.tool.assessment.data.ifc.assessment.AssessmentAttachmentIfc;
import org.sakaiproject.tool.assessment.data.ifc.assessment.ItemAttachmentIfc;
import org.sakaiproject.tool.assessment.data.ifc.assessment.ItemDataIfc;
import org.sakaiproject.tool.assessment.data.ifc.assessment.ItemFeedbackIfc;
import org.sakaiproject.tool.assessment.data.ifc.assessment.ItemTextIfc;
import org.sakaiproject.tool.assessment.data.ifc.assessment.SectionAttachmentIfc;
import org.sakaiproject.tool.assessment.data.ifc.assessment.SectionDataIfc;
import org.sakaiproject.tool.assessment.data.ifc.shared.TypeIfc;
import org.sakaiproject.tool.assessment.facade.AssessmentFacade;
import org.sakaiproject.tool.assessment.facade.SectionFacade;
import org.sakaiproject.tool.assessment.qti.util.XmlUtil;
import org.sakaiproject.tool.assessment.services.assessment.AssessmentService;
import org.sakaiproject.user.api.User;
import org.sakaiproject.user.cover.UserDirectoryService;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Text;

/**
 * Copyright: Copyright (c) 2007 Sakai
 *
 * @version $Id$
 */
@Slf4j
public class ManifestGenerator {

  /** default namespace and metadata namespace */
  private static String DEFAULT_NAMESPACE_URI = "http://www.imsglobal.org/xsd/imscp_v1p1";

  private static String DEFAULT_NAMESPACE_SCHEMA_LOCATION =
      "http://www.imsglobal.org/xsd/imscp_v1p1.xsd";
  private static String IMSMD_NAMESPACE_URI = "http://www.imsglobal.org/xsd/imsmd_v1p2";
  private static String IMSMD_NAMESPACE_SCHEMA_LOCATION =
      "http://www.imsglobal.org/xsd/imsmd_v1p2.xsd";

  private static String EXPORT_ASSESSMENT = "exportAssessment";
  private static String EXPORT_ASSESSMENT_XML = EXPORT_ASSESSMENT + ".xml";
  private Document document;
  private String assessmentId;
  private HashMap<String, byte[]> contentMap = new HashMap<>();
  private ContentHostingService contentHostingService;

  public ManifestGenerator(String assessmentId) {
    this.assessmentId = assessmentId;
  }

  public String getManifest() {
    document = readXMLDocument();
    if (document == null) {
      log.info("document == null");
      return "";
    }
    String xmlString = XmlUtil.getDOMString(document);
    String newXmlString = xmlString;
    if (xmlString.startsWith("<?xml version")) {
      newXmlString =
          xmlString.replaceFirst("version=\"1.0\"", "version=\"1.0\"  encoding=\"UTF-8\"");
    }
    log.debug(newXmlString);
    return newXmlString;
  }

  public HashMap<String, byte[]> getContentMap() {
    return contentMap;
  }

  private Document readXMLDocument() {
    document = getDocument();
    // Need to create upper level metadata elements
    Element manifestElement = createManifestElement();
    document.appendChild(manifestElement);
    // create manifest metadata
    Element metadata = createDefaultNSElement("metadata");
    appendLOMMetadataToElement(EXPORT_ASSESSMENT, metadata);
    manifestElement.appendChild(metadata);
    // Need organizations element
    Element organizationsElement = createOrganizationsElement();
    manifestElement.appendChild(organizationsElement);
    // resources
    Element resourcesElement = createDefaultNSElement("resources");
    // resource
    Element resourceElement = createResourceElement();
    Element xmlFileElement = createFileElement(EXPORT_ASSESSMENT_XML);
    resourceElement.appendChild(xmlFileElement);
    setContentHostingService();
    getAttachments();
    getFCKAttachments();
    for (String filenameIn : contentMap.keySet()) {
      String filename = filenameIn.replaceAll(" ", "");
      Element fileElement = createFileElement(filename);
      resourceElement.appendChild(fileElement);
    }
    resourcesElement.appendChild(resourceElement);
    manifestElement.appendChild(resourcesElement);
    return document;
  }

  private void getAttachments() {
    try {
      AssessmentService assessmentService = new AssessmentService();
      AssessmentFacade assessment = assessmentService.getAssessment(assessmentId);
      AssessmentData assessmentData = (AssessmentData) assessment.getData();
      byte[] content = null;
      // Assessment attachment
      Set<AssessmentAttachmentIfc> assessmentAttachmentSet =
          assessmentData.getAssessmentAttachmentSet();
      for (AssessmentAttachmentIfc assessmentAttachment : assessmentAttachmentSet) {
        String resourceId = assessmentAttachment.getResourceId();
        content = contentHostingService.getResource(resourceId).getContent();
        contentMap.put(resourceId.replace(" ", ""), content);
      }
      // Section attachment
      Set<SectionFacade> sectionSet = assessment.getSectionSet();
      for (SectionFacade sectionFacade : sectionSet) {
        SectionDataIfc sectionData = sectionFacade.getData();
        Set<SectionAttachmentIfc> sectionAttachmentSet = sectionData.getSectionAttachmentSet();
        for (SectionAttachmentIfc sectionAttachment : sectionAttachmentSet) {
          String resourceId = sectionAttachment.getResourceId();
          content = contentHostingService.getResource(resourceId).getContent();
          contentMap.put(resourceId.replace(" ", ""), content);
        }
        Set<ItemDataIfc> itemSet = sectionData.getItemSet();
        for (ItemDataIfc itemData : itemSet) {
          Set<ItemAttachmentIfc> itemAttachmentSet = itemData.getItemAttachmentSet();
          for (ItemAttachmentIfc itemAttachment : itemAttachmentSet) {
            String resourceId = itemAttachment.getResourceId();
            content = contentHostingService.getResource(resourceId).getContent();
            contentMap.put(resourceId.replace(" ", ""), content);
          }
        }
      }
    } catch (PermissionException e) {
      log.error(e.getMessage());
    } catch (IdUnusedException e) {
      log.error(e.getMessage());
    } catch (TypeException e) {
      log.error(e.getMessage());
    } catch (ServerOverloadException e) {
      log.error(e.getMessage());
    }
  }

  private void getFCKAttachments() {
    AssessmentService assessmentService = new AssessmentService();
    AssessmentFacade assessment = assessmentService.getAssessment(assessmentId);
    // Assessment FCK attachment
    AssessmentData assessmentData = (AssessmentData) assessment.getData();
    processDescription(assessmentData.getDescription());
    processDescription(assessmentData.getAssessmentAccessControl().getSubmissionMessage());
    // Section FCK attachment
    Set<SectionFacade> sectionSet = assessment.getSectionSet();
    for (SectionFacade section : sectionSet) {
      SectionDataIfc sectionData = section.getData();
      processDescription(sectionData.getDescription());
      Set<ItemDataIfc> itemSet = sectionData.getItemSet();
      for (ItemDataIfc itemData : itemSet) {
        // Question Text
        if (itemData.getTypeId().equals(TypeIfc.MATCHING)
            || itemData.getTypeId().equals(TypeIfc.CALCULATED_QUESTION)) {
          processDescription(itemData.getInstruction());
        }
        Set<ItemTextIfc> itemTextSet = itemData.getItemTextSet();
        for (ItemTextIfc itemText : itemTextSet) {
          processDescription(itemText.getText());
          // Answer
          Set<AnswerIfc> answerSet = itemText.getAnswerSet();
          for (AnswerIfc answer : answerSet) {
            processDescription(answer.getText());
            // Answer Feedback
            Set<AnswerFeedbackIfc> answerFeedbackSet = answer.getAnswerFeedbackSet();
            for (AnswerFeedbackIfc answerFeedback : answerFeedbackSet) {
              processDescription(answerFeedback.getText());
            }
          }
        }

        // Feedback
        Set<ItemFeedbackIfc> itemFeedbackSet = itemData.getItemFeedbackSet();
        for (ItemFeedbackIfc itemFeedback : itemFeedbackSet) {
          processDescription(itemFeedback.getText());
        }
      }
    }
  }

  private void processDescription(String description) {
    final String referenceRoot = ContentHostingService.REFERENCE_ROOT;
    // Hardcode here for now because I cannot find the API to get them
    // Also, it is hardcoded in BaseContentService.java
    String siteCollection = "/group/";
    String userCollection = "/user/";
    String attachment = "/attachment/";
    User user = UserDirectoryService.getCurrentUser();
    String userId = user.getId();
    String eid = user.getEid();
    try {
      if (description != null
          && (description.indexOf("<img ") > -1
              || description.indexOf("<a ") > -1
              || description.indexOf("<a\n") > -1)) {
        byte[] content = null;
        int srcStartIndex = 0;
        int srcEndIndex = 0;
        String src = null;
        String resourceId = null;
        String eidResourceId = null;
        String[] stringSplitOnImg = description.split("<img ");
        for (String imgChunk : stringSplitOnImg) {
          String[] imgStringSplitOnAnchor = imgChunk.split("<a[\n|\\s]+?");
          for (String anchorChunk : imgStringSplitOnAnchor) {
            String accessString = ServerConfigurationService.getAccessPath() + referenceRoot;
            if (anchorChunk.indexOf(accessString) > -1) {
              String uriString;
              int offset = 5;
              srcStartIndex = anchorChunk.indexOf("src=\"");
              if (srcStartIndex == -1) {
                srcStartIndex = anchorChunk.indexOf("href=\"");
                offset++;
              }
              srcEndIndex = anchorChunk.indexOf("\"", srcStartIndex + offset);
              src = anchorChunk.substring(srcStartIndex + offset, srcEndIndex).replace(" ", "");
              try {
                // Ignore the protocol, domain, and port.
                URL thisUrl = new URL(src);
                uriString = thisUrl.getFile();
              } catch (Exception e) {
                // Maybe a relative path, pass along to see if it starts with /access
                uriString = src;
              }
              // With the domain protocol, domain, and port removed, all valid resources strings
              // should start with the accessString
              if (uriString.indexOf(accessString) == 0) {
                try {
                  uriString = URLDecoder.decode(uriString, "UTF-8");
                } catch (UnsupportedEncodingException e) {
                  log.error(e.getMessage());
                  e.printStackTrace();
                }
                if (uriString.indexOf(siteCollection) > -1) {
                  resourceId = uriString.replace(accessString, "");
                  content = contentHostingService.getResource(resourceId).getContent();
                  if (content != null) {
                    contentMap.put(resourceId, content);
                  }
                } else if (uriString.indexOf(userCollection) > -1) {
                  eidResourceId = uriString.replace(accessString, "");
                  resourceId = eidResourceId.replace(eid, userId);
                  content = contentHostingService.getResource(resourceId).getContent();
                  if (content != null) {
                    contentMap.put(eidResourceId, content);
                  }
                } else if (uriString.indexOf(attachment) > -1) {
                  resourceId = uriString.replace(accessString, "");
                  content = contentHostingService.getResource(resourceId).getContent();
                  if (content != null) {
                    contentMap.put(resourceId, content);
                  }
                } else {
                  log.error("Neither group nor user");
                }
                break;
              }
            }
          }
        }
      }
    } catch (PermissionException e) {
      log.error(e.getMessage());
    } catch (IdUnusedException e) {
      log.error(e.getMessage());
    } catch (TypeException e) {
      log.error(e.getMessage());
    } catch (ServerOverloadException e) {
      log.error(e.getMessage());
    }
  }

  public void setContentHostingService() {
    if (contentHostingService == null) {
      this.contentHostingService = AssessmentService.getContentHostingService();
    }
  }

  private Element createManifestElement() {
    Element manifest = createDefaultNSElement("manifest");
    manifest.setAttribute("identifier", "MANIFEST1");
    manifest.setAttribute("xmlns", DEFAULT_NAMESPACE_URI);
    manifest.setAttribute("xmlns:imsmd", IMSMD_NAMESPACE_URI);
    manifest.setAttribute("xmlns:xsi", "http://www.w3.org/2001/XMLSchema-instance");
    manifest.setAttribute(
        "xsi:schemaLocation",
        DEFAULT_NAMESPACE_URI
            + " "
            + DEFAULT_NAMESPACE_SCHEMA_LOCATION
            + " "
            + IMSMD_NAMESPACE_URI
            + " "
            + IMSMD_NAMESPACE_SCHEMA_LOCATION);

    return manifest;
  }

  public void appendLOMMetadataToElement(String title, Element parent) {
    // imsmd:lom
    Element imsmdLom = createLOMElement("lom");
    // imsmd:general
    Element imsmdGeneral = createLOMElement("general");
    // imsmd:identifier
    String identifier = Long.toHexString((new Date()).getTime());
    Element imsmdIdentifier = createLOMElementWithLangstring("identifier", identifier);
    imsmdGeneral.appendChild(imsmdIdentifier);
    // imsmd:title
    Element imsmdTitle = createLOMElementWithLangstring("title", title);
    imsmdGeneral.appendChild(imsmdTitle);
    imsmdLom.appendChild(imsmdGeneral);
    parent.appendChild(imsmdLom);
  }

  private Element createOrganizationsElement() {
    Element organizations = createDefaultNSElement("organizations");
    return organizations;
  }

  public Element createResourceElement() {
    Element resourceElement = createDefaultNSElement("resource");
    resourceElement.setAttributeNS(DEFAULT_NAMESPACE_URI, "identifier", "RESOURCE1");
    resourceElement.setAttributeNS(DEFAULT_NAMESPACE_URI, "type", "imsqti_xmlv1p1");
    resourceElement.setAttributeNS(DEFAULT_NAMESPACE_URI, "href", EXPORT_ASSESSMENT_XML);
    return resourceElement;
  }

  public Element createFileElement(String href) {
    Element fileElement = createDefaultNSElement("file");
    fileElement.setAttributeNS(DEFAULT_NAMESPACE_URI, "href", href);
    return fileElement;
  }

  private Element createDefaultNSElement(String elename) {
    return getDocument().createElementNS(DEFAULT_NAMESPACE_URI, elename);
  }

  private Element createLOMElement(String elename) {
    Element imsmdlom = getDocument().createElementNS(IMSMD_NAMESPACE_URI, elename);
    imsmdlom.setPrefix("imsmd");
    return imsmdlom;
  }

  private Element createLOMElementWithLangstring(String elementName, String text) {
    Element element = createLOMElement(elementName);
    // imsmd:langstring
    Element imsmdlangstring = createLOMElement("langstring");
    imsmdlangstring.setAttribute("xml:lang", "en-US");
    setNodeValue(imsmdlangstring, text);
    element.appendChild(imsmdlangstring);
    return element;
  }

  private void setNodeValue(Element parent, String data) {
    Text textNode = getDocument().createTextNode(data);
    parent.appendChild(textNode);
  }

  private Document getDocument() {
    if (document != null) return document;
    else document = XmlUtil.createDocument();
    return document;
  }
}
