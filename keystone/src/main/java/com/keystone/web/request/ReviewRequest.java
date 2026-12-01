// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.request;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

public record ReviewRequest(String note) {
    public static final int MAX_NOTE_LENGTH = 2_000;

    public String liftNote() {
        Constraints.requirePresent(note, "note");
        Constraints.require(!note.isBlank() && note.length() <= MAX_NOTE_LENGTH, RuleId.REQUIRED_FIELD,
            () -> "note must be 1-" + MAX_NOTE_LENGTH + " characters");
        return note;
    }
}
