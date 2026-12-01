package lebiu.sectorapi.api;

import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class Sector {
    private final String id;
    private final RegistryKey<World> worldKey;
    private BlockPos pos1;
    private BlockPos pos2;
    private int minX, minY, minZ;
    private int maxX, maxY, maxZ;
    private final SectorFlags flags;
    private final Set<UUID> playersInSector = ConcurrentHashMap.newKeySet();

    public Sector(String id, RegistryKey<World> worldKey, BlockPos pos1, BlockPos pos2) {
        this(id, worldKey, pos1, pos2, new SectorFlags());
    }

    public Sector(String id, RegistryKey<World> worldKey, BlockPos pos1, BlockPos pos2, SectorFlags flags) {
        this.id = id;
        this.worldKey = worldKey;
        this.flags = flags != null ? flags : new SectorFlags();
        setBounds(pos1, pos2);
    }

    public void setBounds(BlockPos pos1, BlockPos pos2) {
        this.pos1 = pos1;
        this.pos2 = pos2;
        this.minX = Math.min(pos1.getX(), pos2.getX());
        this.minY = Math.min(pos1.getY(), pos2.getY());
        this.minZ = Math.min(pos1.getZ(), pos2.getZ());
        this.maxX = Math.max(pos1.getX(), pos2.getX());
        this.maxY = Math.max(pos1.getY(), pos2.getY());
        this.maxZ = Math.max(pos1.getZ(), pos2.getZ());
    }

    public String getId() {
        return id;
    }

    public RegistryKey<World> getWorldKey() {
        return worldKey;
    }

    public BlockPos getPos1() {
        return pos1;
    }

    public BlockPos getPos2() {
        return pos2;
    }

    public int getMinX() { return minX; }
    public int getMinY() { return minY; }
    public int getMinZ() { return minZ; }
    public int getMaxX() { return maxX; }
    public int getMaxY() { return maxY; }
    public int getMaxZ() { return maxZ; }

    public SectorFlags getFlags() {
        return flags;
    }

    public boolean contains(BlockPos pos) {
        return pos.getX() >= minX && pos.getX() <= maxX
                && pos.getY() >= minY && pos.getY() <= maxY
                && pos.getZ() >= minZ && pos.getZ() <= maxZ;
    }

    public boolean contains(Vec3d pos) {
        return contains(BlockPos.ofFloored(pos));
    }

    public boolean contains(ServerPlayerEntity player) {
        return player.getWorld().getRegistryKey().equals(this.worldKey) && contains(player.getBlockPos());
    }

    public BlockPos getCenter() {
        return new BlockPos((minX + maxX) / 2, (minY + maxY) / 2, (minZ + maxZ) / 2);
    }

    public BlockPos getSafeCenter(World world) {
        int cx = (minX + maxX) / 2;
        int cz = (minZ + maxZ) / 2;
        int startY = Math.min(maxY, world.getTopY() - 2);
        int endY = Math.max(minY, world.getBottomY() + 1);

        for (int y = startY; y >= endY; y--) {
            BlockPos feet = new BlockPos(cx, y, cz);
            BlockPos head = feet.up();
            BlockPos floor = feet.down();
            if (world.getBlockState(feet).getCollisionShape(world, feet).isEmpty()
                    && world.getBlockState(head).getCollisionShape(world, head).isEmpty()
                    && !world.getBlockState(floor).getCollisionShape(world, floor).isEmpty()) {
                return feet;
            }
        }
        return getCenter();
    }

    public void addPlayer(UUID playerId) {
        playersInSector.add(playerId);
    }

    public void removePlayer(UUID playerId) {
        playersInSector.remove(playerId);
    }

    public boolean hasPlayer(UUID playerId) {
        return playersInSector.contains(playerId);
    }

    public Set<UUID> getPlayers() {
        return Collections.unmodifiableSet(playersInSector);
    }

    public int getPlayerCount() {
        return playersInSector.size();
    }
}