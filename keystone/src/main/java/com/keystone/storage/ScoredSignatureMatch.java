// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage;

public record ScoredSignatureMatch(BehaviorSignature signature, float cosineSimilarity) {}
