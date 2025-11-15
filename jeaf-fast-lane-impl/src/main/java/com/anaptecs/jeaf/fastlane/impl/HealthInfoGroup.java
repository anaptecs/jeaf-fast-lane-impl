/**
 * Copyright 2004 - 2021 anaptecs GmbH, Burgstr. 96, 72764 Reutlingen, Germany
 *
 * All rights reserved.
 */
package com.anaptecs.jeaf.fastlane.impl;

import java.util.List;

public class HealthInfoGroup extends HealthInfo {
  final String version;

  final List<HealthInfo> components;

  /**
   * @param pName
   * @param pStatus
   * @param pComponents
   */
  HealthInfoGroup( String pName, String pVersion, HealthInfoState pStatus, List<HealthInfo> pComponents ) {
    super(pName, pStatus);
    version = pVersion;
    components = pComponents;
  }

  public String getVersion( ) {
    return version;
  }

  public List<HealthInfo> getComponents( ) {
    return components;
  }
}
