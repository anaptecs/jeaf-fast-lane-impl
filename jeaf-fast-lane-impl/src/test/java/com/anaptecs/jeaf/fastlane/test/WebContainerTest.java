/**
 * Copyright 2004 - 2021 anaptecs GmbH, Burgstr. 96, 72764 Reutlingen, Germany
 *
 * All rights reserved.
 */
package com.anaptecs.jeaf.fastlane.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.servlet.DispatcherType;

import com.anaptecs.jeaf.fastlane.annotations.ServletMapping;
import com.anaptecs.jeaf.fastlane.api.FastLane;
import com.anaptecs.jeaf.fastlane.impl.FastLaneMessages;
import com.anaptecs.jeaf.fastlane.impl.GracefulShutdownFilter;
import com.anaptecs.jeaf.fastlane.impl.HealthInfo;
import com.anaptecs.jeaf.fastlane.impl.HealthInfoState;
import com.anaptecs.jeaf.fastlane.impl.WebContainer;
import com.anaptecs.jeaf.fastlane.impl.WebContainer.Builder;
import com.anaptecs.jeaf.fastlane.impl.WebContainerState;
import com.anaptecs.jeaf.fastlane.impl.WebContainerStateInfo;
import com.anaptecs.jeaf.fastlane.impl.WebFilterInfo;
import com.anaptecs.jeaf.fastlane.impl.WebServletInfo;
import com.anaptecs.jeaf.fastlane.test.servlets.AllFilter;
import com.anaptecs.jeaf.fastlane.test.servlets.AsyncFilter;
import com.anaptecs.jeaf.fastlane.test.servlets.AsyncServlet;
import com.anaptecs.jeaf.fastlane.test.servlets.BlockingServlet;
import com.anaptecs.jeaf.fastlane.test.servlets.FilterWithoutAnnotation;
import com.anaptecs.jeaf.fastlane.test.servlets.LazyServlet;
import com.anaptecs.jeaf.fastlane.test.servlets.RESTTestServiceResource;
import com.anaptecs.jeaf.fastlane.test.servlets.ServletWithoutAnnotation;
import com.anaptecs.jeaf.fastlane.test.servlets.StandardServlet;
import com.anaptecs.jeaf.fastlane.test.servlets.TestServletFilter;
import com.anaptecs.jeaf.tools.api.Tools;
import com.anaptecs.jeaf.tools.api.collections.CollectionTools;
import com.anaptecs.jeaf.tools.api.performance.Stopwatch;
import com.anaptecs.jeaf.tools.api.performance.TimePrecision;
import com.anaptecs.jeaf.xfun.api.XFun;
import com.anaptecs.jeaf.xfun.api.config.ConfigurationReader;
import com.anaptecs.jeaf.xfun.api.errorhandling.JEAFSystemException;
import com.anaptecs.jeaf.xfun.api.info.OperatingSystem;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.junit.jupiter.api.Test;

public class WebContainerTest {
  @Test
  public void testWebContainerStatus( ) {
    assertEquals("FAILED", WebContainerState.FAILED.getName());
    assertEquals("RUNNING", WebContainerState.RUNNING.getName());
    assertEquals("STARTING", WebContainerState.STARTING.getName());
    assertEquals("STOPPED", WebContainerState.STOPPED.getName());
    assertEquals("STOPPING", WebContainerState.STOPPING.getName());
  }

