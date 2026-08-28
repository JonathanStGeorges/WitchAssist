package dev.witchassist.fabric;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.ChunkStatus;

public final class MinecraftClientObservationFactory {
    private final FabricClientThreadGuard clientThreadGuard;

    public MinecraftClientObservationFactory() {
        this(new FabricClientThreadGuard());
    }

    public MinecraftClientObservationFactory(FabricClientThreadGuard clientThreadGuard) {
        this.clientThreadGuard = Objects.requireNonNull(clientThreadGuard, "clientThreadGuard");
    }

    public MinecraftClientObservation observe(MinecraftClient client) {
        Objects.requireNonNull(client, "client");
        return clientThreadGuard.query(client, "capturing client observation", () -> capture(client));
    }

    static Map<String, Integer> summarizeInventory(Collection<InventoryEntry> entries) {
        Objects.requireNonNull(entries, "entries");
        LinkedHashMap<String, Integer> counts = new LinkedHashMap<>();
        for (InventoryEntry entry : entries) {
            Objects.requireNonNull(entry, "entry");
            counts.merge(entry.itemId(), entry.count(), Integer::sum);
        }
        return Map.copyOf(counts);
    }

    static String buildWorldSessionId(boolean connected, boolean singleplayer, boolean realm, String serverName, String serverAddress, String dimensionId) {
        if (!connected) {
            return "";
        }
        String actualDimensionId = normalizeDimensionId(dimensionId);
        if (singleplayer) {
            return "singleplayer:" + actualDimensionId;
        }
        String serverTarget = normalizeServerTarget(realm, serverName, serverAddress);
        return serverTarget + "|" + actualDimensionId;
    }

    private MinecraftClientObservation capture(MinecraftClient client) {
        ClientWorld world = client.world;
        ClientPlayerEntity player = client.player;
        if (world == null || player == null) {
            return MinecraftClientObservation.disconnected();
        }

        String dimensionId = normalizeDimensionId(world.getRegistryKey().getValue().toString());
        PlayerAbilities abilities = player.getAbilities();
        PlayerInventory inventory = player.getInventory();
        ChunkPos chunkPos = new ChunkPos(player.getBlockPos());
        return new MinecraftClientObservation(
                true,
                buildWorldSessionId(
                        true,
                        client.isInSingleplayer(),
                        isRealm(client.getCurrentServerEntry()),
                        serverName(client.getCurrentServerEntry()),
                        serverAddress(client.getCurrentServerEntry()),
                        dimensionId),
                dimensionId,
                player.getUuidAsString(),
                player.getPos(),
                player.getBlockPos(),
                chunkPos,
                new MinecraftClientObservation.BoundingBoxMetrics(
                        player.getBoundingBox(),
                        player.getWidth(),
                        player.getHeight(),
                        player.getEyeHeight(player.getPose())),
                new MinecraftClientObservation.ReachMetrics(
                        player.getAttributeValue(EntityAttributes.PLAYER_BLOCK_INTERACTION_RANGE),
                        player.getAttributeValue(EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE)),
                new MinecraftClientObservation.MovementMetrics(
                        (float) player.getAttributeValue(EntityAttributes.GENERIC_STEP_HEIGHT),
                        player.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED),
                        abilities.getFlySpeed(),
                        abilities.allowFlying,
                        abilities.flying,
                        player.isSwimming(),
                        player.isCrawling(),
                        player.isClimbing(),
                        player.isFallFlying(),
                        player.isUsingItem(),
                        player.isSneaking(),
                        player.isSprinting(),
                        player.isOnGround()),
                summarizeInventory(readInventory(inventory)),
                countInventoryItems(inventory),
                new ClientWorldLoadedPositions(client, world, clientThreadGuard));
    }

    private static Collection<InventoryEntry> readInventory(PlayerInventory inventory) {
        LinkedHashMap<String, Integer> entries = new LinkedHashMap<>();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            String itemId = Registries.ITEM.getId(stack.getItem()).toString();
            entries.merge(itemId, stack.getCount(), Integer::sum);
        }
        return entries.entrySet().stream()
                .map(entry -> new InventoryEntry(entry.getKey(), entry.getValue()))
                .toList();
    }

    private static int countInventoryItems(PlayerInventory inventory) {
        int total = 0;
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack != null && !stack.isEmpty()) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static String normalizeDimensionId(String dimensionId) {
        if (dimensionId == null || dimensionId.isBlank()) {
            return "unknown";
        }
        return dimensionId;
    }

    private static boolean isRealm(ServerInfo serverInfo) {
        return serverInfo != null && serverInfo.isRealm();
    }

    private static String serverName(ServerInfo serverInfo) {
        return serverInfo == null ? null : serverInfo.name;
    }

    private static String serverAddress(ServerInfo serverInfo) {
        return serverInfo == null ? null : serverInfo.address;
    }

    private static String normalizeServerTarget(boolean realm, String serverName, String serverAddress) {
        String normalizedAddress = normalizeTargetPart(serverAddress);
        if (!normalizedAddress.isEmpty()) {
            return (realm ? "realm:" : "server:") + normalizedAddress;
        }
        String normalizedName = normalizeTargetPart(serverName);
        if (!normalizedName.isEmpty()) {
            return (realm ? "realm:" : "server:") + normalizedName;
        }
        return realm ? "realm:unknown" : "server:unknown";
    }

    private static String normalizeTargetPart(String value) {
        return value == null ? "" : value.trim();
    }

    record InventoryEntry(String itemId, int count) {
        InventoryEntry {
            if (itemId == null || itemId.isBlank()) {
                throw new IllegalArgumentException("itemId must not be blank");
            }
            if (count < 0) {
                throw new IllegalArgumentException("count must not be negative");
            }
        }
    }

    private record ClientWorldLoadedPositions(
            MinecraftClient client,
            ClientWorld world,
            FabricClientThreadGuard clientThreadGuard) implements LoadedPositionPredicate {

        @Override
        public boolean isChunkLoaded(ChunkPos chunkPos) {
            if (chunkPos == null) {
                return false;
            }
            return clientThreadGuard.query(client, "checking loaded chunk state", () ->
                    world.isChunkLoaded(chunkPos.x, chunkPos.z)
                            && world.getChunkManager().getChunk(chunkPos.x, chunkPos.z, ChunkStatus.FULL, false) != null);
        }
    }
}
