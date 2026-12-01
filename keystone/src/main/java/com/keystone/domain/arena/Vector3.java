// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import com.keystone.domain.rules.Constraints;

public record Vector3(float x, float y, float z) {
    public static final Vector3 ZERO = new Vector3(0f, 0f, 0f);

    public Vector3 {
        Constraints.requireFinite(x, "x");
        Constraints.requireFinite(y, "y");
        Constraints.requireFinite(z, "z");
    }

    public Vector3 plus(Vector3 other) {
        return new Vector3(x + other.x, y + other.y, z + other.z);
    }

    public Vector3 minus(Vector3 other) {
        return new Vector3(x - other.x, y - other.y, z - other.z);
    }

    public Vector3 scaledBy(float factor) {
        return new Vector3(x * factor, y * factor, z * factor);
    }

    public float length() {
        return (float) Math.sqrt((double) x * x + (double) y * y + (double) z * z);
    }

    public float distanceTo(Vector3 other) {
        return minus(other).length();
    }
}
