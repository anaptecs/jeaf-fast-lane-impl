/**
 * Copyright 2004 - 2021 anaptecs GmbH, Burgstr. 96, 72764 Reutlingen, Germany
 *
 * All rights reserved.
 */
package com.anaptecs.jeaf.fastlane.test.annotation;

import com.anaptecs.jeaf.fastlane.annotations.FastLaneConfig;

@FastLaneConfig(port = 9090, managementPort = 9090, enableManagementInterface = false)
public interface InvalidFastLaneConfig2 {
}
