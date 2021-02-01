package org.sakaiproject.uitool;

import java.io.File;
import java.util.ArrayList;
import javax.servlet.ServletContext;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

public class UIToolXMLUtils {

  private String[] toolIds;

  UIToolXMLUtils(ServletContext servletContext) {
    // Read the tool registration file
    File xmlFile = new File(servletContext.getRealPath("/") + "/tools/sakai.uitool.xml");
    DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
    DocumentBuilder dBuilder;
    Document doc;
    // Parse the document, Generate an empty array on failure
    try {
      dBuilder = dbFactory.newDocumentBuilder();
      doc = dBuilder.parse(xmlFile);
      doc.getDocumentElement().normalize();
    } catch (Exception e) {
      this.toolIds = new String[0];
      doc = null;
    }

    if (doc != null) {
      // Get all of the "tool" elements
      NodeList toolNodes = doc.getElementsByTagName("tool");
      ArrayList toolIdArray = new ArrayList();
      // Add all tool ids to an ArrayList
      for (int i = 0; i < toolNodes.getLength(); i++) {
        Node toolNode = toolNodes.item(i);
        if (toolNode.getNodeType() == Node.ELEMENT_NODE) {
          Element toolElement = (Element) toolNode;
          toolIdArray.add(toolElement.getAttribute("id"));
        }
      }
      // Convert to an array of Strings.
      this.toolIds = (String[]) toolIdArray.toArray(new String[toolIdArray.size()]);
    }
  }

  public String[] getTools() {
    return toolIds;
  }
}
