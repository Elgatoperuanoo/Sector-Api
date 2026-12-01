package lebiu.sectorapi.api;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.network.ServerPlayerEntity;

public final class SectorEvents {
    private SectorEvents() {}

    @FunctionalInterface
    public interface ServerPlayerEnterSector {
        void onPlayerEnterSector(ServerPlayerEntity player, Sector sector);
    }

    @FunctionalInterface
    public interface ServerPlayerExitSector {
        void onPlayerExitSector(ServerPlayerEntity player, Sector sector);
    }

    public static final Event<ServerPlayerEnterSector> SERVER_PLAYER_ENTER_SECTOR =
            EventFactory.createArrayBacked(ServerPlayerEnterSector.class, listeners -> (player, sector) -> {
                for (ServerPlayerEnterSector listener : listeners) {
                    listener.onPlayerEnterSector(player, sector);
                }
            });

    public static final Event<ServerPlayerExitSector> SERVER_PLAYER_EXIT_SECTOR =
            EventFactory.createArrayBacked(ServerPlayerExitSector.class, listeners -> (player, sector) -> {
                for (ServerPlayerExitSector listener : listeners) {
                    listener.onPlayerExitSector(player, sector);
                }
            });
}