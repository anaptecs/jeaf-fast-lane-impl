/**
 * Copyright 2004 - 2021 anaptecs GmbH, Burgstr. 96, 72764 Reutlingen, Germany
 *
 * All rights reserved.
 */
package com.anaptecs.jeaf.fastlane.test.annotation;

import com.anaptecs.jeaf.fastlane.annotations.FastLaneConfig;
import com.anaptecs.jeaf.fastlane.annotations.ServletMapping;
import com.anaptecs.jeaf.fastlane.test.servlets.AsyncServlet;
import com.anaptecs.jeaf.fastlane.test.servlets.StandardServlet;

@FastLaneConfig(
    contextPath = "/jeaf",
    restPath = "/api/*",
    gracefulShutdown = false,
    gracefulShutdownTimeout = -1,
    stopServerOnError = false,
    traceUncaughtErrors = false,
    stopServerOnRuntimeException = true,
    traceUncaughtRuntimeExceptions = false,
    httpIOIdleTimeout = 1000,
    enableJMX = true,
    inputBufferSize = 123456,
    outputBufferSize = 987654,
    servletMappings = { @ServletMapping(servletClass = AsyncServlet.class, urlPatterns = { "/async/v1", "/async/v2" }),
      @ServletMapping(servletClass = StandardServlet.class, urlPatterns = { "/standard/v1" }) })
public interface CustomFastLaneConfig {

}
