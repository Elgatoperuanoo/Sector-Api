package lebiu.sectorapi;

import lebiu.sectorapi.api.SectorApi;
import lebiu.sectorapi.api.SectorEvents;
import lebiu.sectorapi.command.SectorCommand;
import lebiu.sectorapi.command.WandCommand;
import lebiu.sectorapi.item.SectorWandItem;
import lebiu.sectorapi.net.SectorNetworking;
import lebiu.sectorapi.utils.SectorProtections;
import lebiu.sectorapi.utils.SectorStorage;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SectorApiMod implements ModInitializer {
	public static final String MOD_ID = "sectorapi";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static final Item SECTOR_WAND = Registry.register(
			Registries.ITEM,
			Identifier.of(MOD_ID, "wand"),
			new SectorWandItem(new Item.Settings().maxCount(1))
	);

	@Override
	public void onInitialize() {
		LOGGER.info("Iniciando Sector API...");

		SectorNetworking.registerServer();
		SectorProtections.register();

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			WandCommand.register(dispatcher, registryAccess, environment);
			SectorCommand.register(dispatcher, registryAccess, environment);
		});

		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			SectorApi.getInstance().setServer(server);
			SectorApi.getInstance().clear();
			SectorStorage.load(server);
			LOGGER.info("Sector API cargado ({} sectores).", SectorApi.getInstance().getAllSectors().size());
		});

		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			SectorStorage.save(server);
			SectorApi.getInstance().clear();
			SectorApi.getInstance().setServer(null);
			LOGGER.info("Sectores guardados al detener el servidor.");
		});

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayerEntity player = handler.getPlayer();
			server.execute(() -> {
				SectorNetworking.syncAllToPlayer(player);
				SectorApi.getInstance().updatePlayerSectors(player);
			});
		});

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			ServerPlayerEntity player = handler.getPlayer();
			server.execute(() -> SectorApi.getInstance().handlePlayerDisconnect(player.getUuid()));
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
				SectorApi.getInstance().updatePlayerSectors(player);
			}
		});

		SectorEvents.SERVER_PLAYER_ENTER_SECTOR.register((player, sector) -> {
			if (SectorApi.getInstance().isDebugEnabled(player.getUuid())) {
				player.sendMessage(Text.literal("[Debug] Entraste al sector '" + sector.getId() + "'")
						.formatted(Formatting.GREEN), true);
			}
		});

		SectorEvents.SERVER_PLAYER_EXIT_SECTOR.register((player, sector) -> {
			if (SectorApi.getInstance().isDebugEnabled(player.getUuid())) {
				player.sendMessage(Text.literal("[Debug] Saliste del sector '" + sector.getId() + "'")
						.formatted(Formatting.YELLOW), true);
			}
		});
	}

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}
}
