/**
 * Copyright 2004 - 2020 anaptecs GmbH, Burgstr. 96, 72764 Reutlingen, Germany
 *
 * All rights reserved.
 */
package com.anaptecs.jeaf.fastlane.test.servlets;

import java.io.IOException;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.anaptecs.jeaf.xfun.api.XFun;

@WebServlet(asyncSupported = false, loadOnStartup = 1, urlPatterns = { "/block" })
public class BlockingServlet extends HttpServlet {
  private static final long serialVersionUID = 1L;

  @Override
  protected void service( HttpServletRequest request, HttpServletResponse response ) throws IOException {
    try {
      XFun.getTrace().info("Received request.");
      Thread.sleep(1000);
    }
    catch (InterruptedException e) {
    }
    response.getWriter().append("Blocking Servlet using JEAF Fast Lane!");
    response.setStatus(200);
  }
}