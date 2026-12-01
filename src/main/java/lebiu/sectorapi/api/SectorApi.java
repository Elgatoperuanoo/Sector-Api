package lebiu.sectorapi.api;

import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SectorApi {
    private static SectorApi instance;

    private final Map<String, Sector> sectors = new ConcurrentHashMap<>();
    private final Map<UUID, Set<String>> playerSectors = new ConcurrentHashMap<>();
    private final Set<UUID> debugPlayers = ConcurrentHashMap.newKeySet();
    @Nullable
    private MinecraftServer server;

    public SectorApi() {
        instance = this;
    }

    public static SectorApi getInstance() {
        if (instance == null) {
            instance = new SectorApi();
        }
        return instance;
    }

    private static String makeKey(RegistryKey<World> worldKey, String id) {
        return worldKey.getValue() + ":" + id.toLowerCase();
    }

    public void setServer(@Nullable MinecraftServer server) {
        this.server = server;
    }

    @Nullable
    public MinecraftServer getServer() {
        return server;
    }

    public Sector registerSector(String id, RegistryKey<World> worldKey, BlockPos pos1, BlockPos pos2) {
        return registerSector(id, worldKey, pos1, pos2, new SectorFlags());
    }

    public Sector registerSector(String id, RegistryKey<World> worldKey, BlockPos pos1, BlockPos pos2, SectorFlags flags) {
        String key = makeKey(worldKey, id);
        Sector sector = new Sector(id, worldKey, pos1, pos2, flags);
        sectors.put(key, sector);
        return sector;
    }

    public boolean unregisterSector(RegistryKey<World> worldKey, String id) {
        String key = makeKey(worldKey, id);
        Sector removed = sectors.remove(key);
        if (removed == null) {
            return false;
        }
        for (UUID playerId : removed.getPlayers()) {
            Set<String> set = playerSectors.get(playerId);
            if (set != null) {
                set.remove(key);
            }
        }
        return true;
    }

    public Optional<Sector> getSector(RegistryKey<World> worldKey, String id) {
        return Optional.ofNullable(sectors.get(makeKey(worldKey, id)));
    }

    public Collection<Sector> getAllSectors() {
        return List.copyOf(sectors.values());
    }

    public Set<Sector> getSectorsAt(ServerWorld world, BlockPos pos) {
        RegistryKey<World> worldKey = world.getRegistryKey();
        Set<Sector> result = new HashSet<>();
        for (Sector sector : sectors.values()) {
            if (sector.getWorldKey().equals(worldKey) && sector.contains(pos)) {
                result.add(sector);
            }
        }
        return result;
    }

    public Optional<Sector> getDominantSectorAt(ServerWorld world, BlockPos pos) {
        return getSectorsAt(world, pos).stream()
                .max(Comparator.comparingInt(s -> s.getFlags().getPriority()));
    }

    public boolean isBooleanFlagAllowed(ServerWorld world, BlockPos pos, String flagName, boolean defaultIfNoSector) {
        return getDominantSectorAt(world, pos)
                .map(s -> s.getFlags().getBooleanFlag(flagName))
                .orElse(defaultIfNoSector);
    }

    public boolean canBuild(ServerPlayerEntity player, ServerWorld world, BlockPos pos) {
        if (player.hasPermissionLevel(2)) return true;
        return isBooleanFlagAllowed(world, pos, SectorFlags.ALLOW_BUILD, true);
    }

    public boolean canBreak(ServerPlayerEntity player, ServerWorld world, BlockPos pos) {
        if (player.hasPermissionLevel(2)) return true;
        return isBooleanFlagAllowed(world, pos, SectorFlags.ALLOW_BREAK, true);
    }

    public boolean canInteract(ServerPlayerEntity player, ServerWorld world, BlockPos pos) {
        if (player.hasPermissionLevel(2)) return true;
        return isBooleanFlagAllowed(world, pos, SectorFlags.ALLOW_INTERACT, true);
    }

    public boolean canPvP(ServerWorld world, BlockPos pos) {
        return isBooleanFlagAllowed(world, pos, SectorFlags.ALLOW_PVP, true);
    }

    public boolean toggleDebug(UUID playerId) {
        if (debugPlayers.contains(playerId)) {
            debugPlayers.remove(playerId);
            return false;
        }
        debugPlayers.add(playerId);
        return true;
    }

    public boolean isDebugEnabled(UUID playerId) {
        return debugPlayers.contains(playerId);
    }

    public void updatePlayerSectors(ServerPlayerEntity player) {
        UUID uuid = player.getUuid();
        Set<String> previousKeys = playerSectors.computeIfAbsent(uuid, k -> ConcurrentHashMap.newKeySet());
        Set<String> currentKeys = new HashSet<>();
        List<Sector> entered = new ArrayList<>();
        List<Sector> exited = new ArrayList<>();

        RegistryKey<World> worldKey = player.getWorld().getRegistryKey();
        BlockPos pos = player.getBlockPos();

        for (Map.Entry<String, Sector> entry : sectors.entrySet()) {
            String key = entry.getKey();
            Sector sector = entry.getValue();
            if (sector.getWorldKey().equals(worldKey) && sector.contains(pos)) {
                currentKeys.add(key);
                if (!previousKeys.contains(key)) {
                    sector.addPlayer(uuid);
                    entered.add(sector);
                }
            } else if (previousKeys.contains(key)) {
                sector.removePlayer(uuid);
                exited.add(sector);
            }
        }

        previousKeys.clear();
        previousKeys.addAll(currentKeys);

        for (Sector sector : exited) {
            SectorEvents.SERVER_PLAYER_EXIT_SECTOR.invoker().onPlayerExitSector(player, sector);
        }
        for (Sector sector : entered) {
            SectorEvents.SERVER_PLAYER_ENTER_SECTOR.invoker().onPlayerEnterSector(player, sector);
        }
    }

    public void handlePlayerDisconnect(UUID playerId) {
        debugPlayers.remove(playerId);
        Set<String> keys = playerSectors.remove(playerId);
        if (keys != null) {
            for (String key : keys) {
                Sector sector = sectors.get(key);
                if (sector != null) {
                    sector.removePlayer(playerId);
                }
            }
        }
    }

    public final class SectorDebugState {
        private static boolean debugEnabled = false;

        private SectorDebugState() {
        }

        public static void setDebugEnabled(boolean enabled) {
            debugEnabled = enabled;
        }

        public static boolean isDebugEnabled() {
            return debugEnabled;
        }
    }

    public void clear() {
        sectors.clear();
        playerSectors.clear();
        debugPlayers.clear();
    }
}