/**
 * Copyright 2004 - 2020 anaptecs GmbH, Burgstr. 96, 72764 Reutlingen, Germany
 *
 * All rights reserved.
 */
package com.anaptecs.jeaf.fastlane.test.servlets;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import javax.servlet.AsyncContext;
import javax.servlet.ServletOutputStream;
import javax.servlet.WriteListener;
import javax.servlet.annotation.WebInitParam;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(
    asyncSupported = true,
    value = "/async",
    loadOnStartup = 1,
    displayName = "Async Test Servlet",
    initParams = { @WebInitParam(name = "key1", value = "value1"), @WebInitParam(name = "key2", value = "value2") })
public class AsyncServlet extends HttpServlet {
  private static final long serialVersionUID = 1L;

  private static final String HEAVY_RESOURCE = "This is some heavy resource that will be served in an async way";

  @Override
  protected void service( HttpServletRequest request, HttpServletResponse response ) throws IOException {

    ByteBuffer content = ByteBuffer.wrap(HEAVY_RESOURCE.getBytes(StandardCharsets.UTF_8));

    AsyncContext async = request.startAsync();
    ServletOutputStream out = response.getOutputStream();
    out.setWriteListener(new WriteListener() {
      @Override
      public void onWritePossible( ) throws IOException {
        while (out.isReady()) {
          if (!content.hasRemaining()) {
            response.setStatus(200);
            async.complete();
            return;
          }
          out.write(content.get());
        }
      }

      @Override
      public void onError( Throwable t ) {
        getServletContext().log("Async Error", t);
        async.complete();
      }
    });
  }
}