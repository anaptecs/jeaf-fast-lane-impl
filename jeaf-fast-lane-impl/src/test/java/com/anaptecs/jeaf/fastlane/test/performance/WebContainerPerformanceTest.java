/**
 * Copyright 2004 - 2021 anaptecs GmbH, Burgstr. 96, 72764 Reutlingen, Germany
 *
 * All rights reserved.
 */
package com.anaptecs.jeaf.fastlane.test.performance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.anaptecs.jeaf.fastlane.impl.WebContainer;
import com.anaptecs.jeaf.fastlane.impl.WebContainer.Builder;
import com.anaptecs.jeaf.fastlane.test.servlets.LazyServlet;
import com.anaptecs.jeaf.fastlane.test.servlets.StatelessServlet;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class WebContainerPerformanceTest {
  public static void main( String[] args ) throws Exception {
    try {
      Builder lBuilder = WebContainer.Builder.newBuilder();
      lBuilder.setGracefulShutdownEnabled(true);
      lBuilder.setSendServerVersion(true);
      lBuilder.setSendXPoweredBy(true);
      WebContainer lWebContainer = lBuilder.build();
      lWebContainer.addServlets(Arrays.asList(LazyServlet.class, StatelessServlet.class), null);
      lWebContainer.start();

      OkHttpClient lClientBuilder = new OkHttpClient();
      Request lRequest = new Request.Builder().url("http://localhost:8090/stateless").get().build();
      OkHttpClient lHttpClient = lClientBuilder.newBuilder().build();

      Response lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(200, lResponse.code());

      lRequest = new Request.Builder().url("http://localhost:8090/lazy").get().build();
      lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(200, lResponse.code());

      Logger.getLogger(OkHttpClient.class.getName()).setLevel(Level.FINE);
      lWebContainer.join();

    }
    catch (Exception e) {
      e.printStackTrace();
    }
  }
}
