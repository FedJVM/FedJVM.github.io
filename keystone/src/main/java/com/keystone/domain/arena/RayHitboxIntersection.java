// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import jdk.incubator.vector.FloatVector;
import jdk.incubator.vector.VectorMask;
import jdk.incubator.vector.VectorOperators;
import jdk.incubator.vector.VectorSpecies;

import java.util.Arrays;
import java.util.List;

public final class RayHitboxIntersection {
    public static final float MISS = Float.POSITIVE_INFINITY;

    private static final VectorSpecies<Float> SPECIES = FloatVector.SPECIES_PREFERRED;
    private static final float NEAR_ZERO_DIRECTION = 1e-6f;
    private static final float NEAR_ZERO_INVERSE_DIRECTION = 1e6f;

    private record HitboxColumns(
        float[] minX, float[] maxX,
        float[] minY, float[] maxY,
        float[] minZ, float[] maxZ
    ) {
        static HitboxColumns from(List<BoundingHitbox> boxes) {
            int count = boxes.size();
            HitboxColumns columns = new HitboxColumns(
                new float[count], new float[count],
                new float[count], new float[count],
                new float[count], new float[count]);
            for (int index = 0; index < count; index++) {
                BoundingHitbox box = boxes.get(index);
                columns.minX[index] = box.minX();
                columns.maxX[index] = box.maxX();
                columns.minY[index] = box.minY();
                columns.maxY[index] = box.maxY();
                columns.minZ[index] = box.minZ();
                columns.maxZ[index] = box.maxZ();
            }
            return columns;
        }
    }

    private RayHitboxIntersection() {}

    public static boolean intersects(RaycastVector ray, BoundingHitbox box) {
        return entryDistance(ray, box) != MISS;
    }

    public static float entryDistance(RaycastVector ray, BoundingHitbox box) {
        float inverseX = inverseDirection(ray.directionX());
        float inverseY = inverseDirection(ray.directionY());
        float inverseZ = inverseDirection(ray.directionZ());

        float distanceToMinX = (box.minX() - ray.originX()) * inverseX;
        float distanceToMaxX = (box.maxX() - ray.originX()) * inverseX;
        float distanceToMinY = (box.minY() - ray.originY()) * inverseY;
        float distanceToMaxY = (box.maxY() - ray.originY()) * inverseY;
        float distanceToMinZ = (box.minZ() - ray.originZ()) * inverseZ;
        float distanceToMaxZ = (box.maxZ() - ray.originZ()) * inverseZ;

        float entryDistance = Math.max(
            Math.max(Math.min(distanceToMinX, distanceToMaxX), Math.min(distanceToMinY, distanceToMaxY)),
            Math.min(distanceToMinZ, distanceToMaxZ));
        float exitDistance = Math.min(
            Math.min(Math.max(distanceToMinX, distanceToMaxX), Math.max(distanceToMinY, distanceToMaxY)),
            Math.max(distanceToMinZ, distanceToMaxZ));

        boolean isHit = exitDistance >= 0f && entryDistance <= exitDistance && entryDistance <= ray.maxDistanceUnits();
        return isHit ? Math.max(0f, entryDistance) : MISS;
    }

    public static float[] entryDistancesSimd(RaycastVector ray, List<BoundingHitbox> boxes) {
        int count = boxes.size();
        float[] distances = new float[count];
        Arrays.fill(distances, MISS);
        if (count == 0) {
            return distances;
        }

        HitboxColumns columns = HitboxColumns.from(boxes);
        float inverseX = inverseDirection(ray.directionX());
        float inverseY = inverseDirection(ray.directionY());
        float inverseZ = inverseDirection(ray.directionZ());

        int index = 0;
        int vectorizedBound = SPECIES.loopBound(count);
        for (; index < vectorizedBound; index += SPECIES.length()) {
            var distanceToMinX = FloatVector.fromArray(SPECIES, columns.minX(), index).sub(ray.originX()).mul(inverseX);
            var distanceToMaxX = FloatVector.fromArray(SPECIES, columns.maxX(), index).sub(ray.originX()).mul(inverseX);
            var distanceToMinY = FloatVector.fromArray(SPECIES, columns.minY(), index).sub(ray.originY()).mul(inverseY);
            var distanceToMaxY = FloatVector.fromArray(SPECIES, columns.maxY(), index).sub(ray.originY()).mul(inverseY);
            var distanceToMinZ = FloatVector.fromArray(SPECIES, columns.minZ(), index).sub(ray.originZ()).mul(inverseZ);
            var distanceToMaxZ = FloatVector.fromArray(SPECIES, columns.maxZ(), index).sub(ray.originZ()).mul(inverseZ);

            var entryDistance = distanceToMinX.min(distanceToMaxX)
                .max(distanceToMinY.min(distanceToMaxY))
                .max(distanceToMinZ.min(distanceToMaxZ));
            var exitDistance = distanceToMinX.max(distanceToMaxX)
                .min(distanceToMinY.max(distanceToMaxY))
                .min(distanceToMinZ.max(distanceToMaxZ));

            VectorMask<Float> hitMask = exitDistance.compare(VectorOperators.GE, 0f)
                .and(entryDistance.compare(VectorOperators.LE, exitDistance))
                .and(entryDistance.compare(VectorOperators.LE, ray.maxDistanceUnits()));

            entryDistance.max(0f)
                .blend(FloatVector.broadcast(SPECIES, MISS), hitMask.not())
                .intoArray(distances, index);
        }

        for (; index < count; index++) {
            distances[index] = entryDistance(ray, boxes.get(index));
        }
        return distances;
    }

    private static float inverseDirection(float directionComponent) {
        if (Math.abs(directionComponent) >= NEAR_ZERO_DIRECTION) {
            return 1.0f / directionComponent;
        }
        float sign = directionComponent == 0f ? 1f : directionComponent;
        return Math.copySign(NEAR_ZERO_INVERSE_DIRECTION, sign);
    }
}
