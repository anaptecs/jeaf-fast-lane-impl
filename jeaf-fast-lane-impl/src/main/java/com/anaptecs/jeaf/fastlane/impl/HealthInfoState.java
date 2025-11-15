/**
 * Copyright 2004 - 2021 anaptecs GmbH, Burgstr. 96, 72764 Reutlingen, Germany
 *
 * All rights reserved.
 */
package com.anaptecs.jeaf.fastlane.impl;

import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;

public enum HealthInfoState {
  UP, OUT_OF_SERVICE;

  public Status asHTTPStatus( ) {
    Status lStatus;
    if (this == UP) {
      lStatus = Response.Status.OK;
    }
    else {
      lStatus = Response.Status.SERVICE_UNAVAILABLE;
    }
    return lStatus;
  }
}
