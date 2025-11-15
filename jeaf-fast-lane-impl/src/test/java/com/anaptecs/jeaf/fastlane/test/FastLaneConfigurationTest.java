/**
 * Copyright 2004 - 2021 anaptecs GmbH, Burgstr. 96, 72764 Reutlingen, Germany
 *
 * All rights reserved.
 */
package com.anaptecs.jeaf.fastlane.test;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import com.anaptecs.jeaf.fastlane.annotations.FastLaneConfig;
import com.anaptecs.jeaf.fastlane.annotations.ServletMapping;
import com.anaptecs.jeaf.fastlane.impl.AnnotationBasedFastLaneConfigurationImpl;
import com.anaptecs.jeaf.fastlane.impl.FastLaneConfiguration;
import com.anaptecs.jeaf.fastlane.impl.FastLaneDefaultConfiguration;
import com.anaptecs.jeaf.fastlane.impl.YAMLFastLaneConfigurationImpl;
import com.anaptecs.jeaf.fastlane.test.annotation.CustomFastLaneConfig;
import com.anaptecs.jeaf.fastlane.test.annotation.InvalidFastLaneConfig;
import com.anaptecs.jeaf.fastlane.test.annotation.InvalidFastLaneConfig2;
import com.anaptecs.jeaf.fastlane.test.servlets.AsyncServlet;
import com.anaptecs.jeaf.fastlane.test.servlets.StandardServlet;

public class FastLaneConfigurationTest {
  @Test
  public void testDefaultConfiguration( ) {
    AnnotationBasedFastLaneConfigurationImpl lConfiguration = new AnnotationBasedFastLaneConfigurationImpl();
    assertEquals(FastLaneDefaultConfiguration.class, lConfiguration.getConfigurationClass());
    assertEquals(0, lConfiguration.getConfigurationErrors().size());
    assertEquals("/*", lConfiguration.getContextPath());
    assertEquals(8090, lConfiguration.getPort());
    assertEquals(true, lConfiguration.isDefaultConfigurationAvailable());
    assertEquals(true, lConfiguration.isRESTEnabled());
    assertEquals(true, lConfiguration.isWebServletsEnabled());
    assertEquals(10, lConfiguration.getMinThreads());
    assertEquals(50, lConfiguration.getMaxThreads());
    assertEquals(300000, lConfiguration.getThreadIdleTimeout());
    assertEquals(100, lConfiguration.getInitialQueueSize());
    assertEquals(0, lConfiguration.getMaxQueueSize());
    assertEquals(100, lConfiguration.getQueueGrowSize());
    assertEquals(8192, lConfiguration.getInputBufferSize());
    assertEquals(32768, lConfiguration.getOutputBufferSize());
    assertEquals("/rest/*", lConfiguration.getRESTPath());
    assertEquals(0, lConfiguration.getServletMappings().size());
    assertEquals(true, lConfiguration.isManagementInterfaceEnabled());
    assertEquals(1, lConfiguration.getMinManagementThreads());
    assertEquals(8, lConfiguration.getMaxManagementThreads());
    assertEquals(8091, lConfiguration.getManagementPort());
    assertEquals("/*", lConfiguration.getManagementPath());
    assertEquals(30000, lConfiguration.getHTTPIOIdleTimeout());
    assertEquals(false, lConfiguration.sendServerVersion());
    assertEquals(false, lConfiguration.sendXPoweredBy());
    assertEquals(true, lConfiguration.isGracefulShutdownEnabled());
    assertEquals(30000, lConfiguration.getGracefulShutdownTimeout());
    assertEquals(true, lConfiguration.stopServerOnError());
    assertEquals(true, lConfiguration.traceUncaughtErrors());
    assertEquals(false, lConfiguration.stopServerOnRuntimeException());
    assertEquals(true, lConfiguration.traceUncaughtRuntimeExceptions());
    assertEquals(false, lConfiguration.isJMXEnabled());
  }

