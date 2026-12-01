// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.capability;

public sealed interface Capability
    permits PlayerCapability, PartnerCapability, DeveloperCapability, OperatorCapability, SystemCapability {
    Actor actor();
}
