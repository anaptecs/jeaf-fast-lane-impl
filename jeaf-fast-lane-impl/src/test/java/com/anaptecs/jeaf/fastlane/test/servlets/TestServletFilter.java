/**
 * Copyright 2004 - 2021 anaptecs GmbH, Burgstr. 96, 72764 Reutlingen, Germany
 *
 * All rights reserved.
 */
package com.anaptecs.jeaf.fastlane.test.servlets;

import java.io.IOException;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.annotation.WebInitParam;

@WebFilter(
    asyncSupported = false,
    filterName = "Simple Test Filter",
    displayName = "Simple Test Filter Display Name",
    value = "/standard/",
    urlPatterns = { "/standard/1", "/standard/2" },
    servletNames = "Servlets are not supported as part of filter definition",
    initParams = { @WebInitParam(name = "name1", value = "value1"), @WebInitParam(name = "name2", value = "value2") })
public class TestServletFilter implements Filter {
  public static int counter = 0;

  public static FilterConfig filterConfig;

  @Override
  public void init( FilterConfig pFilterConfig ) throws ServletException {
    filterConfig = pFilterConfig;
  }

  @Override
  public void doFilter( ServletRequest pRequest, ServletResponse pResponse, FilterChain pChain )
    throws IOException, ServletException {

    counter++;
    pChain.doFilter(pRequest, pResponse);
  }

  @Override
  public void destroy( ) {
    // Nothing to do.
  }

}
