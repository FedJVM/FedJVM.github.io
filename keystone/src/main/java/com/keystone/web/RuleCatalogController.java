// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web;

import com.keystone.domain.rules.RuleId;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
public class RuleCatalogController {
    public record RuleView(String ruleId, String level, String description) {}

    @GetMapping("/api/v1/rules")
    public List<RuleView> rules() {
        return Arrays.stream(RuleId.values())
            .map(rule -> new RuleView(rule.name(), rule.level().name(), rule.description()))
            .toList();
    }
}
