// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web;

import com.keystone.governor.asset.ReleaseView;

import java.util.List;
import java.util.Map;

public record AdoptionView(ReleaseView release, List<String> partnersOnThisVersion, Map<String, String> partnerSyncedVersions) {}