  @Test
  public void testServlets( ) throws Exception {
    // Build web container
    Builder lBuilder = WebContainer.Builder.newBuilder();
    lBuilder.setName("Workload Container");
    lBuilder.setGracefulShutdownEnabled(false);
    lBuilder.setGracefulShutdownTimeout(0);
    lBuilder.setSendServerVersion(false);
    lBuilder.setSendXPoweredBy(false);
    WebContainer lWebContainer = lBuilder.build();

    // Check liveness and readiness probes.
    HealthInfo lLivenessState = lWebContainer.getLivenessState();
    assertEquals("Liveness-Probe", lLivenessState.getName());
    assertEquals(HealthInfoState.OUT_OF_SERVICE, lLivenessState.getStatus());
    HealthInfo lReadinessState = lWebContainer.getReadinessState();
    assertEquals("Readiness-Probe", lReadinessState.getName());
    assertEquals(HealthInfoState.OUT_OF_SERVICE, lReadinessState.getStatus());

    List<WebServletInfo> lServlets = lWebContainer.getServlets();
    assertEquals(0, lServlets.size());

    // Register servlets.
    lServlets = lWebContainer.addServlets(Arrays.asList(AsyncServlet.class, StandardServlet.class),
        Arrays.asList(StandardServlet.class.getAnnotation(ServletMapping.class)));

    // Test information about servlets that were added.
    assertEquals(2, lServlets.size());
    WebServletInfo lServletInfo = lServlets.get(0);
    assertEquals(AsyncServlet.class, lServletInfo.getServletClass());
    assertEquals("Async Test Servlet", lServletInfo.getDisplayName());
    assertEquals(true, lServletInfo.isAsyncSupported());
    assertEquals(1, lServletInfo.getLoadOnStartup());
    assertEquals("/async", CollectionTools.getCollectionTools().toString(lServletInfo.getURLPatterns(), ", "));
    assertEquals("value1", lServletInfo.getInitParams().get("key1"));
    assertEquals("value2", lServletInfo.getInitParams().get("key2"));
    assertEquals(2, lServletInfo.getInitParams().size());

    lServletInfo = lServlets.get(1);
    assertEquals(StandardServlet.class, lServletInfo.getServletClass());
    assertEquals("StandardServlet", lServletInfo.getDisplayName());
    assertEquals(false, lServletInfo.isAsyncSupported());
    assertEquals(1, lServletInfo.getLoadOnStartup());
    assertEquals("/standard/1, /standard/2, /standard/3, /standard/4",
        CollectionTools.getCollectionTools().toString(lServletInfo.getURLPatterns(), ", "));
    assertEquals(0, lServletInfo.getInitParams().size());

    // Test info about servlets request via getter.
    lServlets = lWebContainer.getServlets();
    assertEquals(2, lServlets.size());
    lServletInfo = lServlets.get(0);
    assertEquals(AsyncServlet.class, lServletInfo.getServletClass());
    assertEquals("Async Test Servlet", lServletInfo.getDisplayName());
    assertEquals(true, lServletInfo.isAsyncSupported());
    assertEquals(1, lServletInfo.getLoadOnStartup());
    assertEquals("/async", CollectionTools.getCollectionTools().toString(lServletInfo.getURLPatterns(), ", "));
    assertEquals("value1", lServletInfo.getInitParams().get("key1"));
    assertEquals("value2", lServletInfo.getInitParams().get("key2"));
    assertEquals(2, lServletInfo.getInitParams().size());

    lServletInfo = lServlets.get(1);
    assertEquals(StandardServlet.class, lServletInfo.getServletClass());
    assertEquals("StandardServlet", lServletInfo.getDisplayName());
    assertEquals(false, lServletInfo.isAsyncSupported());
    assertEquals(1, lServletInfo.getLoadOnStartup());
    assertEquals("/standard/1, /standard/2, /standard/3, /standard/4",
        CollectionTools.getCollectionTools().toString(lServletInfo.getURLPatterns(), ", "));
    assertEquals(0, lServletInfo.getInitParams().size());

    // Start Web Container
    lWebContainer.start();

    lLivenessState = lWebContainer.getLivenessState();
    assertEquals("Liveness-Probe", lLivenessState.getName());
    assertEquals(HealthInfoState.UP, lLivenessState.getStatus());
    lReadinessState = lWebContainer.getReadinessState();
    assertEquals("Readiness-Probe", lReadinessState.getName());
    assertEquals(HealthInfoState.UP, lReadinessState.getStatus());

    // Check request to async servlet
    Request lRequest = new Request.Builder().url("http://localhost:8090/async").get().build();
    OkHttpClient lClientBuilder = new OkHttpClient();
    OkHttpClient lHttpClient = lClientBuilder.newBuilder().build();
    Response lResponse = lHttpClient.newCall(lRequest).execute();
    assertEquals(200, lResponse.code());
    assertEquals("This is some heavy resource that will be served in an async way", lResponse.body().string());
    assertEquals(null, lResponse.header("X-Powered-By"));
    assertEquals(null, lResponse.header("Server"));
    assertEquals(null, lResponse.header("Set-Cookie"));

    // Check request to standard servlet
    lRequest = new Request.Builder().url("http://localhost:8090/standard/1").get().build();
    lHttpClient = lClientBuilder.newBuilder().build();
    lResponse = lHttpClient.newCall(lRequest).execute();
    assertEquals(200, lResponse.code());
    assertEquals("Standard Servlet using JEAF Fast Lane!", lResponse.body().string());
    assertEquals(null, lResponse.header("X-Powered-By"));
    assertEquals(null, lResponse.header("Server"));
    String lCookie = lResponse.header("Set-Cookie").split(";")[0];
    assertTrue(lCookie.startsWith("JSESSIONID="));

    lRequest = new Request.Builder().url("http://localhost:8090/standard/2").get().addHeader("Cookie", lCookie).build();
    lHttpClient = lClientBuilder.newBuilder().build();
    lResponse = lHttpClient.newCall(lRequest).execute();
    assertEquals(200, lResponse.code());
    assertEquals("Standard Servlet using JEAF Fast Lane!", lResponse.body().string());
    assertEquals(null, lResponse.header("X-Powered-By"));
    assertEquals(null, lResponse.header("Server"));
    assertEquals(null, lResponse.header("Cookie"));
    assertTrue(lCookie.contains(lResponse.header("X-Session-ID")));

    lRequest = new Request.Builder().url("http://localhost:8090/standard/3").get().build();
    lHttpClient = lClientBuilder.newBuilder().build();
    lResponse = lHttpClient.newCall(lRequest).execute();
    assertEquals(200, lResponse.code());
    assertEquals("Standard Servlet using JEAF Fast Lane!", lResponse.body().string());
    assertEquals(null, lResponse.header("X-Powered-By"));
    assertEquals(null, lResponse.header("Server"));

    lRequest = new Request.Builder().url("http://localhost:8090/standard/4").get().build();
    lHttpClient = lClientBuilder.newBuilder().build();
    lResponse = lHttpClient.newCall(lRequest).execute();
    assertEquals(200, lResponse.code());
    assertEquals("Standard Servlet using JEAF Fast Lane!", lResponse.body().string());
    assertEquals(null, lResponse.header("X-Powered-By"));
    assertEquals(null, lResponse.header("Server"));

    lWebContainer.stop();

    lLivenessState = lWebContainer.getLivenessState();
    assertEquals("Liveness-Probe", lLivenessState.getName());
    assertEquals(HealthInfoState.OUT_OF_SERVICE, lLivenessState.getStatus());
    lReadinessState = lWebContainer.getReadinessState();
    assertEquals("Readiness-Probe", lReadinessState.getName());
    assertEquals(HealthInfoState.OUT_OF_SERVICE, lReadinessState.getStatus());

    // Add only servlet but no additional servlet mapping
    lWebContainer = lBuilder.build();
    lServlets = lWebContainer.addServlets(Arrays.asList(AsyncServlet.class, ServletWithoutAnnotation.class), null);
    assertEquals(1, lServlets.size());
    lServletInfo = lServlets.get(0);
    assertEquals(AsyncServlet.class, lServletInfo.getServletClass());
    assertEquals("Async Test Servlet", lServletInfo.getDisplayName());
    assertEquals(true, lServletInfo.isAsyncSupported());
    assertEquals(1, lServletInfo.getLoadOnStartup());
    assertEquals("/async", CollectionTools.getCollectionTools().toString(lServletInfo.getURLPatterns(), ", "));
    assertEquals("value1", lServletInfo.getInitParams().get("key1"));
    assertEquals("value2", lServletInfo.getInitParams().get("key2"));
    assertEquals(2, lServletInfo.getInitParams().size());

  }