  @Test
  public void testCustomConfiguration( ) {
    AnnotationBasedFastLaneConfigurationImpl lConfiguration =
        new AnnotationBasedFastLaneConfigurationImpl("CUSTOM_FAST_LANE_CONFIG", "META-INF", true);
    assertEquals(CustomFastLaneConfig.class, lConfiguration.getConfigurationClass());
    assertEquals(0, lConfiguration.getConfigurationErrors().size());
    assertEquals("/jeaf", lConfiguration.getContextPath());
    assertEquals(8090, lConfiguration.getPort());
    assertEquals(true, lConfiguration.isDefaultConfigurationAvailable());
    assertEquals(true, lConfiguration.isRESTEnabled());
    assertEquals(true, lConfiguration.isWebServletsEnabled());
    assertEquals(10, lConfiguration.getMinThreads());
    assertEquals(50, lConfiguration.getMaxThreads());
    assertEquals(300000, lConfiguration.getThreadIdleTimeout());
    assertEquals(100, lConfiguration.getInitialQueueSize());
    assertEquals(0, lConfiguration.getMaxQueueSize());
    assertEquals(100, lConfiguration.getQueueGrowSize());
    assertEquals(123456, lConfiguration.getInputBufferSize());
    assertEquals(987654, lConfiguration.getOutputBufferSize());
    assertEquals("/api/*", lConfiguration.getRESTPath());
    assertEquals(1000, lConfiguration.getHTTPIOIdleTimeout());
    List<ServletMapping> lServletMappings = lConfiguration.getServletMappings();
    assertEquals(2, lServletMappings.size());
    ServletMapping lServletMapping = lServletMappings.get(0);
    assertEquals(AsyncServlet.class, lServletMapping.servletClass());
    List<String> lURLs = Arrays.asList(lServletMapping.urlPatterns());
    assertEquals("/async/v1", lURLs.get(0));
    assertEquals("/async/v2", lURLs.get(1));
    assertEquals(2, lURLs.size());

    lServletMapping = lServletMappings.get(1);
    assertEquals(StandardServlet.class, lServletMapping.servletClass());
    lURLs = Arrays.asList(lServletMapping.urlPatterns());
    assertEquals("/standard/v1", lURLs.get(0));
    assertEquals(1, lURLs.size());

    assertEquals(true, lConfiguration.isManagementInterfaceEnabled());
    assertEquals(1, lConfiguration.getMinManagementThreads());
    assertEquals(8, lConfiguration.getMaxManagementThreads());
    assertEquals(8091, lConfiguration.getManagementPort());
    assertEquals("/*", lConfiguration.getManagementPath());
    assertEquals(false, lConfiguration.sendServerVersion());
    assertEquals(false, lConfiguration.sendXPoweredBy());
    assertEquals(false, lConfiguration.isGracefulShutdownEnabled());
    assertEquals(-1, lConfiguration.getGracefulShutdownTimeout());
    assertEquals(false, lConfiguration.stopServerOnError());
    assertEquals(false, lConfiguration.traceUncaughtErrors());
    assertEquals(true, lConfiguration.stopServerOnRuntimeException());
    assertEquals(false, lConfiguration.traceUncaughtRuntimeExceptions());
    assertEquals(true, lConfiguration.isJMXEnabled());

    FastLaneConfig lAnnotation = CustomFastLaneConfig.class.getAnnotation(FastLaneConfig.class);
    assertEquals(0, lConfiguration.checkCustomConfiguration(lAnnotation).size());

    lAnnotation = InvalidFastLaneConfig2.class.getAnnotation(FastLaneConfig.class);
    assertEquals(0, lConfiguration.checkCustomConfiguration(lAnnotation).size());

    // Test invalid configuration
    lAnnotation = InvalidFastLaneConfig.class.getAnnotation(FastLaneConfig.class);
    List<String> lErrors = lConfiguration.checkCustomConfiguration(lAnnotation);
    assertEquals(1, lErrors.size());
    assertEquals(
        "Workload and management web container must not use the same port. Currently both are configured to use port 8090",
        lErrors.get(0));
  }

