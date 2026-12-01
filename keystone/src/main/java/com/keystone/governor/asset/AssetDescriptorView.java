// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.asset;

public record AssetDescriptorView(String assetId, String slot, String downloadUrl, String integrity, long sizeBytes) {}
