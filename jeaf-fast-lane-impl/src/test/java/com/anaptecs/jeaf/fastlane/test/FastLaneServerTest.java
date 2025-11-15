/**
 * Copyright 2004 - 2021 anaptecs GmbH, Burgstr. 96, 72764 Reutlingen, Germany
 *
 * All rights reserved.
 */
package com.anaptecs.jeaf.fastlane.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.net.ConnectException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;

import javax.management.Attribute;
import javax.management.AttributeList;
import javax.management.JMException;
import javax.management.MBeanServer;
import javax.management.ObjectName;

import com.anaptecs.jeaf.core.api.ServiceObjectID;
import com.anaptecs.jeaf.fastlane.impl.AnnotationBasedFastLaneConfigurationImpl;
import com.anaptecs.jeaf.fastlane.impl.ErrorHandlerFilter;
import com.anaptecs.jeaf.fastlane.impl.FastLaneConfiguration;
import com.anaptecs.jeaf.fastlane.impl.FastLaneServer;
import com.anaptecs.jeaf.fastlane.impl.GracefulShutdownFilter;
import com.anaptecs.jeaf.fastlane.impl.ManagementFilter;
import com.anaptecs.jeaf.fastlane.impl.ManagementResource;
import com.anaptecs.jeaf.fastlane.impl.WebContainer;
import com.anaptecs.jeaf.fastlane.impl.WebContainerState;
import com.anaptecs.jeaf.fastlane.impl.WebContainerStateInfo;
import com.anaptecs.jeaf.fastlane.impl.WebFilterInfo;
import com.anaptecs.jeaf.fastlane.impl.WebServletInfo;
import com.anaptecs.jeaf.fastlane.test.servlets.AllFilter;
import com.anaptecs.jeaf.fastlane.test.servlets.AsyncFilter;
import com.anaptecs.jeaf.fastlane.test.servlets.AsyncServlet;
import com.anaptecs.jeaf.fastlane.test.servlets.BlockingServlet;
import com.anaptecs.jeaf.fastlane.test.servlets.LazyServlet;
import com.anaptecs.jeaf.fastlane.test.servlets.RESTTestServiceResource;
import com.anaptecs.jeaf.fastlane.test.servlets.StandardServlet;
import com.anaptecs.jeaf.fastlane.test.servlets.StatelessServlet;
import com.anaptecs.jeaf.fastlane.test.servlets.TestServletFilter;
import com.anaptecs.jeaf.fastlane.test.servlets.TroubleServlet;
import com.anaptecs.jeaf.json.api.JSONTools;
import com.anaptecs.jeaf.xfun.api.XFun;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.eclipse.jetty.util.ajax.JSON;
import org.junit.jupiter.api.Test;

