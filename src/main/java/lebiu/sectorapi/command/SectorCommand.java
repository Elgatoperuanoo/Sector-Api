package lebiu.sectorapi.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import lebiu.sectorapi.api.Sector;
import lebiu.sectorapi.api.SectorApi;
import lebiu.sectorapi.api.SectorFlags;
import lebiu.sectorapi.api.Selection;
import lebiu.sectorapi.net.SectorNetworking;
import lebiu.sectorapi.utils.SectorStorage;
import lebiu.sectorapi.utils.WandUtils;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.CommandSource;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class SectorCommand {
    private static final List<String> KNOWN_FLAGS = List.of(
            SectorFlags.ALLOW_BUILD,
            SectorFlags.ALLOW_BREAK,
            SectorFlags.ALLOW_INTERACT,
            SectorFlags.ALLOW_PVP,
            SectorFlags.PRIORITY
    );

    private static final SuggestionProvider<ServerCommandSource> SECTOR_SUGGESTIONS = (context, builder) -> {
        ServerWorld world = context.getSource().getWorld();
        List<String> ids = SectorApi.getInstance().getAllSectors().stream()
                .filter(s -> s.getWorldKey().equals(world.getRegistryKey()))
                .map(Sector::getId)
                .toList();
        return CommandSource.suggestMatching(ids, builder);
    };

    private static final SuggestionProvider<ServerCommandSource> FLAG_SUGGESTIONS = (context, builder) ->
            CommandSource.suggestMatching(KNOWN_FLAGS, builder);

    private SectorCommand() {}

    public static void register(
            CommandDispatcher<ServerCommandSource> dispatcher,
            CommandRegistryAccess registryAccess,
            CommandManager.RegistrationEnvironment environment
    ) {
        dispatcher.register(CommandManager.literal("sector")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.literal("create")
                        .then(CommandManager.argument("id", StringArgumentType.word())
                                .executes(ctx -> executeCreate(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
                .then(CommandManager.literal("remove")
                        .then(CommandManager.argument("id", StringArgumentType.word())
                                .suggests(SECTOR_SUGGESTIONS)
                                .executes(ctx -> executeRemove(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
                .then(CommandManager.literal("list")
                        .executes(ctx -> executeList(ctx.getSource())))
                .then(CommandManager.literal("info")
                        .then(CommandManager.argument("id", StringArgumentType.word())
                                .suggests(SECTOR_SUGGESTIONS)
                                .executes(ctx -> executeInfo(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
                .then(CommandManager.literal("tp")
                        .then(CommandManager.argument("id", StringArgumentType.word())
                                .suggests(SECTOR_SUGGESTIONS)
                                .executes(ctx -> executeTeleport(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
                .then(CommandManager.literal("flag")
                        .then(CommandManager.argument("id", StringArgumentType.word())
                                .suggests(SECTOR_SUGGESTIONS)
                                .then(CommandManager.argument("flag", StringArgumentType.word())
                                        .suggests(FLAG_SUGGESTIONS)
                                        .then(CommandManager.argument("value", StringArgumentType.string())
                                                .executes(ctx -> executeSetFlag(
                                                        ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "id"),
                                                        StringArgumentType.getString(ctx, "flag"),
                                                        StringArgumentType.getString(ctx, "value")
                                                ))))))
                .then(CommandManager.literal("debug")
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            boolean enabled = SectorApi.getInstance().toggleDebug(player.getUuid());
                            SectorNetworking.sendDebugToggle(player, enabled);
                            player.sendMessage(Text.literal(
                                    enabled ? "Modo debug de Sector API activado." : "Modo debug de Sector API desactivado."
                            ).formatted(enabled ? Formatting.GREEN : Formatting.YELLOW), false);
                            return 1;
                        }))
        );
    }

    private static int executeCreate(ServerCommandSource source, String id) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayerOrThrow();
        } catch (CommandSyntaxException e) {
            source.sendError(Text.literal("Este comando requiere un jugador."));
            return 0;
        }

        Optional<Selection> selectionOpt = WandUtils.getPlayerSelection(player);
        if (selectionOpt.isEmpty()) {
            source.sendError(Text.literal("Debes seleccionar Pos 1 y Pos 2 con la varita primero."));
            return 0;
        }

        ServerWorld world = source.getWorld();
        if (SectorApi.getInstance().getSector(world.getRegistryKey(), id).isPresent()) {
            source.sendError(Text.literal("Ya existe un sector con el id '" + id + "' en este mundo."));
            return 0;
        }

        Selection sel = selectionOpt.get();
        Sector sector = SectorApi.getInstance().registerSector(
                id, world.getRegistryKey(), sel.getMinimumPoint(), sel.getMaximumPoint()
        );
        SectorStorage.save(source.getServer());
        SectorNetworking.broadcastSectorSync(source.getServer(), sector);
        clearPlayerWandSelections(player);

        source.sendFeedback(() -> Text.literal("Sector '" + id + "' creado (" + sel.getVolume() + " bloques).")
                .formatted(Formatting.GREEN), false);
        return 1;
    }

    private static int executeRemove(ServerCommandSource source, String id) {
        ServerWorld world = source.getWorld();
        boolean removed = SectorApi.getInstance().unregisterSector(world.getRegistryKey(), id);
        if (!removed) {
            source.sendError(Text.literal("No se encontró el sector '" + id + "'."));
            return 0;
        }
        SectorStorage.save(source.getServer());
        SectorNetworking.broadcastSectorRemove(source.getServer(), world.getRegistryKey(), id);
        source.sendFeedback(() -> Text.literal("Sector '" + id + "' eliminado.")
                .formatted(Formatting.YELLOW), false);
        return 1;
    }

    private static int executeList(ServerCommandSource source) {
        Collection<Sector> sectors = SectorApi.getInstance().getAllSectors();
        if (sectors.isEmpty()) {
            source.sendFeedback(() -> Text.literal("No hay sectores registrados.")
                    .formatted(Formatting.GRAY), false);
            return 1;
        }
        source.sendFeedback(() -> Text.literal("=== Sectores (" + sectors.size() + ") ===")
                .formatted(Formatting.GOLD), false);
        for (Sector s : sectors) {
            source.sendFeedback(() -> Text.literal("- " + s.getId()
                            + " [" + s.getWorldKey().getValue().getPath() + "]"
                            + " (prioridad: " + s.getFlags().getPriority() + ")")
                    .formatted(Formatting.AQUA), false);
        }
        return 1;
    }

    private static int executeInfo(ServerCommandSource source, String id) {
        Optional<Sector> opt = SectorApi.getInstance().getSector(source.getWorld().getRegistryKey(), id);
        if (opt.isEmpty()) {
            source.sendError(Text.literal("No se encontró el sector '" + id + "'."));
            return 0;
        }
        Sector s = opt.get();
        source.sendFeedback(() -> Text.literal("=== Sector: " + s.getId() + " ===").formatted(Formatting.GOLD), false);
        source.sendFeedback(() -> Text.literal("Min: " + s.getMinX() + ", " + s.getMinY() + ", " + s.getMinZ()
                + " | Max: " + s.getMaxX() + ", " + s.getMaxY() + ", " + s.getMaxZ()).formatted(Formatting.GRAY), false);
        source.sendFeedback(() -> Text.literal("Prioridad: " + s.getFlags().getPriority()
                + " | Build: " + s.getFlags().canBuild()
                + " | Break: " + s.getFlags().canBreak()
                + " | Interact: " + s.getFlags().canInteract()
                + " | PvP: " + s.getFlags().canPvP()).formatted(Formatting.AQUA), false);
        return 1;
    }

    private static int executeTeleport(ServerCommandSource source, String id) {
        try {
            ServerPlayerEntity player = source.getPlayerOrThrow();
            ServerWorld world = source.getWorld();
            Optional<Sector> opt = SectorApi.getInstance().getSector(world.getRegistryKey(), id);
            if (opt.isEmpty()) {
                source.sendError(Text.literal("No se encontró el sector '" + id + "'."));
                return 0;
            }
            BlockPos safe = opt.get().getSafeCenter(world);
            player.teleport(world, safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5, player.getYaw(), player.getPitch());
            source.sendFeedback(() -> Text.literal("Teletransportado al sector '" + id + "'.")
                    .formatted(Formatting.GREEN), false);
            return 1;
        } catch (Exception e) {
            source.sendError(Text.literal("No se pudo teletransportar al jugador."));
            return 0;
        }
    }

    private static int executeSetFlag(ServerCommandSource source, String id, String flag, String rawValue) {
        ServerWorld world = source.getWorld();
        Optional<Sector> opt = SectorApi.getInstance().getSector(world.getRegistryKey(), id);
        if (opt.isEmpty()) {
            source.sendError(Text.literal("No se encontró el sector '" + id + "'."));
            return 0;
        }

        Object parsedValue = parseFlagValue(rawValue);
        Sector sector = opt.get();
        boolean ok = sector.getFlags().setFlag(flag.toLowerCase(), parsedValue);
        if (!ok) {
            source.sendError(Text.literal("Tipo incompatible o flag no válida para '" + flag + "'."));
            return 0;
        }

        SectorStorage.save(source.getServer());
        SectorNetworking.broadcastSectorSync(source.getServer(), sector);
        source.sendFeedback(() -> Text.literal("Flag '" + flag + "' actualizada a '" + parsedValue + "' en '" + id + "'.")
                .formatted(Formatting.GREEN), false);
        return 1;
    }

    private static void clearPlayerWandSelections(ServerPlayerEntity player) {
        ItemStack held = WandUtils.getHeldWandStack(player);
        if (held != null) {
            WandUtils.clearSelection(held);
        }
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (WandUtils.isValidWandStack(stack)) {
                WandUtils.clearSelection(stack);
            }
        }
    }

    private static Object parseFlagValue(String raw) {
        if ("true".equalsIgnoreCase(raw)) return true;
        if ("false".equalsIgnoreCase(raw)) return false;
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ignored) {
            return raw;
        }
    }

    private final Set<UUID> debugPlayers = ConcurrentHashMap.newKeySet();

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
}