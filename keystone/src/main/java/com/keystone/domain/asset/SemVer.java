// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.asset;

import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.util.Comparator;
import java.util.regex.Pattern;

public record SemVer(int major, int minor, int patch) implements Comparable<SemVer> {
    private static final Comparator<SemVer> PRECEDENCE = Comparator
        .comparingInt(SemVer::major)
        .thenComparingInt(SemVer::minor)
        .thenComparingInt(SemVer::patch);
    private static final Pattern VERSION_TEXT = Pattern.compile("v?(\\d{1,9})\\.(\\d{1,9})\\.(\\d{1,9})");

    public SemVer {
        Constraints.require(major >= 0 && minor >= 0 && patch >= 0, RuleId.SEMVER_FORMAT,
            () -> "version components must be non-negative");
    }

    public static SemVer parse(String version) {
        var matcher = VERSION_TEXT.matcher(Constraints.requirePresent(version, "version"));
        if (!matcher.matches()) {
            throw new ConstraintViolation(RuleId.SEMVER_FORMAT, "version must look like 1.2.3");
        }
        return new SemVer(
            Integer.parseInt(matcher.group(1)),
            Integer.parseInt(matcher.group(2)),
            Integer.parseInt(matcher.group(3)));
    }

    public boolean isNewerThan(SemVer other) {
        return compareTo(other) > 0;
    }

    @Override
    public int compareTo(SemVer otherVersion) {
        return PRECEDENCE.compare(this, otherVersion);
    }

    @Override
    public String toString() {
        return major + "." + minor + "." + patch;
    }
}