public class FastLaneServerTest {
  @Test
  public void testDefaultFastLaneServer( ) throws IOException {
    FastLaneServer lServer = null;
    try {
      lServer = new FastLaneServer();
      assertEquals(WebContainerState.STOPPED, lServer.getState());
      WebContainer lManagementContainer = lServer.getManagementContainer();
      assertEquals("Management Container", lManagementContainer.getName());
      List<WebFilterInfo> lFilters = lManagementContainer.getFilters();
      assertEquals(GracefulShutdownFilter.class, lFilters.get(0).getFilterClass());
      assertEquals(ManagementFilter.class, lFilters.get(1).getFilterClass());
      assertEquals(2, lFilters.size());
      assertEquals(ManagementResource.class, lManagementContainer.getRESTResources().get(0));
      assertEquals(1, lManagementContainer.getRESTResources().size());
      assertEquals(0, lManagementContainer.getServlets().size());
      WebContainerStateInfo lStatus = lManagementContainer.getState();
      assertEquals(0, lStatus.getActiveRequests());
      assertEquals(1, lStatus.getMinThreads());
      assertEquals(8, lStatus.getMaxThreads());
      assertEquals(0, lStatus.getQueueSize());
      assertEquals(100, lStatus.getMaxQueueSize());
      assertEquals(0, lStatus.getThreadPoolSize());
      assertEquals("management", lStatus.getThreadPrefix());
      assertEquals(WebContainerState.STOPPED, lStatus.getState());

      // Check default configuration of workload container.
      WebContainer lWorkloadContainer = lServer.getWorkloadContainer();
      lFilters = lWorkloadContainer.getFilters();
      assertEquals(GracefulShutdownFilter.class, lFilters.get(0).getFilterClass());
      assertEquals(ErrorHandlerFilter.class, lFilters.get(1).getFilterClass());
      assertEquals(AllFilter.class, lFilters.get(2).getFilterClass());
      assertEquals(AsyncFilter.class, lFilters.get(3).getFilterClass());
      assertEquals(TestServletFilter.class, lFilters.get(4).getFilterClass());
      assertEquals(5, lFilters.size());

      lStatus = lWorkloadContainer.getState();
      assertEquals(WebContainerState.STOPPED, lStatus.getState());
      assertEquals(RESTTestServiceResource.class, lWorkloadContainer.getRESTResources().get(0));
      assertEquals(1, lWorkloadContainer.getRESTResources().size());
      List<WebServletInfo> lServlets = lWorkloadContainer.getServlets();
      assertEquals(AsyncServlet.class, lServlets.get(0).getServletClass());
      assertEquals(BlockingServlet.class, lServlets.get(1).getServletClass());
      assertEquals(LazyServlet.class, lServlets.get(2).getServletClass());
      assertEquals(StandardServlet.class, lServlets.get(3).getServletClass());
      assertEquals(StatelessServlet.class, lServlets.get(4).getServletClass());
      assertEquals(TroubleServlet.class, lServlets.get(5).getServletClass());
      assertEquals(6, lServlets.size());

      // Start server.
      lServer.start();
      assertEquals(WebContainerState.RUNNING, lServer.getState());

      // Check if management interface is available for requests.
      OkHttpClient lClientBuilder = new OkHttpClient();
      OkHttpClient lHttpClient = lClientBuilder.newBuilder().build();
      Request lRequest = new Request.Builder().url("http://localhost:8091/management/info").get().build();
      Response lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(200, lResponse.code());

      // Check if request to servlets in workload containers is also possible.
      lRequest = new Request.Builder().url("http://localhost:8090/stateless").get().build();
      lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(200, lResponse.code());
      assertEquals("Stateless Servlet using JEAF Fast Lane!", lResponse.body().string());

      lServer.shutdown(0);
      assertEquals(WebContainerState.STOPPED, lServer.getState());

      // Try to send request again after server was stopped.
      lRequest = new Request.Builder().url("http://localhost:8091/management/info").get().build();
      try {
        lHttpClient.newCall(lRequest).execute();
        fail("Exception expected as server is stpped.");
      }
      catch (ConnectException e) {
        // Nothing to do.
      }

      lRequest = new Request.Builder().url("http://localhost:8090/stateless").get().build();
      try {
        lHttpClient.newCall(lRequest).execute();
        fail("Exception expected as server is stpped.");
      }
      catch (ConnectException e) {
        // Nothing to do.
      }
      lServer = null;
    }
    finally {
      if (lServer != null) {
        lServer.shutdown(-1);
      }
    }
  }

  @Test
  public void testStartupExceptionHandling( ) {
    FastLaneServer lServer = null;
    try {
      // Start first server instance.
      lServer = new FastLaneServer();
      lServer.start();

      // Now also try to start second instance
      FastLaneServer lSecondServer = new FastLaneServer();
      int lExitCode = lSecondServer.startAndJoin();
      assertEquals(-1, lExitCode);
    }
    finally {
      if (lServer != null) {
        lServer.shutdown(-1);
      }
    }
  }

  @Test
  public void testStartJoinShutdown( ) throws InterruptedException, IOException {
    // Create server with default settings.
    FastLaneServer lServer = null;
    try {
      lServer = new FastLaneServer();
      final AtomicInteger lExitCode = new AtomicInteger(0);
      final Semaphore lSemaphore = new Semaphore(1);
      lSemaphore.acquire();

      // Start server in own thread.
      final FastLaneServer lFinalServer = lServer;
      Thread lStartThread = new Thread(new Runnable() {

        @Override
        public void run( ) {
          lExitCode.set(lFinalServer.startAndJoin());
          lSemaphore.release();
        }
      });

      // Give server some time to start.
      lStartThread.start();
      Thread.sleep(500);

      // Try to call server.
      OkHttpClient lClientBuilder = new OkHttpClient();
      OkHttpClient lHttpClient = lClientBuilder.newBuilder().build();
      Request lRequest = new Request.Builder().url("http://localhost:8090/stateless").get().build();
      Response lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(200, lResponse.code());
      assertEquals("Stateless Servlet using JEAF Fast Lane!", lResponse.body().string());

      // Request shutdown of server.
      lServer.requestShutdown(500, 4711);

      // There should still be enough time to execute a request.
      lRequest = new Request.Builder().url("http://localhost:8090/stateless").get().build();
      lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(200, lResponse.code());
      assertEquals("Stateless Servlet using JEAF Fast Lane!", lResponse.body().string());

      // Wait until server really stopped
      lSemaphore.acquire();
      assertEquals(4711, lExitCode.get());
      lServer = null;
    }
    finally {
      if (lServer != null) {
        lServer.shutdown(-1);
      }
    }
  }

