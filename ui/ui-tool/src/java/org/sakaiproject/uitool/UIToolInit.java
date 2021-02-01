package org.sakaiproject.uitool;

import java.util.EnumSet;
import javax.servlet.DispatcherType;
import javax.servlet.ServletContext;
import javax.servlet.ServletException;
import javax.servlet.ServletRegistration;
import lombok.extern.slf4j.Slf4j;
import org.sakaiproject.util.RequestFilter;
import org.sakaiproject.util.SakaiContextLoaderListener;
import org.sakaiproject.util.ToolListener;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.FrameworkServlet;
import org.springframework.web.servlet.support.AbstractAnnotationConfigDispatcherServletInitializer;

@Slf4j
public class UIToolInit extends AbstractAnnotationConfigDispatcherServletInitializer {

  private String[] toolIds;

  @Override
  protected String[] getServletMappings() {
    return new String[] {"/", "/index"};
  }

  @Override
  protected Class<?>[] getRootConfigClasses() {
    return null;
  }

  @Override
  protected Class<?>[] getServletConfigClasses() {
    return new Class[] {UIToolConfig.class};
  }

  @Override
  protected void registerDispatcherServlet(ServletContext servletContext) {
    WebApplicationContext servletAppContext = createServletApplicationContext();
    FrameworkServlet dispatcherServlet = createDispatcherServlet(servletAppContext);
    dispatcherServlet.setContextInitializers(getServletApplicationContextInitializers());
    // Add a servlet for each defined tool
    for (String toolId : toolIds) {
      ServletRegistration.Dynamic registration =
          servletContext.addServlet(toolId, dispatcherServlet);
      registration.setLoadOnStartup(1);
      registration.addMapping(getServletMappings());
      registration.setAsyncSupported(isAsyncSupported());
    }
  }

  @Override
  public void onStartup(ServletContext servletContext) throws ServletException {

    // Get the list of defined tools from the registration file
    UIToolXMLUtils xmlUtils = new UIToolXMLUtils(servletContext);
    this.toolIds = xmlUtils.getTools();

    // Add the RequestFilter with mapping for all defined tools
    servletContext
        .addFilter("sakai.request", RequestFilter.class)
        .addMappingForServletNames(EnumSet.allOf(DispatcherType.class), false, toolIds);

    servletContext.setInitParameter(
        "contextClass", AnnotationConfigWebApplicationContext.class.getName());
    servletContext.setInitParameter("contextConfigLocation", UIToolConfig.class.getName());
    servletContext.addListener(ToolListener.class);
    servletContext.addListener(SakaiContextLoaderListener.class);

    super.onStartup(servletContext);
  }
}
