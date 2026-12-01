// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor;

import com.keystone.domain.capability.Actor;
import com.keystone.domain.capability.Capability;
import com.keystone.domain.mutation.DescribesState;
import com.keystone.domain.mutation.Mutator;
import com.keystone.domain.mutation.PendingTransition;
import com.keystone.domain.mutation.ResourceNotFound;
import com.keystone.domain.mutation.ResourceRef;
import com.keystone.domain.mutation.Transition;
import com.keystone.domain.mutation.TransitionRecord;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.Rejection;
import com.keystone.domain.rules.RejectionFact;
import com.keystone.domain.rules.RuleId;
import com.keystone.storage.EventBus;
import com.keystone.storage.TransitionLog;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

@Component
public class MutationGateway {
    private final TransitionLog transitionLog;
    private final EventBus eventBus;
    private final Clock clock;
    private final Map<ResourceRef, ReentrantLock> locksByResource = new ConcurrentHashMap<>();

    public MutationGateway(TransitionLog transitionLog, EventBus eventBus, Clock clock) {
        this.transitionLog = transitionLog;
        this.eventBus = eventBus;
        this.clock = clock;
    }

    public List<TransitionView> history(ResourceRef resource, int limit) {
        return transitionLog.findByResource(resource, limit).stream().map(TransitionView::of).toList();
    }

    public List<TransitionView> recentHistory(int limit) {
        return transitionLog.findRecent(limit).stream().map(TransitionView::of).toList();
    }

    public Instant now() {
        return clock.instant();
    }

    public <R, I, C extends Capability> Transition<R> mutate(
        ResourceAccess<R> access,
        String intentName,
        I validatedIntent,
        C capability,
        Mutator<R, I, C> mutator
    ) {
        return reportingRejections(access.ref(), capability, () -> withLock(access.ref(), () -> {
            R current = access.loader().get().orElseThrow(() -> new ResourceNotFound(access.ref()));
            R next = mutator.apply(current, validatedIntent, capability);
            access.saver().accept(next);
            return record(access.ref(), intentName, capability, Optional.of(current), next);
        }));
    }

    public <R, C extends Capability> Transition<R> create(
        ResourceAccess<R> access,
        String intentName,
        C capability,
        Supplier<R> factory
    ) {
        return reportingRejections(access.ref(), capability, () -> withLock(access.ref(), () -> {
            if (access.loader().get().isPresent()) {
                throw new ConstraintViolation(RuleId.RESOURCE_UNIQUE, access.ref() + " already exists");
            }
            R created = factory.get();
            access.saver().accept(created);
            return record(access.ref(), intentName, capability, Optional.empty(), created);
        }));
    }

    public <T> T withLock(ResourceRef resource, Supplier<T> work) {
        ReentrantLock lock = locksByResource.computeIfAbsent(resource, newResource -> new ReentrantLock());
        lock.lock();
        try {
            return work.get();
        } finally {
            lock.unlock();
        }
    }

    public <T> T reportingRejections(ResourceRef resource, Capability capability, Supplier<T> work) {
        try {
            return work.get();
        } catch (ConstraintViolation violation) {
            reportRejection(capability.actor(), resource, violation.toRejection());
            throw violation;
        }
    }

    public void reportRejection(Actor actor, ResourceRef resource, Rejection rejection) {
        eventBus.publish(EventTopics.REJECTIONS, new RejectionFact(actor, resource, rejection, clock.instant()));
    }

    public <R> Transition<R> record(ResourceRef resource, String intentName, Capability capability, Optional<R> before, R after) {
        Instant at = clock.instant();
        TransitionRecord logged = transitionLog.append(new PendingTransition(
            resource,
            intentName,
            capability.actor(),
            before.map(DescribesState::describe).orElse(TransitionRecord.NO_PRIOR_STATE),
            DescribesState.describe(after),
            at));
        return new Transition<>(resource, logged.version(), intentName, capability.actor(), before, after, at);
    }
}
