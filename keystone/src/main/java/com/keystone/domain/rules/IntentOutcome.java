// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.rules;

import java.util.Objects;

public sealed interface IntentOutcome<T> permits IntentOutcome.Accepted, IntentOutcome.Rejected {
    static <T> IntentOutcome<T> accepted(T result) {
        return new Accepted<>(result);
    }

    static <T> IntentOutcome<T> rejected(Rejection rejection) {
        return new Rejected<>(rejection);
    }

    record Accepted<T>(T result) implements IntentOutcome<T> {
        public Accepted {
            Objects.requireNonNull(result, "result required");
        }
    }

    record Rejected<T>(Rejection rejection) implements IntentOutcome<T> {
        public Rejected {
            Objects.requireNonNull(rejection, "rejection required");
        }
    }
}
