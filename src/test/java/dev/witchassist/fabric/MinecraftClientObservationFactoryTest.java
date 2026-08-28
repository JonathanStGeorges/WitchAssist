package dev.witchassist.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import org.junit.jupiter.api.Test;

class MinecraftClientObservationFactoryTest {
    @Test
    void summarizeInventoryAggregatesDuplicateEntries() {
        Map<String, Integer> inventory = MinecraftClientObservationFactory.summarizeInventory(List.of(
                new MinecraftClientObservationFactory.InventoryEntry("minecraft:oak_log", 3),
                new MinecraftClientObservationFactory.InventoryEntry("minecraft:oak_log", 2),
                new MinecraftClientObservationFactory.InventoryEntry("minecraft:stick", 4)));

        assertEquals(Map.of("minecraft:oak_log", 5, "minecraft:stick", 4), inventory);
    }

    @Test
    void worldSessionIdDistinguishesSingleplayerAndRemoteSessions() {
        assertEquals(
                "singleplayer:minecraft:overworld",
                MinecraftClientObservationFactory.buildWorldSessionId(true, true, false, null, null, "minecraft:overworld"));
        assertEquals(
                "server:example.com|minecraft:the_nether",
                MinecraftClientObservationFactory.buildWorldSessionId(
                        true,
                        false,
                        false,
                        "Example",
                        " example.com ",
                        "minecraft:the_nether"));
        assertEquals(
                "realm:realm-name|unknown",
                MinecraftClientObservationFactory.buildWorldSessionId(true, false, true, " realm-name ", null, ""));
        assertEquals("", MinecraftClientObservationFactory.buildWorldSessionId(false, false, false, "a", "b", "c"));
    }

    @Test
    void disconnectedObservationNeverClaimsLoadedChunks() {
        MinecraftClientObservation observation = MinecraftClientObservation.disconnected();

        assertFalse(observation.worldConnected());
        assertTrue(observation.inventoryCounts().isEmpty());
        assertFalse(observation.isChunkLoaded(new ChunkPos(0, 0)));
        assertFalse(observation.isPositionLoaded(new BlockPos(32, 64, 32)));
        assertFalse(LoadedPositionPredicate.unseen().isPositionLoaded(new BlockPos(1, 64, 1)));
    }
}
