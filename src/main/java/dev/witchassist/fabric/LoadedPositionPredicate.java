package dev.witchassist.fabric;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;

@FunctionalInterface
public interface LoadedPositionPredicate {
    boolean isChunkLoaded(ChunkPos chunkPos);

    default boolean isPositionLoaded(BlockPos blockPos) {
        return blockPos != null && isChunkLoaded(new ChunkPos(blockPos));
    }

    static LoadedPositionPredicate unseen() {
        return chunkPos -> false;
    }
}