  @Test
  public void testCustomConfiguration( ) throws InterruptedException, IOException {
    FastLaneServer lServer = null;
    try {
      FastLaneConfiguration lConfiguration =
          new AnnotationBasedFastLaneConfigurationImpl("WORKLOAD_ONLY_CONFIG", "META-INF", true);
      lServer = new FastLaneServer(lConfiguration);
      assertNull(lServer.getManagementContainer());

      final AtomicInteger lExitCode = new AtomicInteger(0);
      final Semaphore lSemaphore = new Semaphore(1);
      lSemaphore.acquire();

      // Start server in own thread.
      final FastLaneServer lFinalServer = lServer;
      Thread lStartThread = new Thread(new Runnable() {

        @Override
        public void run( ) {
          lExitCode.set(lFinalServer.startAndJoin());
          lSemaphore.release();
        }
      });

      // Give server some time to start.
      lStartThread.start();
      Thread.sleep(500);

      // Try to call server.
      OkHttpClient lClientBuilder = new OkHttpClient();
      OkHttpClient lHttpClient = lClientBuilder.newBuilder().build();
      Request lRequest = new Request.Builder().url("http://localhost:8090/stateless").get().build();
      Response lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(200, lResponse.code());
      assertEquals("Stateless Servlet using JEAF Fast Lane!", lResponse.body().string());

      // Request shutdown of server.
      lServer.requestShutdown(500, 4711);

      // Wait until server really stopped
      lSemaphore.acquire();
      assertEquals(4711, lExitCode.get());
      lServer = null;
    }
    finally {
      if (lServer != null) {
        lServer.shutdown(-1);
      }
    }
  }

  @Test()
  public void testExceptionHandler( ) throws IOException, InterruptedException {
    FastLaneServer lServer = null;
    try {
      lServer = new FastLaneServer();
      lServer.start();

      // Try to call server.
      OkHttpClient lClientBuilder = new OkHttpClient();
      OkHttpClient lHttpClient = lClientBuilder.newBuilder().build();
      Request lRequest = new Request.Builder().url("http://localhost:8090/trouble").get().build();
      Response lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(200, lResponse.code());
      assertEquals("No trouble today :-)", lResponse.body().string());

      // Now let's test behavior in case of runtime exceptions.
      TroubleServlet.runtimeException = true;
      lRequest = new Request.Builder().url("http://localhost:8090/trouble").get().build();
      lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(500, lResponse.code());

      // Now let's test behavior in case of error.
      TroubleServlet.runtimeException = false;
      TroubleServlet.error = true;
      lRequest = new Request.Builder().url("http://localhost:8090/trouble").get().build();
      lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(500, lResponse.code());

      lServer.join();

      // Wait until server is stopped.
      Thread.sleep(100);

      // Check if server is really stopped.
      assertEquals(WebContainerState.STOPPED, lServer.getState());

      // Test with customized configuration.
      FastLaneConfiguration lConfiguration =
          new AnnotationBasedFastLaneConfigurationImpl("CUSTOM_FAST_LANE_CONFIG", "META-INF", true);
      lServer = new FastLaneServer(lConfiguration);
      lServer.start();

      // Due to our configuration an error should not stop the server.
      TroubleServlet.runtimeException = false;
      TroubleServlet.error = true;
      lRequest = new Request.Builder().url("http://localhost:8090/jeaf/trouble").get().build();
      lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(500, lResponse.code());

      assertEquals(WebContainerState.RUNNING, lServer.getState());

      // But now a runtime exception should do this.
      TroubleServlet.runtimeException = true;
      TroubleServlet.error = false;
      lRequest = new Request.Builder().url("http://localhost:8090/jeaf/trouble").get().build();
      lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(500, lResponse.code());

      // Wait some time until server is really stopped.
      Thread.sleep(500);
      assertEquals(WebContainerState.STOPPED, lServer.getState());

      lServer = null;
    }
    finally {
      if (lServer != null) {
        lServer.shutdown(-1);
      }
    }
  }

