package lebiu.sectorapi.net;

import lebiu.sectorapi.api.Sector;
import lebiu.sectorapi.api.SectorApi;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;

public final class SectorNetworking {
    private SectorNetworking() {}

    public static void registerServer() {
        PayloadTypeRegistry.playS2C().register(SectorSyncPayload.ID, SectorSyncPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SectorRemovePayload.ID, SectorRemovePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SectorSyncRequestPayload.ID, SectorSyncRequestPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SectorDebugPayload.ID, SectorDebugPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(SectorSyncRequestPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            MinecraftServer server = context.server();
            server.execute(() -> syncAllToPlayer(player));
        });
    }

    public static void sendSectorSync(ServerPlayerEntity player, Sector sector) {
        ServerPlayNetworking.send(player, new SectorSyncPayload(
                sector.getId(),
                sector.getWorldKey(),
                sector.getPos1(),
                sector.getPos2(),
                sector.getFlags().getAllFlags()
        ));
    }

    public static void broadcastSectorSync(MinecraftServer server, Sector sector) {
        SectorSyncPayload payload = new SectorSyncPayload(
                sector.getId(),
                sector.getWorldKey(),
                sector.getPos1(),
                sector.getPos2(),
                sector.getFlags().getAllFlags()
        );
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    public static void broadcastSectorRemove(MinecraftServer server, RegistryKey<World> worldKey, String id) {
        SectorRemovePayload payload = new SectorRemovePayload(id, worldKey);
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    public static void syncAllToPlayer(ServerPlayerEntity player) {
        for (Sector sector : SectorApi.getInstance().getAllSectors()) {
            sendSectorSync(player, sector);
        }
    }

    public static void sendDebugToggle(ServerPlayerEntity player, boolean enabled) {
        ServerPlayNetworking.send(player, new SectorDebugPayload(enabled));
    }
}