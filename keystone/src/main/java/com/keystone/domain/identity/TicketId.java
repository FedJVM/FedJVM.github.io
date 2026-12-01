// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

public record TicketId(String value) {
    public TicketId {
        IdentifierFormat.requireWellFormed(value, "TicketId");
    }

    public static TicketId of(String value) {
        return new TicketId(value);
    }

    public static TicketId generate() {
        return new TicketId(IdentifierFormat.generate("ticket"));
    }

    @Override
    public String toString() {
        return value;
    }
}
