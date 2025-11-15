/**
 * Copyright 2004 - 2021 anaptecs GmbH, Burgstr. 96, 72764 Reutlingen, Germany
 *
 * All rights reserved.
 */
package com.anaptecs.jeaf.fastlane.impl;

public enum WebContainerState {

  STOPPED("STOPPED"), STARTING("STARTING"), RUNNING("RUNNING"), STOPPING("STOPPING"), FAILED("FAILED");

  private final String name;

  private WebContainerState( String pName ) {
    name = pName;
  }

  public String getName( ) {
    return name;
  }
}
