/**
 * Copyright 2004 - 2021 anaptecs GmbH, Burgstr. 96, 72764 Reutlingen, Germany
 *
 * All rights reserved.
 */
package com.anaptecs.jeaf.fastlane.test.servlets;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.anaptecs.jeaf.xfun.api.XFun;

@WebServlet(value = "/lazy", loadOnStartup = 1)
public class LazyServlet extends HttpServlet {
  private static final long serialVersionUID = 1L;

  public static final int SLEEP = 100;

  @Override
  protected void service( HttpServletRequest pRequest, HttpServletResponse pResponse )
    throws ServletException, IOException {
    XFun.getTrace().info("Starting lazyness");
    System.out.println("I'm so lazy.");
    try {
      Thread.sleep(SLEEP);
    }
    catch (InterruptedException e) {
      // Nothing to do
      XFun.getTrace().info("Interrupted " + e.getMessage());
    }
    XFun.getTrace().info("Finished lazyness");
    pResponse.getWriter().append("It took me some time to do nothing.");
  }

}
