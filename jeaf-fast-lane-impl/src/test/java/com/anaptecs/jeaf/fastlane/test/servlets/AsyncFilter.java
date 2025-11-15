/**
 * Copyright 2004 - 2021 anaptecs GmbH, Burgstr. 96, 72764 Reutlingen, Germany
 *
 * All rights reserved.
 */
package com.anaptecs.jeaf.fastlane.test.servlets;

import java.io.IOException;

import javax.servlet.DispatcherType;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;

@WebFilter(
    asyncSupported = true,
    value = "/async/*",
    dispatcherTypes = { DispatcherType.REQUEST, DispatcherType.ASYNC })
public class AsyncFilter implements Filter {
  public static int counter = 0;

  @Override
  public void init( FilterConfig pFilterConfig ) throws ServletException {
  }

  @Override
  public void doFilter( ServletRequest pRequest, ServletResponse pResponse, FilterChain pChain )
    throws IOException, ServletException {

    counter++;
    pChain.doFilter(pRequest, pResponse);
  }

  @Override
  public void destroy( ) {
  }

}