  @Test
  public void testEmptyConfiguration( ) {
    FastLaneConfig lEmptyConfiguration = new AnnotationBasedFastLaneConfigurationImpl().getEmptyConfiguration();
    assertEquals(FastLaneConfig.class, lEmptyConfiguration.annotationType());
    assertEquals("/*", lEmptyConfiguration.contextPath());
    assertEquals(8090, lEmptyConfiguration.port());
    assertEquals(true, lEmptyConfiguration.enableREST());
    assertEquals(true, lEmptyConfiguration.enableWebServlets());
    assertEquals(10, lEmptyConfiguration.minThreads());
    assertEquals(50, lEmptyConfiguration.maxThreads());
    assertEquals(300000, lEmptyConfiguration.threadIdleTimeout());
    assertEquals(100, lEmptyConfiguration.initialQueueSize());
    assertEquals(0, lEmptyConfiguration.maxQueueSize());
    assertEquals(100, lEmptyConfiguration.queueGrowSize());
    assertEquals(8192, lEmptyConfiguration.inputBufferSize());
    assertEquals(32768, lEmptyConfiguration.outputBufferSize());
    assertEquals("/rest/*", lEmptyConfiguration.restPath());
    assertEquals(0, lEmptyConfiguration.servletMappings().length);
    assertEquals(true, lEmptyConfiguration.enableManagementInterface());
    assertEquals(1, lEmptyConfiguration.minManagementThreads());
    assertEquals(8, lEmptyConfiguration.maxManagementThreads());
    assertEquals(8091, lEmptyConfiguration.managementPort());
    assertEquals("/*", lEmptyConfiguration.managementPath());
    assertEquals(30000, lEmptyConfiguration.httpIOIdleTimeout());
    assertEquals(false, lEmptyConfiguration.sendServerVersion());
    assertEquals(false, lEmptyConfiguration.sendXPoweredBy());
    assertEquals(true, lEmptyConfiguration.gracefulShutdown());
    assertEquals(30000, lEmptyConfiguration.gracefulShutdownTimeout());
    assertEquals(true, lEmptyConfiguration.stopServerOnError());
    assertEquals(true, lEmptyConfiguration.traceUncaughtErrors());
    assertEquals(false, lEmptyConfiguration.stopServerOnRuntimeException());
    assertEquals(true, lEmptyConfiguration.traceUncaughtRuntimeExceptions());
    assertEquals(false, lEmptyConfiguration.enableJMX());
  }

  @Test
  public void testDefaultYAMLConfiguration( ) {
    FastLaneConfiguration lConfiguration = new YAMLFastLaneConfigurationImpl();
    assertEquals("/*", lConfiguration.getContextPath());
    assertEquals(8090, lConfiguration.getPort());
    assertEquals(true, lConfiguration.isRESTEnabled());
    assertEquals(true, lConfiguration.isWebServletsEnabled());
    assertEquals(10, lConfiguration.getMinThreads());
    assertEquals(50, lConfiguration.getMaxThreads());
    assertEquals(300000, lConfiguration.getThreadIdleTimeout());
    assertEquals(100, lConfiguration.getInitialQueueSize());
    assertEquals(0, lConfiguration.getMaxQueueSize());
    assertEquals(100, lConfiguration.getQueueGrowSize());
    assertEquals(8192, lConfiguration.getInputBufferSize());
    assertEquals(32768, lConfiguration.getOutputBufferSize());
    assertEquals("/rest/*", lConfiguration.getRESTPath());
    assertEquals(0, lConfiguration.getServletMappings().size());
    assertEquals(true, lConfiguration.isManagementInterfaceEnabled());
    assertEquals(1, lConfiguration.getMinManagementThreads());
    assertEquals(8, lConfiguration.getMaxManagementThreads());
    assertEquals(8091, lConfiguration.getManagementPort());
    assertEquals("/*", lConfiguration.getManagementPath());
    assertEquals(30000, lConfiguration.getHTTPIOIdleTimeout());
    assertEquals(false, lConfiguration.sendServerVersion());
    assertEquals(false, lConfiguration.sendXPoweredBy());
    assertEquals(true, lConfiguration.isGracefulShutdownEnabled());
    assertEquals(30000, lConfiguration.getGracefulShutdownTimeout());
    assertEquals(true, lConfiguration.stopServerOnError());
    assertEquals(true, lConfiguration.traceUncaughtErrors());
    assertEquals(false, lConfiguration.stopServerOnRuntimeException());
    assertEquals(true, lConfiguration.traceUncaughtRuntimeExceptions());
    assertEquals(false, lConfiguration.isJMXEnabled());
  }

