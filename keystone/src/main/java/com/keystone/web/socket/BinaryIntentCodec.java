// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.socket;

import com.keystone.domain.arena.RawIntentFrame;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;

import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public final class BinaryIntentCodec {
    public static final byte INTENT_OPCODE = 0x01;
    private static final byte FIRES_WEAPON_FLAG = 0b01;
    private static final byte CLAIMS_TARGET_FLAG = 0b10;
    private static final int HEADER_BYTES = Byte.BYTES + Long.BYTES + 5 * Float.BYTES + Byte.BYTES;
    private static final int SHOT_BYTES = 3 * Float.BYTES + Short.BYTES;
    private static final int MAX_TARGET_ID_BYTES = 96;

    private BinaryIntentCodec() {}

    public static RawIntentFrame decode(ByteBuffer frame) {
        try {
            return switch (frame.get()) {
                case INTENT_OPCODE -> decodeIntent(frame);
                case byte unknownOpcode -> throw malformed("unknown opcode " + unknownOpcode);
            };
        } catch (BufferUnderflowException truncated) {
            throw malformed("frame is truncated");
        }
    }

    public static ByteBuffer encode(RawIntentFrame intent) {
        boolean firesWeapon = Boolean.TRUE.equals(intent.firesWeapon());
        byte[] targetBytes = intent.targetPlayerId() == null ? new byte[0] : intent.targetPlayerId().getBytes(StandardCharsets.UTF_8);
        ByteBuffer buffer = ByteBuffer.allocate(HEADER_BYTES + (firesWeapon ? SHOT_BYTES + targetBytes.length : 0));
        buffer.put(INTENT_OPCODE)
            .putLong(intent.clientViewTick())
            .putFloat(intent.dx()).putFloat(intent.dy()).putFloat(intent.dz())
            .putFloat(intent.aimYawDegrees()).putFloat(intent.aimPitchDegrees())
            .put(flagsOf(firesWeapon, targetBytes.length > 0));
        if (firesWeapon) {
            buffer.putFloat(intent.rayDirectionX()).putFloat(intent.rayDirectionY()).putFloat(intent.rayDirectionZ())
                .putShort((short) targetBytes.length)
                .put(targetBytes);
        }
        return buffer.flip();
    }

    private static RawIntentFrame decodeIntent(ByteBuffer frame) {
        long clientViewTick = frame.getLong();
        float dx = frame.getFloat();
        float dy = frame.getFloat();
        float dz = frame.getFloat();
        float aimYaw = frame.getFloat();
        float aimPitch = frame.getFloat();
        byte flags = frame.get();
        boolean firesWeapon = (flags & FIRES_WEAPON_FLAG) != 0;
        if (!firesWeapon) {
            return new RawIntentFrame(clientViewTick, dx, dy, dz, aimYaw, aimPitch, false, null, null, null, null);
        }
        float directionX = frame.getFloat();
        float directionY = frame.getFloat();
        float directionZ = frame.getFloat();
        String targetPlayerId = (flags & CLAIMS_TARGET_FLAG) != 0 ? readTargetId(frame) : null;
        return new RawIntentFrame(clientViewTick, dx, dy, dz, aimYaw, aimPitch, true, targetPlayerId, directionX, directionY, directionZ);
    }

    private static String readTargetId(ByteBuffer frame) {
        int length = frame.getShort();
        if (length <= 0 || length > MAX_TARGET_ID_BYTES) {
            throw malformed("target id length " + length + " is out of range");
        }
        byte[] targetBytes = new byte[length];
        frame.get(targetBytes);
        return new String(targetBytes, StandardCharsets.UTF_8);
    }

    private static byte flagsOf(boolean firesWeapon, boolean claimsTarget) {
        byte flags = firesWeapon ? FIRES_WEAPON_FLAG : 0;
        return claimsTarget ? (byte) (flags | CLAIMS_TARGET_FLAG) : flags;
    }

    private static ConstraintViolation malformed(String detail) {
        return new ConstraintViolation(RuleId.ENCODING_FORMAT, "binary intent frame: " + detail);
    }
}
