/**
 * Copyright 2004 - 2021 anaptecs GmbH, Burgstr. 96, 72764 Reutlingen, Germany
 *
 * All rights reserved.
 */
package com.anaptecs.jeaf.fastlane.impl;

public class HealthInfo {
  private final String name;

  private final HealthInfoState status;

  public HealthInfo( String pName, HealthInfoState pStatus ) {
    super();
    name = pName;
    status = pStatus;
  }

  public String getName( ) {
    return name;
  }

  public HealthInfoState getStatus( ) {
    return status;
  }
}
