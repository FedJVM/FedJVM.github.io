// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

public record DeliveryId(String value) {
    public DeliveryId {
        IdentifierFormat.requireWellFormed(value, "DeliveryId");
    }

    public static DeliveryId of(String value) {
        return new DeliveryId(value);
    }

    public static DeliveryId generate() {
        return new DeliveryId(IdentifierFormat.generate("delivery"));
    }

    @Override
    public String toString() {
        return value;
    }
}
