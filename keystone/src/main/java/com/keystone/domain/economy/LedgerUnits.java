// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.economy;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.util.Objects;

public record LedgerUnits(long amount) implements Comparable<LedgerUnits> {
    public static final LedgerUnits ZERO = new LedgerUnits(0L);

    public LedgerUnits {
        long requested = amount;
        Constraints.require(requested >= 0L, RuleId.LEDGER_NON_NEGATIVE, () -> "negative currency is forbidden: " + requested);
    }

    public LedgerUnits add(LedgerUnits other) {
        return new LedgerUnits(Math.addExact(amount, Objects.requireNonNull(other, "other required").amount));
    }

    public LedgerUnits subtract(LedgerUnits other) {
        return new LedgerUnits(Math.subtractExact(amount, Objects.requireNonNull(other, "other required").amount));
    }

    public LedgerUnits multiplyByRate(double rate) {
        Constraints.requireUnitInterval(rate, RuleId.SCORE_RANGE, "rate");
        return new LedgerUnits(Math.round(amount * rate));
    }

    public boolean covers(LedgerUnits other) {
        return amount >= other.amount;
    }

    @Override
    public int compareTo(LedgerUnits other) {
        return Long.compare(amount, other.amount);
    }
}
