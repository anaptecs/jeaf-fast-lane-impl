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
import javax.servlet.http.HttpSession;

import com.anaptecs.jeaf.fastlane.annotations.ServletMapping;

@WebServlet(asyncSupported = false, loadOnStartup = 1, urlPatterns = { "/standard/1", "/standard/2" })
@ServletMapping(servletClass = StandardServlet.class, urlPatterns = { "/standard/3", "/standard/4" })
public class StandardServlet extends HttpServlet {
  private static final long serialVersionUID = 1L;

  @Override
  protected void service( HttpServletRequest request, HttpServletResponse response ) throws IOException {
    HttpSession lSession = request.getSession(false);
    if (lSession == null) {
      request.getSession(true);
      try {
        Thread.sleep(25);
      }
      catch (InterruptedException e) {
      }
      response.getWriter().append("Standard Servlet using JEAF Fast Lane!");
    }
    else {
      response.addHeader("X-Session-ID", lSession.getId());
      response.getWriter().append("Standard Servlet using JEAF Fast Lane!");
    }
    response.setStatus(200);
  }
}