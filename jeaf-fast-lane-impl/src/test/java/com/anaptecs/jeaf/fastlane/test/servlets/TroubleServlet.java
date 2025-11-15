/**
 * Copyright 2004 - 2021 anaptecs GmbH, Burgstr. 96, 72764 Reutlingen, Germany
 *
 * All rights reserved.
 */
package com.anaptecs.jeaf.fastlane.test.servlets;

import java.io.IOException;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(asyncSupported = false, loadOnStartup = 1, urlPatterns = { "/trouble" })
public class TroubleServlet extends HttpServlet {
  public static boolean error = false;

  public static boolean runtimeException = false;

  private static final long serialVersionUID = 1L;

  @Override
  protected void service( HttpServletRequest request, HttpServletResponse response ) throws IOException {
    if (error == true) {
      throw new Error("Let's crash");
    }
    else if (runtimeException == true) {
      throw new RuntimeException("Let's rock");
    }
    else {
      response.getWriter().append("No trouble today :-)");
      response.setStatus(200);
    }
  }

}