  @Test
  public void testEmptyYAMLConfiguration( ) throws IOException {
    Yaml lYAML = new Yaml();
    FileInputStream lInputStream = new FileInputStream("src/test/resources/EmptyFastLaneConfiguration.yaml");
    YAMLFastLaneConfigurationImpl lConfiguration = lYAML.loadAs(lInputStream, YAMLFastLaneConfigurationImpl.class);
    assertEquals("/*", lConfiguration.getContextPath());
    assertEquals(8090, lConfiguration.getPort());
    assertEquals(true, lConfiguration.isRESTEnabled());
    assertEquals(true, lConfiguration.isWebServletsEnabled());
    assertEquals(10, lConfiguration.getMinThreads());
    assertEquals(50, lConfiguration.getMaxThreads());
    assertEquals(300000, lConfiguration.getThreadIdleTimeout());
    assertEquals(100, lConfiguration.getInitialQueueSize());
    assertEquals(0, lConfiguration.getMaxQueueSize());
    assertEquals(100, lConfiguration.getQueueGrowSize());
    assertEquals(8192, lConfiguration.getInputBufferSize());
    assertEquals(32768, lConfiguration.getOutputBufferSize());
    assertEquals("/rest/*", lConfiguration.getRESTPath());
    assertEquals(0, lConfiguration.getServletMappings().size());
    assertEquals(true, lConfiguration.isManagementInterfaceEnabled());
    assertEquals(1, lConfiguration.getMinManagementThreads());
    assertEquals(8, lConfiguration.getMaxManagementThreads());
    assertEquals(8091, lConfiguration.getManagementPort());
    assertEquals("/*", lConfiguration.getManagementPath());
    assertEquals(30000, lConfiguration.getHTTPIOIdleTimeout());
    assertEquals(false, lConfiguration.sendServerVersion());
    assertEquals(false, lConfiguration.sendXPoweredBy());
    assertEquals(true, lConfiguration.isGracefulShutdownEnabled());
    assertEquals(30000, lConfiguration.getGracefulShutdownTimeout());
    assertEquals(true, lConfiguration.stopServerOnError());
    assertEquals(true, lConfiguration.traceUncaughtErrors());
    assertEquals(false, lConfiguration.stopServerOnRuntimeException());
    assertEquals(true, lConfiguration.traceUncaughtRuntimeExceptions());
    assertEquals(false, lConfiguration.isJMXEnabled());
  }

  @Test
  public void testCustomYAMLConfiguration( ) throws IOException {
    Yaml lYAML = new Yaml();
    FileInputStream lInputStream = new FileInputStream("src/test/resources/CustomFastLaneConfiguration.yaml");
    YAMLFastLaneConfigurationImpl lConfiguration = lYAML.loadAs(lInputStream, YAMLFastLaneConfigurationImpl.class);
    assertEquals("/api/*", lConfiguration.getContextPath());
    assertEquals(8080, lConfiguration.getPort());
    assertEquals(false, lConfiguration.isRESTEnabled());
    assertEquals(false, lConfiguration.isWebServletsEnabled());
    assertEquals(13, lConfiguration.getMinThreads());
    assertEquals(27, lConfiguration.getMaxThreads());
    assertEquals(366999, lConfiguration.getThreadIdleTimeout());
    assertEquals(47, lConfiguration.getInitialQueueSize());
    assertEquals(4711, lConfiguration.getMaxQueueSize());
    assertEquals(11, lConfiguration.getQueueGrowSize());
    assertEquals(123456, lConfiguration.getInputBufferSize());
    assertEquals(987654, lConfiguration.getOutputBufferSize());
    assertEquals("/rest/v1/*", lConfiguration.getRESTPath());
    assertEquals(0, lConfiguration.getServletMappings().size());
    assertEquals(false, lConfiguration.isManagementInterfaceEnabled());
    assertEquals(17, lConfiguration.getMinManagementThreads());
    assertEquals(18, lConfiguration.getMaxManagementThreads());
    assertEquals(8099, lConfiguration.getManagementPort());
    assertEquals("/management/*", lConfiguration.getManagementPath());
    assertEquals(112233, lConfiguration.getHTTPIOIdleTimeout());
    assertEquals(true, lConfiguration.sendServerVersion());
    assertEquals(true, lConfiguration.sendXPoweredBy());
    assertEquals(false, lConfiguration.isGracefulShutdownEnabled());
    assertEquals(10000, lConfiguration.getGracefulShutdownTimeout());
    assertEquals(false, lConfiguration.stopServerOnError());
    assertEquals(false, lConfiguration.traceUncaughtErrors());
    assertEquals(true, lConfiguration.stopServerOnRuntimeException());
    assertEquals(false, lConfiguration.traceUncaughtRuntimeExceptions());
    assertEquals(true, lConfiguration.isJMXEnabled());
  }
}