  @Test
  public void testRESTResources( ) throws Exception {
    ConfigurationReader lReader = new ConfigurationReader();
    List<Class<?>> lRESTResourceClasses = lReader.readClassesFromConfigFile(FastLane.REST_RESOURCE_CONFIG_PATH);

    // Build web container
    Builder lBuilder = WebContainer.Builder.newBuilder();
    lBuilder.setName("Workload Container");
    lBuilder.setGracefulShutdownEnabled(false);
    lBuilder.setGracefulShutdownTimeout(0);
    lBuilder.setSendServerVersion(false);
    lBuilder.setSendXPoweredBy(false);
    WebContainer lWebContainer = lBuilder.build();

    List<Class<?>> lRESTResources = lWebContainer.getRESTResources();
    assertEquals(0, lRESTResources.size());

    // Register servlets.
    lRESTResources = lWebContainer.addRESTResources("/rest/*", lRESTResourceClasses);
    assertEquals(RESTTestServiceResource.class, lRESTResources.get(0));
    assertEquals(1, lRESTResources.size());
    lWebContainer.start();

    lRESTResources = lWebContainer.getRESTResources();
    assertEquals(RESTTestServiceResource.class, lRESTResources.get(0));
    assertEquals(1, lRESTResources.size());

    // Check REST request
    Request lRequest = new Request.Builder().url("http://localhost:8090/rest/api").get().build();
    OkHttpClient lClientBuilder = new OkHttpClient();
    OkHttpClient lHttpClient = lClientBuilder.newBuilder().build();
    Response lResponse = lHttpClient.newCall(lRequest).execute();
    assertEquals(200, lResponse.code());
    assertEquals("Hello from JEAF Fast Lane!", lResponse.body().string());
    assertEquals(null, lResponse.header("X-Powered-By"));
    assertEquals(null, lResponse.header("Server"));

    lWebContainer.stop();
  }

