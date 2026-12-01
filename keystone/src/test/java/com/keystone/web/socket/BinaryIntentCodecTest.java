// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.socket;

import com.keystone.domain.arena.RawIntentFrame;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BinaryIntentCodecTest {
    @Test
    void framesRoundTripAndMalformedFramesAreTypedRejections() {
        RawIntentFrame move = new RawIntentFrame(7L, 1.5f, 0f, -2f, 45f, -10f, false, null, null, null, null);
        assertEquals(move, BinaryIntentCodec.decode(BinaryIntentCodec.encode(move)));
        RawIntentFrame shot = new RawIntentFrame(9L, 0f, 0f, 0f, 0f, 0f, true, "player-42", 1f, 0f, 0f);
        assertEquals(shot, BinaryIntentCodec.decode(BinaryIntentCodec.encode(shot)));

        ConstraintViolation unknownOpcode = assertThrows(ConstraintViolation.class,
            () -> BinaryIntentCodec.decode(ByteBuffer.wrap(new byte[]{0x7f})));
        assertEquals(RuleId.ENCODING_FORMAT, unknownOpcode.rule());
        ByteBuffer truncated = BinaryIntentCodec.encode(shot);
        truncated.limit(truncated.limit() - 4);
        assertEquals(RuleId.ENCODING_FORMAT, assertThrows(ConstraintViolation.class, () -> BinaryIntentCodec.decode(truncated)).rule());
    }
}