  @Test
  public void testManagementInterface( ) throws IOException, InterruptedException {
    FastLaneServer lServer = null;
    try {
      // Start JEAF Fast Lane Server.
      lServer = new FastLaneServer();
      lServer.start();

      // Try to get status information about workload container
      OkHttpClient lClientBuilder = new OkHttpClient();
      OkHttpClient lHttpClient = lClientBuilder.newBuilder().build();
      Request lRequest = new Request.Builder().url("http://localhost:8091/management/workloadContainer").get().build();
      Response lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(200, lResponse.code());
      String lExpectedJSON =
          "{\"name\":\"Workload Container\",\"activeRequests\":0,\"threadPrefix\":\"worker\",\"threadPoolSize\":10,\"minThreads\":10,\"maxThreads\":50,\"maxQueueSize\":100,\"queueSize\":0,\"state\":\"RUNNING\"}";

      // Object lResult = JSON.parse(lResponse.body().string());
      assertEquals(lExpectedJSON, lResponse.body().string());

      // Try to get status information about management container
      lRequest = new Request.Builder().url("http://localhost:8091/management/managementContainer").get().build();
      lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(200, lResponse.code());

      @SuppressWarnings("unchecked")
      Map<String, Object> lResult = (Map<String, Object>) JSON.parse(lResponse.body().string());
      assertEquals("Management Container", lResult.get("name"));
      assertEquals(1L, lResult.get("activeRequests"));
      assertEquals("management", lResult.get("threadPrefix"));
      // Ignore current thread pool size as it varies depending on the OS
      assertEquals(1L, lResult.get("minThreads"));
      assertEquals(8L, lResult.get("maxThreads"));
      assertEquals(100L, lResult.get("maxQueueSize"));
      assertEquals(0L, lResult.get("queueSize"));
      assertEquals("RUNNING", lResult.get("state"));

      // Check liveness probe
      lRequest = new Request.Builder().url("http://localhost:8091/management/health/liveness").get().build();
      lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(200, lResponse.code());
      assertEquals("{\"name\":\"Liveness-Probe\",\"status\":\"UP\"}", lResponse.body().string());

      // Check readiness probe
      lRequest = new Request.Builder().url("http://localhost:8091/management/health/readiness").get().build();
      lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(200, lResponse.code());
      assertEquals("{\"name\":\"Readiness-Probe\",\"status\":\"UP\"}", lResponse.body().string());

      // Check health probe
      lRequest = new Request.Builder().url("http://localhost:8091/management/health").get().build();
      lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(200, lResponse.code());
      String lVersionString = XFun.getInfoProvider().getApplicationInfo().getVersion().getVersionString();
      assertEquals("{\"name\":\"JEAF Fast Lane Test\",\"status\":\"UP\",\"version\":\"" + lVersionString
          + "\",\"components\":[{\"name\":\"Liveness-Probe\",\"status\":\"UP\"},{\"name\":\"Readiness-Probe\",\"status\":\"UP\"}]}",
          lResponse.body().string());

      // Try to stop server via management interface.
      lRequest = new Request.Builder().url("http://localhost:8091/management/shutdown").delete().build();
      lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(204, lResponse.code());

      assertEquals(WebContainerState.STOPPING, lServer.getState());

      // Wait until server is really stopped.
      Thread.sleep(200);
      assertEquals(WebContainerState.STOPPED, lServer.getState());

      lServer = null;
    }
    finally {
      if (lServer != null) {
        lServer.shutdown(-1);
      }
    }
  }