  @Test
  public void testServletFilters( ) throws Exception {
    AllFilter.counter = 0;
    // Build web container
    Builder lBuilder = WebContainer.Builder.newBuilder();
    lBuilder.setName("Workload Container");
    lBuilder.setGracefulShutdownEnabled(false);
    lBuilder.setGracefulShutdownTimeout(0);
    lBuilder.setSendServerVersion(true);
    lBuilder.setSendXPoweredBy(true);
    WebContainer lWebContainer = lBuilder.build();

    List<WebFilterInfo> lFilters = lWebContainer.getFilters();
    assertEquals(0, lFilters.size());

    lWebContainer.addServlets(Arrays.asList(AsyncServlet.class, StandardServlet.class), null);

    // Add filters
    lFilters = lWebContainer.addFilters(
        Arrays.asList(TestServletFilter.class, AsyncFilter.class, FilterWithoutAnnotation.class, AllFilter.class));
    assertEquals(3, lFilters.size());

    // Test filter info of each created filter.
    WebFilterInfo lFilterInfo = lFilters.get(0);
    assertEquals(TestServletFilter.class, lFilterInfo.getFilterClass());
    assertEquals(EnumSet.of(DispatcherType.REQUEST), lFilterInfo.getDispatcherTypes());
    assertEquals("Simple Test Filter Display Name", lFilterInfo.getDisplayName());
    assertEquals("/standard/, /standard/1, /standard/2",
        CollectionTools.getCollectionTools().toString(lFilterInfo.getURLPatterns(), ", "));
    assertEquals(false, lFilterInfo.isAsyncSupported());
    assertEquals(2, lFilterInfo.getInitParams().size());
    assertEquals("value1", lFilterInfo.getInitParams().get("name1"));
    assertEquals("value2", lFilterInfo.getInitParams().get("name2"));

    // Test filter info of each created filter.
    lFilterInfo = lFilters.get(1);
    assertEquals(AsyncFilter.class, lFilterInfo.getFilterClass());
    assertEquals(EnumSet.of(DispatcherType.REQUEST, DispatcherType.ASYNC), lFilterInfo.getDispatcherTypes());
    assertEquals("AsyncFilter", lFilterInfo.getDisplayName());
    assertEquals("/async/*", CollectionTools.getCollectionTools().toString(lFilterInfo.getURLPatterns(), ", "));
    assertEquals(true, lFilterInfo.isAsyncSupported());
    assertEquals(0, lFilterInfo.getInitParams().size());

    // Test filter info of each created filter.
    lFilterInfo = lFilters.get(2);
    assertEquals(AllFilter.class, lFilterInfo.getFilterClass());
    assertEquals(EnumSet.of(DispatcherType.REQUEST), lFilterInfo.getDispatcherTypes());
    assertEquals("AllFilter", lFilterInfo.getDisplayName());
    assertEquals("/*", CollectionTools.getCollectionTools().toString(lFilterInfo.getURLPatterns(), ", "));
    assertEquals(true, lFilterInfo.isAsyncSupported());
    assertEquals(0, lFilterInfo.getInitParams().size());

    // Start web container and check request processing.
    lWebContainer.start();

    // Test filter info of all filters.
    lFilters = lWebContainer.getFilters();
    assertEquals(3, lFilters.size());
    lFilterInfo = lFilters.get(0);
    assertEquals(TestServletFilter.class, lFilterInfo.getFilterClass());
    assertEquals(EnumSet.of(DispatcherType.REQUEST), lFilterInfo.getDispatcherTypes());
    assertEquals("Simple Test Filter Display Name", lFilterInfo.getDisplayName());
    assertEquals("/standard/, /standard/1, /standard/2",
        CollectionTools.getCollectionTools().toString(lFilterInfo.getURLPatterns(), ", "));
    assertEquals(false, lFilterInfo.isAsyncSupported());
    assertEquals(2, lFilterInfo.getInitParams().size());
    assertEquals("value1", lFilterInfo.getInitParams().get("name1"));
    assertEquals("value2", lFilterInfo.getInitParams().get("name2"));

    // Test filter info of each created filter.
    lFilterInfo = lFilters.get(1);
    assertEquals(AsyncFilter.class, lFilterInfo.getFilterClass());
    assertEquals(EnumSet.of(DispatcherType.REQUEST, DispatcherType.ASYNC), lFilterInfo.getDispatcherTypes());
    assertEquals("AsyncFilter", lFilterInfo.getDisplayName());
    assertEquals("/async/*", CollectionTools.getCollectionTools().toString(lFilterInfo.getURLPatterns(), ", "));
    assertEquals(true, lFilterInfo.isAsyncSupported());
    assertEquals(0, lFilterInfo.getInitParams().size());

    // Test filter info of each created filter.
    lFilterInfo = lFilters.get(2);
    assertEquals(AllFilter.class, lFilterInfo.getFilterClass());
    assertEquals(EnumSet.of(DispatcherType.REQUEST), lFilterInfo.getDispatcherTypes());
    assertEquals("AllFilter", lFilterInfo.getDisplayName());
    assertEquals("/*", CollectionTools.getCollectionTools().toString(lFilterInfo.getURLPatterns(), ", "));
    assertEquals(true, lFilterInfo.isAsyncSupported());
    assertEquals(0, lFilterInfo.getInitParams().size());

    // Ensure the GracefulShutdownFilter is ignored.
    lFilters = lWebContainer.addFilters(Arrays.asList(GracefulShutdownFilter.class));
    assertEquals(0, lFilters.size());
    assertEquals(3, lWebContainer.getFilters().size());

    OkHttpClient lClientBuilder = new OkHttpClient();

    assertEquals(0, AsyncFilter.counter);
    assertEquals(0, TestServletFilter.counter);
    Request lRequest = new Request.Builder().url("http://localhost:8090/async").get().build();
    OkHttpClient lHttpClient = lClientBuilder.newBuilder().build();
    Response lResponse = lHttpClient.newCall(lRequest).execute();
    assertEquals(200, lResponse.code());
    assertEquals(1, AllFilter.counter);
    assertEquals(1, AsyncFilter.counter);
    assertEquals(0, TestServletFilter.counter);

    lRequest = new Request.Builder().url("http://localhost:8090/standard/1").get().build();
    lHttpClient = lClientBuilder.newBuilder().build();
    lResponse = lHttpClient.newCall(lRequest).execute();
    assertEquals(200, lResponse.code());
    assertEquals(2, AllFilter.counter);
    assertEquals(1, AsyncFilter.counter);
    assertEquals(1, TestServletFilter.counter);
    assertEquals("Jetty(9.4.51.v20230217)", lResponse.header("Server"));
    assertEquals("Jetty(9.4.51.v20230217)", lResponse.header("X-Powered-By"));

    lWebContainer.stop();
  }

