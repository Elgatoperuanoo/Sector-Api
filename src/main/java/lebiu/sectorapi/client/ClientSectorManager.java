package lebiu.sectorapi.client;

import lebiu.sectorapi.api.Sector;
import lebiu.sectorapi.api.SectorApi;
import lebiu.sectorapi.api.SectorFlags;
import lebiu.sectorapi.net.SectorSyncRequestPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.*;

@Environment(EnvType.CLIENT)
public final class ClientSectorManager {
    private static final ClientSectorManager INSTANCE = new ClientSectorManager();

    private final Map<String, Sector> sectors = new HashMap<>();
    private final Set<String> activeSectorIds = new HashSet<>();
    private boolean debugEnabled = false;
    private boolean initialized = false;
    private boolean tickHandlerRegistered = false;

    private ClientSectorManager() {
    }

    public static ClientSectorManager getInstance() {
        return INSTANCE;
    }

    public void initialize() {
        if (tickHandlerRegistered) {
            return;
        }
        tickHandlerRegistered = true;
        ClientTickEvents.END_CLIENT_TICK.register(this::onEndTick);
    }

    private void onEndTick(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            return;
        }
        if (!initialized) {
            initialized = true;
            requestSync();
        }
        refreshActiveSectors(client.player, client.world.getRegistryKey());
    }

    public void requestSync() {
        if (ClientPlayNetworking.canSend(SectorSyncRequestPayload.ID)) {
            ClientPlayNetworking.send(new SectorSyncRequestPayload());
        }
    }

    public synchronized void handleSectorSync(
            String id,
            RegistryKey<World> worldKey,
            BlockPos pos1,
            BlockPos pos2,
            Map<String, Object> flags
    ) {
        SectorFlags sectorFlags = new SectorFlags();
        if (flags != null) {
            sectorFlags.updateFrom(flags);
        }
        Sector sector = SectorApi.getInstance().registerSector(id, worldKey, pos1, pos2, sectorFlags);
        sectors.put(id, sector);
    }

    public synchronized void handleSectorRemove(String id) {
        Sector removed = sectors.remove(id);
        activeSectorIds.remove(id);
        if (removed != null) {
            SectorApi.getInstance().unregisterSector(removed.getWorldKey(), id);
        }
    }

    public synchronized void setDebugEnabled(boolean enabled) {
        this.debugEnabled = enabled;
    }

    public synchronized boolean isDebugEnabled() {
        return debugEnabled;
    }

    public synchronized void clear() {
        sectors.clear();
        activeSectorIds.clear();
        debugEnabled = false;
        initialized = false;
        SectorApi.getInstance().clear();
    }

    public synchronized int getTotalSectors() {
        return sectors.size();
    }

    public synchronized List<ClientSectorEntry> getActiveSectors() {
        List<ClientSectorEntry> result = new ArrayList<>();
        for (String id : activeSectorIds) {
            Sector s = sectors.get(id);
            if (s != null) {
                result.add(new ClientSectorEntry(s.getId(), s.getFlags().getPriority()));
            }
        }
        result.sort(Comparator.comparingInt(ClientSectorEntry::priority).reversed());
        return Collections.unmodifiableList(result);
    }

    private synchronized void refreshActiveSectors(ClientPlayerEntity player, RegistryKey<World> worldKey) {
        activeSectorIds.clear();
        Vec3d vec = player.getPos();
        BlockPos pos = BlockPos.ofFloored(vec.x, vec.y, vec.z);
        for (Sector sector : sectors.values()) {
            if (sector.getWorldKey().equals(worldKey) && sector.contains(pos)) {
                activeSectorIds.add(sector.getId());
            }
        }
    }

    public synchronized Collection<Sector> getAllSectors() {
        return List.copyOf(sectors.values());
    }

    public synchronized boolean isSectorActive(String id) {
        return id != null && activeSectorIds.contains(id);
    }

    private synchronized boolean isFlagAllowedAt(BlockPos pos, String flagName, boolean defaultValue) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || pos == null) {
            return defaultValue;
        }
        RegistryKey<World> worldKey = client.world.getRegistryKey();
        List<Sector> matching = new ArrayList<>();
        for (Sector sector : sectors.values()) {
            if (sector.getWorldKey().equals(worldKey) && sector.contains(pos)) {
                matching.add(sector);
            }
        }
        if (matching.isEmpty()) {
            return defaultValue;
        }
        matching.sort(Comparator.comparingInt((Sector s) -> s.getFlags().getPriority()).reversed());
        for (Sector sector : matching) {
            Object raw = sector.getFlags().getFlag(flagName);
            if (raw instanceof Boolean b) {
                return b;
            }
        }
        return defaultValue;
    }

    public boolean canBuildAt(BlockPos pos) {
        return isFlagAllowedAt(pos, "allow_build", true);
    }

    public boolean canBreakAt(BlockPos pos) {
        return isFlagAllowedAt(pos, "allow_break", true);
    }

    public boolean canInteractAt(BlockPos pos) {
        return isFlagAllowedAt(pos, "allow_interact", true);
    }

    public boolean canBuild() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.player == null || canBuildAt(client.player.getBlockPos());
    }

    public boolean canBreak() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.player == null || canBreakAt(client.player.getBlockPos());
    }

    public boolean canInteract() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.player == null || canInteractAt(client.player.getBlockPos());
    }

    public record ClientSectorEntry(String id, int priority) {
    }
}