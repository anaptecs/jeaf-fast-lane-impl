/**
 * Copyright 2004 - 2021 anaptecs GmbH, Burgstr. 96, 72764 Reutlingen, Germany
 *
 * All rights reserved.
 */
package com.anaptecs.jeaf.fastlane.impl;

/**
 * Interface define the information about a web container that are accessible via JMX.
 */
public interface WebContainerMBean {
  int getActiveRequests( );

  int getCurrentThreadPoolSize( );

  int getMinThreads( );

  int getMaxThreads( );

  int getQueueSize( );

  int getMaxQueueSize( );
}