  @Test
  public void testGracefulShutdown( ) throws Exception {
    // Build web container
    Builder lBuilder = WebContainer.Builder.newBuilder();
    lBuilder.setName("Workload Container");
    lBuilder.setGracefulShutdownEnabled(true);
    lBuilder.setGracefulShutdownTimeout(800);
    lBuilder.setSendServerVersion(true);
    lBuilder.setSendXPoweredBy(true);
    WebContainer lWebContainer = lBuilder.build();
    lWebContainer.addServlets(Arrays.asList(LazyServlet.class, StandardServlet.class), null);

    // Check web container status before it is started.
    WebContainerStateInfo lWebContainerStatus = lWebContainer.getState();
    assertEquals("Workload Container", lWebContainerStatus.getName());
    assertEquals("worker", lWebContainerStatus.getThreadPrefix());
    assertEquals(WebContainerState.STOPPED, lWebContainerStatus.getState());
    assertEquals(0, lWebContainerStatus.getThreadPoolSize());
    assertEquals(10, lWebContainerStatus.getMinThreads());
    assertEquals(50, lWebContainerStatus.getMaxThreads());
    assertEquals(100, lWebContainerStatus.getMaxQueueSize());
    assertEquals(0, lWebContainerStatus.getActiveRequests());
    assertEquals(0, lWebContainerStatus.getQueueSize());

    // Start web container.
    lWebContainer.start();

    // Check liveness and readiness probes.
    HealthInfo lLivenessState = lWebContainer.getLivenessState();
    assertEquals("Liveness-Probe", lLivenessState.getName());
    assertEquals(HealthInfoState.UP, lLivenessState.getStatus());
    HealthInfo lReadinessState = lWebContainer.getReadinessState();
    assertEquals("Readiness-Probe", lReadinessState.getName());
    assertEquals(HealthInfoState.UP, lReadinessState.getStatus());

    // Before we check the thread pool we need to give him some time to initialize
    Thread.sleep(25);

    // Check thread pool status again after container was started.
    lWebContainerStatus = lWebContainer.getState();
    assertEquals("Workload Container", lWebContainerStatus.getName());
    assertEquals("worker", lWebContainerStatus.getThreadPrefix());
    assertEquals(WebContainerState.RUNNING, lWebContainerStatus.getState());
    assertEquals(10, lWebContainerStatus.getThreadPoolSize());
    assertEquals(10, lWebContainerStatus.getMinThreads());
    assertEquals(50, lWebContainerStatus.getMaxThreads());
    assertEquals(0, lWebContainerStatus.getActiveRequests());
    assertEquals(0, lWebContainerStatus.getQueueSize());

    OkHttpClient lClientBuilder = new OkHttpClient();
    Request lRequest = new Request.Builder().url("http://localhost:8090/standard/1").get().build();
    OkHttpClient lHttpClient = lClientBuilder.newBuilder().build();

    Response lResponse = lHttpClient.newCall(lRequest).execute();
    assertEquals(200, lResponse.code());

    // Call lazy servlet from another thread so that we can proceed here.
    lRequest = new Request.Builder().url("http://localhost:8090/lazy").get().build();
    Call lCall = lHttpClient.newCall(lRequest);
    CallbackImpl lCallback = new CallbackImpl();
    lCall.enqueue(lCallback);

    // Wait a few milliseconds and the stop server
    Thread.sleep(25);

    // Check thread pool status while 1 request is being processed.
    lWebContainerStatus = lWebContainer.getState();
    assertEquals("Workload Container", lWebContainerStatus.getName());
    assertEquals("worker", lWebContainerStatus.getThreadPrefix());
    assertEquals(WebContainerState.RUNNING, lWebContainerStatus.getState());
    assertEquals(10, lWebContainerStatus.getThreadPoolSize());
    assertEquals(10, lWebContainerStatus.getMinThreads());
    assertEquals(50, lWebContainerStatus.getMaxThreads());

    assertEquals(1, lWebContainerStatus.getActiveRequests());
    assertEquals(1, lWebContainerStatus.getActiveRequests());
    assertEquals(100, lWebContainerStatus.getMaxQueueSize());
    assertEquals(0, lWebContainerStatus.getQueueSize());

    RunnableImpl lRunnable = new RunnableImpl();
    Thread lThread = new Thread(lRunnable);
    lThread.start();

    XFun.getTrace().info("Web Container is stopping.");
    lWebContainer.stop();
    lWebContainerStatus = lWebContainer.getState();
    assertEquals(0, lWebContainerStatus.getActiveRequests());
    XFun.getTrace().info("Web Container stopped.");

    // Check liveness and readiness probes.
    lLivenessState = lWebContainer.getLivenessState();
    assertEquals("Liveness-Probe", lLivenessState.getName());
    assertEquals(HealthInfoState.OUT_OF_SERVICE, lLivenessState.getStatus());
    lReadinessState = lWebContainer.getReadinessState();
    assertEquals("Readiness-Probe", lReadinessState.getName());
    assertEquals(HealthInfoState.OUT_OF_SERVICE, lReadinessState.getStatus());

    Thread.sleep(50);

    assertEquals("Server is shutting down. No further new requests will be accepted.", lRunnable.body);
    assertEquals(503, lRunnable.status);

    // Try to call web container that is in shutdown mode.
    assertFalse(lCallback.running, "Received no callback from http call. Server shutdown was not gracefull");
    assertEquals(200, lCallback.status);
    assertEquals("It took me some time to do nothing.", lCallback.body);
    assertTrue(lCallback.duration > LazyServlet.SLEEP);

    //
    // Test with blocking servlet
    //
    lWebContainer = lBuilder.build();

    lWebContainer.addServlets(Arrays.asList(LazyServlet.class, StandardServlet.class, BlockingServlet.class), null);
    lWebContainer.start();

    lRequest = new Request.Builder().url("http://localhost:8090/standard/1").get().build();

    lResponse = lHttpClient.newCall(lRequest).execute();
    assertEquals(200, lResponse.code());

    lRequest = new Request.Builder().url("http://localhost:8090/block").get().build();
    lCall = lHttpClient.newCall(lRequest);

    lCallback = new CallbackImpl();
    lCall.enqueue(lCallback);

    // Wait a few milliseconds and the stop server
    Thread.sleep(50);

    lRunnable = new RunnableImpl();
    lThread = new Thread(lRunnable);
    lThread.start();

    XFun.getTrace().info("Web Container is stopping.");
    lWebContainer.stop();
    XFun.getTrace().info("Web Container stopped.");

    assertEquals("Server is shutting down. No further new requests will be accepted.", lRunnable.body);
    assertEquals(503, lRunnable.status);

    // Check liveness and readiness probes.
    lLivenessState = lWebContainer.getLivenessState();
    assertEquals("Liveness-Probe", lLivenessState.getName());
    assertEquals(HealthInfoState.OUT_OF_SERVICE, lLivenessState.getStatus());
    lReadinessState = lWebContainer.getReadinessState();
    assertEquals("Readiness-Probe", lReadinessState.getName());
    assertEquals(HealthInfoState.OUT_OF_SERVICE, lReadinessState.getStatus());

    // Give server some time to close sockets. Be aware that behavior on windows and Linux is a little different. On
    // Linux when we stop the web container the sockets are also closed immediately. However on Windows it takes some
    // times depending on the request we are waiting for. That's why we have to add a small sleep in here.
    if (XFun.getInfoProvider().getOperatingSystem() == OperatingSystem.WINDOWS) {
      XFun.getTrace().info("Waiting until all connections are closed.");
      Thread.sleep(2000);
    }

    // Try to call web container that is in shutdown mode.
    assertEquals(0, lCallback.status);
    assertEquals(null, lCallback.body);
    assertFalse(lCallback.running);
    assertEquals(2, lCallback.successful);
  }

