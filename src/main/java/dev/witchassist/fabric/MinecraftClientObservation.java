package dev.witchassist.fabric;

import java.util.Map;
import java.util.Objects;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;

public record MinecraftClientObservation(
        boolean worldConnected,
        String worldSessionId,
        String dimensionId,
        String playerUuid,
        Vec3d position,
        BlockPos blockPos,
        ChunkPos chunkPos,
        BoundingBoxMetrics boundingBox,
        ReachMetrics reach,
        MovementMetrics movement,
        Map<String, Integer> inventoryCounts,
        int totalInventoryCount,
        LoadedPositionPredicate loadedPositions) {

    public MinecraftClientObservation {
        worldSessionId = normalize(worldSessionId);
        dimensionId = normalize(dimensionId);
        playerUuid = normalize(playerUuid);
        position = Objects.requireNonNull(position, "position");
        blockPos = Objects.requireNonNull(blockPos, "blockPos");
        chunkPos = Objects.requireNonNull(chunkPos, "chunkPos");
        boundingBox = Objects.requireNonNull(boundingBox, "boundingBox");
        reach = Objects.requireNonNull(reach, "reach");
        movement = Objects.requireNonNull(movement, "movement");
        inventoryCounts = Map.copyOf(Objects.requireNonNull(inventoryCounts, "inventoryCounts"));
        if (totalInventoryCount < 0) {
            throw new IllegalArgumentException("totalInventoryCount must not be negative");
        }
        loadedPositions = Objects.requireNonNull(loadedPositions, "loadedPositions");
    }

    public static MinecraftClientObservation disconnected() {
        return new MinecraftClientObservation(
                false,
                "",
                "",
                "",
                Vec3d.ZERO,
                BlockPos.ORIGIN,
                new ChunkPos(BlockPos.ORIGIN),
                new BoundingBoxMetrics(Box.from(Vec3d.ZERO), 0.0F, 0.0F, 0.0F),
                new ReachMetrics(0.0D, 0.0D),
                MovementMetrics.idle(),
                Map.of(),
                0,
                LoadedPositionPredicate.unseen());
    }

    public boolean isPositionLoaded(BlockPos blockPos) {
        return loadedPositions.isPositionLoaded(blockPos);
    }

    public boolean isChunkLoaded(ChunkPos chunkPos) {
        return loadedPositions.isChunkLoaded(chunkPos);
    }

    private static String normalize(String value) {
        return value == null ? "" : value;
    }

    public record BoundingBoxMetrics(Box box, float width, float height, float eyeHeight) {
        public BoundingBoxMetrics {
            box = Objects.requireNonNull(box, "box");
            if (width < 0.0F || height < 0.0F || eyeHeight < 0.0F) {
                throw new IllegalArgumentException("bounding box metrics must not be negative");
            }
        }
    }

    public record ReachMetrics(double blockInteractionRange, double entityInteractionRange) {
        public ReachMetrics {
            if (blockInteractionRange < 0.0D || entityInteractionRange < 0.0D) {
                throw new IllegalArgumentException("reach metrics must not be negative");
            }
        }
    }

    public record MovementMetrics(
            float stepHeight,
            double movementSpeed,
            double flyingSpeed,
            boolean allowFlying,
            boolean flying,
            boolean swimming,
            boolean crawling,
            boolean climbing,
            boolean fallFlying,
            boolean usingItem,
            boolean sneaking,
            boolean sprinting,
            boolean onGround) {

        public MovementMetrics {
            if (stepHeight < 0.0F) {
                throw new IllegalArgumentException("stepHeight must not be negative");
            }
            if (movementSpeed < 0.0D || flyingSpeed < 0.0D) {
                throw new IllegalArgumentException("movement speeds must not be negative");
            }
        }

        static MovementMetrics idle() {
            return new MovementMetrics(0.0F, 0.0D, 0.0D, false, false, false, false, false, false, false, false, false, false);
        }
    }
}