  @Test
  public void testJMXIntegration( ) throws JMException {
    FastLaneServer lServer = null;
    try {
      FastLaneConfiguration lConfiguration =
          new AnnotationBasedFastLaneConfigurationImpl("JMX_FAST_LANE_CONFIG", "META-INF", true);
      assertEquals(false, lConfiguration.isManagementInterfaceEnabled());
      lServer = new FastLaneServer(lConfiguration);
      lServer.start();

      // General JXM objects.
      ObjectName lServerName = new ObjectName(FastLaneServer.SERVER_MBEAN_NAME);
      ObjectName lWorkloadContainerName = new ObjectName(FastLaneServer.WORKLOAD_CONTAINER_MBEAN_NAME);
      ObjectName lManagementContainerName = new ObjectName(FastLaneServer.MANAGEMENT_CONTAINER_MBEAN_NAME);
      String[] lAttributeName = new String[] { "ActiveRequests", "CurrentThreadPoolSize", "MaxQueueSize", "MaxThreads",
        "MinThreads", "QueueSize" };

      // Try to connect to MBeanServer.
      MBeanServer lMBeanServer = ManagementFactory.getPlatformMBeanServer();

      // Get state of JEAF Fast Lane server via JMX
      String lState = (String) lMBeanServer.getAttribute(lServerName, "ServerState");
      assertEquals(WebContainerState.RUNNING.getName(), lState);

      // Resolve and check state of workload container.
      AttributeList lAttributes = lMBeanServer.getAttributes(lWorkloadContainerName, lAttributeName);
      assertEquals(0, ((Attribute) lAttributes.get(0)).getValue());
      assertEquals(10, ((Attribute) lAttributes.get(1)).getValue());
      // assertEquals(2, ((Attribute) lAttributes.get(2)).getValue());
      assertEquals(50, ((Attribute) lAttributes.get(3)).getValue());
      assertEquals(10, ((Attribute) lAttributes.get(4)).getValue());
      assertEquals(0, ((Attribute) lAttributes.get(5)).getValue());

      // Try to resolve state of management container which should not be available as it is turned of in
      // configuration.
      try {
        lMBeanServer.getAttributes(lManagementContainerName, lAttributeName);
        fail("Information about management container must not be available.");
      }
      catch (JMException e) {
        // Nothing to do.
      }

      // Stop server
      lServer.shutdown(0);

      // Try JMX access in case that management interface is disabled.
      lConfiguration = new AnnotationBasedFastLaneConfigurationImpl("CUSTOM_FAST_LANE_CONFIG", "META-INF", true);
      assertEquals(true, lConfiguration.isManagementInterfaceEnabled());
      lServer = new FastLaneServer(lConfiguration);
      lServer.start();

      // Get state of JEAF Fast Lane server via JMX
      lState = (String) lMBeanServer.getAttribute(lServerName, "ServerState");
      assertEquals(WebContainerState.RUNNING.getName(), lState);

      // Resolve and check state of workload container.
      lAttributes = lMBeanServer.getAttributes(lWorkloadContainerName, lAttributeName);
      assertEquals(-1, ((Attribute) lAttributes.get(0)).getValue());
      assertEquals(10, ((Attribute) lAttributes.get(1)).getValue());
      // assertEquals(2, ((Attribute) lAttributes.get(2)).getValue());
      assertEquals(50, ((Attribute) lAttributes.get(3)).getValue());
      assertEquals(10, ((Attribute) lAttributes.get(4)).getValue());
      assertEquals(0, ((Attribute) lAttributes.get(5)).getValue());

      // Resolve and check state of management container.
      lAttributes = lMBeanServer.getAttributes(lManagementContainerName, lAttributeName);
      assertEquals(-1, ((Attribute) lAttributes.get(0)).getValue());
      // assertEquals(3, ((Attribute) lAttributes.get(1)).getValue());
      // assertEquals(2, ((Attribute) lAttributes.get(2)).getValue());
      assertEquals(8, ((Attribute) lAttributes.get(3)).getValue());
      assertEquals(1, ((Attribute) lAttributes.get(4)).getValue());
      assertEquals(0, ((Attribute) lAttributes.get(5)).getValue());

      // Stop server
      lServer.shutdown(0);

      // Test handling in case that a JMX exception causes trouble during startup.
      FastLaneServer lStoppedServer = lServer;
      lMBeanServer.registerMBean(lStoppedServer, lServerName);

      // Now try to start new server instance
      lServer = new FastLaneServer(lConfiguration);
      lServer.start();

      assertEquals(WebContainerState.STOPPED, lStoppedServer.getState());
      assertEquals(WebContainerState.RUNNING, lServer.getState());
      lState = (String) lMBeanServer.getAttribute(lServerName, "ServerState");
      assertEquals(WebContainerState.STOPPED.getName(), lState);

    }
    finally {
      if (lServer != null) {
        lServer.shutdown(-1);
      }
    }
  }