  @Test
  public void testWebContainerConfiguration( ) throws Exception {
    // Create custom web container.
    Builder lBuilder = Builder.newBuilder();
    lBuilder.setName("Workload Container");
    lBuilder.setContextPath("/test");
    lBuilder.setPort(8091);
    lBuilder.setGracefulShutdownEnabled(false);
    lBuilder.setGracefulShutdownTimeout(0);
    lBuilder.setHTTPIOIdleTimeout(999);
    lBuilder.setSendServerVersion(true);
    lBuilder.setSendXPoweredBy(true);
    lBuilder.setThreadPoolName("workload");
    lBuilder.setMinThreads(1);
    lBuilder.setMaxThreads(10);
    lBuilder.setThreadIdleTimeout(500);
    lBuilder.setInitialQueueSize(0);
    lBuilder.setMaxQueueSize(5);
    lBuilder.setQueueGrowSize(1);

    // Create web container
    WebContainer lWebContainer = lBuilder.build();

    // Check if web container was created as expected.
    assertEquals("Workload Container", lWebContainer.getName());
    WebContainerStateInfo lWebContainerStatus = lWebContainer.getState();
    assertEquals("workload", lWebContainerStatus.getThreadPrefix());
    assertEquals(-1, lWebContainerStatus.getActiveRequests());
    assertEquals(1, lWebContainerStatus.getMinThreads());
    assertEquals(10, lWebContainerStatus.getMaxThreads());
    assertEquals(0, lWebContainerStatus.getThreadPoolSize());
    assertEquals(5, lWebContainerStatus.getMaxQueueSize());
    assertEquals(0, lWebContainerStatus.getQueueSize());
    assertEquals(WebContainerState.STOPPED, lWebContainerStatus.getState());

    // Start and stop web container.
    lWebContainer.start();
    lWebContainerStatus = lWebContainer.getState();
    assertEquals(WebContainerState.RUNNING, lWebContainerStatus.getState());
    lWebContainer.stop();
    lWebContainerStatus = lWebContainer.getState();
    assertEquals(WebContainerState.STOPPED, lWebContainerStatus.getState());

    // Check queue configuration.
    lBuilder.setGracefulShutdownEnabled(true);
    lBuilder.setGracefulShutdownTimeout(250);
    lBuilder.setMaxQueueSize(10);
    lBuilder.setInitialQueueSize(20);
    lBuilder.setQueueGrowSize(50);

    XFun.getTrace().info("Create new Web container instance.");
    lWebContainer = lBuilder.build();
    lWebContainer.addServlets(Arrays.asList(BlockingServlet.class, StandardServlet.class), null);

    assertEquals("Workload Container", lWebContainer.getName());
    lWebContainerStatus = lWebContainer.getState();
    assertEquals("workload", lWebContainerStatus.getThreadPrefix());
    assertEquals(0, lWebContainerStatus.getActiveRequests());
    assertEquals(1, lWebContainerStatus.getMinThreads());
    assertEquals(10, lWebContainerStatus.getMaxThreads());
    assertEquals(0, lWebContainerStatus.getThreadPoolSize());
    assertEquals(20, lWebContainerStatus.getMaxQueueSize());
    assertEquals(0, lWebContainerStatus.getQueueSize());
    assertEquals(WebContainerState.STOPPED, lWebContainerStatus.getState());

    // Start and stop web container.
    lWebContainer.start();
    lWebContainerStatus = lWebContainer.getState();
    assertEquals(WebContainerState.RUNNING, lWebContainerStatus.getState());

    // Send lazy request so that shutdown is not too fast
    OkHttpClient lClientBuilder = new OkHttpClient();
    OkHttpClient lHttpClient = lClientBuilder.newBuilder().build();
    Request lRequest = new Request.Builder().url("http://localhost:8091/test/standard/1").get().build();
    Call lCall = lHttpClient.newCall(lRequest);
    Response lResponse = lCall.execute();
    assertEquals("Standard Servlet using JEAF Fast Lane!", lResponse.body().string());
    assertEquals(200, lResponse.code());

    // lStoppedSemaphore.acquire();
    // lStoppedSemaphore.release();
    lWebContainer.stop();
    lWebContainerStatus = lWebContainer.getState();
    assertEquals(WebContainerState.STOPPED, lWebContainerStatus.getState());

    // Try to start web container with invalid configuration.
    lBuilder.setInitialQueueSize(0);
    lBuilder.setMaxQueueSize(0);
    lWebContainer = lBuilder.build();
    try {
      lWebContainer.start();
      fail("Exception during startup expected.");
    }
    catch (JEAFSystemException e) {
      assertEquals(FastLaneMessages.WEB_CONTAINER_START_FAILED, e.getErrorCode());
      assertEquals("Workload Container", e.getMessageParameters()[0]);
      assertEquals(1, e.getMessageParameters().length);
      assertEquals(RejectedExecutionException.class, e.getCause().getClass());
      assertEquals(WebContainerState.FAILED, lWebContainer.getState().getState());
    }

    // try to stop container that failed to start
    lWebContainer.stop();
    lWebContainer.stop();
  }

