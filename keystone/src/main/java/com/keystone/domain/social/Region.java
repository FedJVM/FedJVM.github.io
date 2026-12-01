// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.social;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.util.regex.Pattern;

public record Region(String code) {
    private static final Pattern REGION_CODE = Pattern.compile("[a-z]{2}-[a-z]{2,12}-\\d{1,2}");

    public Region {
        Constraints.requirePresent(code, "region");
        String candidate = code;
        Constraints.require(REGION_CODE.matcher(candidate).matches(), RuleId.REGION_FORMAT,
            () -> "region must look like ap-south-1");
    }

    @Override
    public String toString() {
        return code;
    }
}