  @Test
  public void testJSONSerialization( ) throws Exception {
    FastLaneServer lServer = null;
    try {
      lServer = new FastLaneServer();
      assertEquals(WebContainerState.STOPPED, lServer.getState());
      WebContainer lManagementContainer = lServer.getManagementContainer();
      assertEquals("Management Container", lManagementContainer.getName());
      List<WebFilterInfo> lFilters = lManagementContainer.getFilters();
      assertEquals(GracefulShutdownFilter.class, lFilters.get(0).getFilterClass());
      assertEquals(ManagementFilter.class, lFilters.get(1).getFilterClass());
      assertEquals(2, lFilters.size());
      assertEquals(ManagementResource.class, lManagementContainer.getRESTResources().get(0));
      assertEquals(1, lManagementContainer.getRESTResources().size());
      assertEquals(0, lManagementContainer.getServlets().size());
      WebContainerStateInfo lStatus = lManagementContainer.getState();
      assertEquals(0, lStatus.getActiveRequests());
      assertEquals(1, lStatus.getMinThreads());
      assertEquals(8, lStatus.getMaxThreads());
      assertEquals(0, lStatus.getQueueSize());
      assertEquals(100, lStatus.getMaxQueueSize());
      assertEquals(0, lStatus.getThreadPoolSize());
      assertEquals("management", lStatus.getThreadPrefix());
      assertEquals(WebContainerState.STOPPED, lStatus.getState());

      // Check default configuration of workload container.
      WebContainer lWorkloadContainer = lServer.getWorkloadContainer();
      lFilters = lWorkloadContainer.getFilters();
      assertEquals(GracefulShutdownFilter.class, lFilters.get(0).getFilterClass());
      assertEquals(ErrorHandlerFilter.class, lFilters.get(1).getFilterClass());
      assertEquals(AllFilter.class, lFilters.get(2).getFilterClass());
      assertEquals(AsyncFilter.class, lFilters.get(3).getFilterClass());
      assertEquals(TestServletFilter.class, lFilters.get(4).getFilterClass());
      assertEquals(5, lFilters.size());

      lStatus = lWorkloadContainer.getState();
      assertEquals(WebContainerState.STOPPED, lStatus.getState());
      assertEquals(RESTTestServiceResource.class, lWorkloadContainer.getRESTResources().get(0));
      assertEquals(1, lWorkloadContainer.getRESTResources().size());
      List<WebServletInfo> lServlets = lWorkloadContainer.getServlets();
      assertEquals(AsyncServlet.class, lServlets.get(0).getServletClass());
      assertEquals(BlockingServlet.class, lServlets.get(1).getServletClass());
      assertEquals(LazyServlet.class, lServlets.get(2).getServletClass());
      assertEquals(StandardServlet.class, lServlets.get(3).getServletClass());
      assertEquals(StatelessServlet.class, lServlets.get(4).getServletClass());
      assertEquals(TroubleServlet.class, lServlets.get(5).getServletClass());
      assertEquals(6, lServlets.size());

      // Start server.
      lServer.start();

      // Check REST request
      Request lRequest = new Request.Builder().url("http://localhost:8090/rest/api/objectID").get().build();
      OkHttpClient lClientBuilder = new OkHttpClient();
      OkHttpClient lHttpClient = lClientBuilder.newBuilder().build();
      Response lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(200, lResponse.code());
      String lResponseString = lResponse.body().string();
      assertEquals("\"XYZ4711|5\"", lResponseString);
      JSONTools lTools = JSONTools.getJSONTools();
      ServiceObjectID lReadServiceObjectID = lTools.read(lResponseString, ServiceObjectID.class);
      assertEquals("XYZ4711", lReadServiceObjectID.getObjectID());
      assertEquals(5, lReadServiceObjectID.getVersionLabel());

      // Check serialization of objects with inheritance and IDs
      lRequest = new Request.Builder().url("http://localhost:8090/rest/api/partner").get().build();
      lResponse = lHttpClient.newCall(lRequest).execute();
      assertEquals(200, lResponse.code());
      lResponseString = lResponse.body().string();
      assertEquals(
          "[{\"objectType\":\"Person\",\"objectID\":9876,\"surname\":\"Duck\",\"firstName\":\"Donald\"},{\"objectType\":\"Company\",\"objectID\":123456,\"postalAddresses\":[{\"street\":\"Ricard-Huch-Str.\",\"houseNumber\":\"71\",\"city\":\"Reutlingen\",\"postalCode\":72760}],\"name\":\"anaptecs GmbH\"},{\"objectType\":\"Partner\",\"objectID\":4711},9876]",
          lResponseString);

      // Shutdown server again
      lServer.shutdown(0);
      assertEquals(WebContainerState.STOPPED, lServer.getState());
    }
    finally {
      if (lServer != null) {
        lServer.shutdown(-1);
      }
    }
  }
}