  @Test
  public void testWebContainerJoin( ) throws InterruptedException {
    // Create and start web container.
    final WebContainer lWebContainer = Builder.newBuilder().build();
    lWebContainer.start();

    //
    final Semaphore lSemaphore = new Semaphore(1);
    lSemaphore.acquire();
    final AtomicBoolean lAtomicBoolean = new AtomicBoolean(false);

    Thread lThread = new Thread(new Runnable() {
      @Override
      public void run( ) {
        lWebContainer.join();
        lAtomicBoolean.getAndSet(true);
        lSemaphore.release();
      }
    });
    lThread.start();

    assertEquals(false, lAtomicBoolean.get());
    assertEquals(WebContainerState.RUNNING, lWebContainer.getState().getState());

    lWebContainer.stop();
    lSemaphore.tryAcquire(100, TimeUnit.MILLISECONDS);
    assertEquals(true, lAtomicBoolean.get());
  }

  @Test
  public void testAtomicIntegerPerformance( ) {
    Stopwatch lStopwatch =
        Tools.getPerformanceTools().createStopwatch("AtomicInteger Performance", TimePrecision.NANOS);
    GracefulShutdownFilter lFilter = new GracefulShutdownFilter();
    int lLoops = 100000000;
    lStopwatch.start(lLoops);
    for (int i = 0; i < lLoops; i++) {
      try {
        lFilter.incrementActiveRequestCounter();
      }
      finally {
        lFilter.decrementActiveRequestCounter();
      }
    }
    lStopwatch.stopAndTrace();
    assertEquals(0, lFilter.getActiveRequestCounter());
  }
}

