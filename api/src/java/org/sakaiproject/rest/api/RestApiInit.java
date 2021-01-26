package org.sakaiproject.rest.api;

import java.util.EnumSet;
import javax.servlet.DispatcherType;
import javax.servlet.ServletContext;
import javax.servlet.ServletException;
import org.sakaiproject.util.RequestFilter;
import org.sakaiproject.util.SakaiContextLoaderListener;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.support.AbstractAnnotationConfigDispatcherServletInitializer;

public class RestApiInit extends AbstractAnnotationConfigDispatcherServletInitializer {

  @Override
  protected String[] getServletMappings() {
    return new String[] {"/"};
  }

  @Override
  protected Class<?>[] getRootConfigClasses() {
    return null;
  }

  @Override
  protected Class<?>[] getServletConfigClasses() {
    return new Class[] {RestApiConfig.class};
  }

  @Override
  public void onStartup(ServletContext servletContext) throws ServletException {
    servletContext
        .addFilter("sakai.request", RequestFilter.class)
        .addMappingForServletNames(EnumSet.allOf(DispatcherType.class), false, getServletName());

    servletContext.setInitParameter(
        "contextClass", AnnotationConfigWebApplicationContext.class.getName());
    servletContext.setInitParameter("contextConfigLocation", RestApiConfig.class.getName());
    servletContext.addListener(SakaiContextLoaderListener.class);

    super.onStartup(servletContext);
  }
}