class CallbackImpl implements Callback {
  boolean running = true;

  public int successful = 0;

  public int status;

  public String body;

  public long duration;

  @Override
  public void onResponse(Call pCall, Response pResponse) throws IOException {
    XFun.getTrace().info("Request completed.");
    running = false;
    successful = 1;
    status = pResponse.code();
    body = pResponse.body().string();
    duration = pResponse.receivedResponseAtMillis() - pResponse.sentRequestAtMillis();
  }

  @Override
  public void onFailure(Call pCall, IOException pException) {
    XFun.getTrace().info("Request failed.", pException);
    running = false;
    successful = 2;
  }
}

class RunnableImpl implements Runnable {

  int status;

  String body;

  @Override
  public void run( ) {
    try {
      try {
        Thread.sleep(50);
      }
      catch (InterruptedException e) {
        e.printStackTrace();
      }
      Request lRequest = new Request.Builder().url("http://localhost:8090/standard/1").get().build();
      OkHttpClient lClientBuilder = new OkHttpClient();
      OkHttpClient lHttpClient = lClientBuilder.newBuilder().build();
      lHttpClient = lClientBuilder.newBuilder().build();
      Response lResponse = lHttpClient.newCall(lRequest).execute();
      status = lResponse.code();
      body = lResponse.body().string();
    }
    catch (IOException e) {
      e.printStackTrace();
      fail(e.getMessage());
    }
  }
}
