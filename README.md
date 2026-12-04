# Sector API

> **Language / Idioma:** **🇺🇸 English** | [🇪🇸 Español](README.es.md)

**Sector API** (`lebiu.sectorapi`) is a spatial zone and sector management library for **Minecraft 1.21.1 (Fabric)**. It lets you define three-dimensional areas with configurable flags, select them with a blaze-rod-styled wand, render selection outlines on the client, protect world actions, persist zones on disk (`sectors.json`), and synchronize them between server and clients.

## Table of Contents

* [Where to Use Sector API](#where-to-use-sector-api)
* [Architecture and Component Overview](#architecture-and-component-overview)
* [Adding and Integrating Sector API in a New Mod with Gradle](#adding-and-integrating-sector-api-in-a-new-mod-with-gradle)
* [Practical Examples Based on a Red Light / Green Light Mod](#practical-examples-based-on-a-red-light--green-light-mod)

## Where to Use Sector API

* **Minigames and zone-based challenges:** Define tracks, arenas, danger zones, spawns, or finish areas, validating on the server whether a player or position is inside a sector before handling events or movement.
* **World protection and environment rules:** Control `allow_build`, `allow_break`, `allow_interact`, and `allow_pvp` (alongside `priority` when sectors overlap) to prevent unwanted changes during a match or event.
* **Live administration and map setup:** Create or adjust zones directly in-world using the selection wand (`Pos 1` and `Pos 2`), `/sector` and `/wand` commands, and visual debug mode without editing coordinates manually.
* **Persistence and multiplayer sync:** Save sectors to `sectors.json` per world and propagate updates between the server and connected clients.
* **Player filtering:** Combine spatial checks with `PlayerPredicates` (`isSurvival`, `isCreative`, `isAdventure`, `isSpectator`, `isOperator`, `hasPermissionLevel`, `and`, `or`, `not`) to target only matching players.
* **Integration with external mods:** Register or query sectors from another mod (such as a minigame, player-state, or admin mod) while keeping a single source of truth for zones.

## Architecture and Component Overview

| Component / Package | Role in System | Purpose | 
| ----- | ----- | ----- | 
| `lebiu.sectorapi.api.SectorApi` | Server core (singleton) | Registers, queries, and removes sectors by dimension (`RegistryKey<World>`) and `id`, and evaluates flags/permissions (`canBuild`, `canBreak`, `canInteract`, `canPvP`). Also tracks per-player debug state. | 
| `lebiu.sectorapi.api.Sector` | Zone model | Represents a sector with its `id`, dimension (`RegistryKey<World>`), bounds (`pos1`, `pos2`, or `min`/`max`), spatial check (`contains(BlockPos)`), safe center (`getSafeCenter`), and `SectorFlags`. | 
| `lebiu.sectorapi.api.SectorFlags` | Rule configuration | Stores and checks behavior flags such as `allow_build`, `allow_break`, `allow_interact`, `allow_pvp`, and `priority` (used when overlapping sectors apply). | 
| `lebiu.sectorapi.api.Selection` | Selection representation | Computes minimum and maximum corners (`getMinimumPoint()`, `getMaximumPoint()`) and block volume (`getVolume()`) from two positions. | 
| `lebiu.sectorapi.item.SectorWandItem` & `WandUtils` | Selection tool | Handles the selection wand (`sectorapi:wand` using a blaze rod model), stores `pos1` and `pos2` in `DataComponentTypes.CUSTOM_DATA`, updates `DataComponentTypes.LORE` with coordinates and volume, and clears selection when creating a sector. | 
| `lebiu.sectorapi.utils.SectorStorage` | Disk persistence | Saves and loads sectors from `sectors.json` (in the world root directory via `WorldSavePath.ROOT`) using Gson so zones persist across server restarts. | 
| `lebiu.sectorapi.utils.SectorProtections` | Server protection hooks | Listens to Fabric callbacks (`AttackBlockCallback`, `UseBlockCallback`, `AttackEntityCallback`) to assign wand positions and block breaking, interaction, or PvP based on sector flags. | 
| `lebiu.sectorapi.utils.PlayerPredicates` | Reusable player filters | Provides predicates (`isSurvival`, `isCreative`, `isOperator`, `isSpectator`, `and`, `or`, `not`) to compose player conditions cleanly. | 
| `lebiu.sectorapi.net.SectorNetworking` | Network synchronization | Sends `CustomPayload` packets between server and client for sector syncs, removals, sync requests, and debug toggles. | 
| `lebiu.sectorapi.client.ClientSectorManager` & `SelectionRenderer` | Client state and rendering | Keeps a local client cache of sectors, detects active sectors at the player's position, and renders 3D selection boxes in the world (hiding them when selection is cleared). | 
| `lebiu.sectorapi.command.SectorCommand` & `WandCommand` | Admin commands | Exposes `/wand` and `/sector <create\|remove\|list\|info\|tp\|flag\|debug>` with tab-completion for sectors and flags, immediate disk saving, and selection clearing on creation. | 
| `assets/sectorapi/lang/en_us.json` & `es_es.json` | Localization files | Centralize translatable strings via `Text.translatable(...)` for names, lore, selection notices, and command messages. | 

## Adding and Integrating Sector API in a New Mod with Gradle

### 1. Place the `.jar` and configure `build.gradle`

If you consume **Sector API** as a local dependency (for example, by placing the built `sectorapi` `.jar` inside a `libs/` folder at the root of your new mod):

```groovy
repositories {
    flatDir {
        dirs "libs"
    }
    mavenCentral()
}

dependencies {
    minecraft "com.mojang:minecraft:${project.minecraft_version}"
    mappings "net.fabricmc:yarn:${project.yarn_mappings}:v2"
    modImplementation "net.fabricmc:fabric-loader:${project.loader_version}"
    modImplementation "net.fabricmc.fabric-api:fabric-api:${project.fabric_version}"

    // Adjust the artifact name and version to match the jar in your libs/ folder
    modImplementation "lebiu:sectorapi:1.0.0"
}
```

> **Tip:** Use `modImplementation` when your mod compiles and runs alongside `sectorapi` in development and production. If you only want to compile against its API without bundling or enforcing it at compile time like a standard dependency, evaluate `modCompileOnly` together with `fabric.mod.json`.

After editing `build.gradle`, refresh/sync Gradle in your IDE (IntelliJ IDEA or VS Code) and run:

```bash
./gradlew build
```

### 2. Declare the dependency in `fabric.mod.json`

In your new mod's `fabric.mod.json`, add `sectorapi` under `depends` (if required) or `suggests` (if optional):

```json
{
  "schemaVersion": 1,
  "id": "green-red-light",
  "version": "1.0.0",
  "depends": {
    "fabricloader": ">=0.16.0",
    "minecraft": "~1.21.1",
    "fabric-api": "*",
    "sectorapi": "*"
  }
}
```

### 3. Respect server lifecycle, thread safety, and network authority

* **Do not query sectors in `onInitialize()`:** World sectors are loaded from `sectors.json` when the server starts (`SERVER_STARTED`).
* **Run on the server thread:** Whenever you mutate sectors or send packets from network callbacks or async tasks, schedule work with `server.execute(...)`.
* **Persist and sync after changes:** Whenever you create, update flags on, or remove a sector from code, call `SectorStorage.save(server)` and `SectorNetworking.broadcastSectorSync(...)` or `SectorNetworking.broadcastSectorRemove(...)` to keep disk and clients in sync.
* **Keep authority on the server:** Use your mod's own packets (such as round state, movement, or monitoring state) for client UI, while always validating sector membership and rules on the server.

## Practical Examples Based on a Red Light / Green Light Mod

### Example 1: Register or update the danger zone from the wand selection

In a setup command (such as `/greenred setregion`), read the player's active wand selection and register it as the world's danger sector, saving to `sectors.json` and broadcasting to clients:

```java
package com.example.greenred.zone;

import lebiu.sectorapi.api.Sector;
import lebiu.sectorapi.api.SectorApi;
import lebiu.sectorapi.api.SectorFlags;
import lebiu.sectorapi.api.Selection;
import lebiu.sectorapi.net.SectorNetworking;
import lebiu.sectorapi.utils.SectorStorage;
import lebiu.sectorapi.utils.WandUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Optional;

public final class DangerZoneSetup {
    // Unique sector ID used across your mod to reference this zone
    public static final String DANGER_SECTOR_ID = "green_red_light_danger";

    private DangerZoneSetup() {}

    /**
     * Call this from your server-side command handler (e.g. /greenred setregion)
     * after ensuring you are running on the main server thread.
     */
    public static boolean configureFromWand(ServerPlayerEntity player, ServerWorld world, MinecraftServer server) {
        // 1. Verify the player is holding the Sector API wand (sectorapi:wand)
        if (!WandUtils.isHoldingWand(player)) {
            player.sendMessage(Text.literal("You must hold the sector wand.").formatted(Formatting.RED), false);
            return false;
        }

        // 2. Extract Pos 1 and Pos 2 stored in the wand's CUSTOM_DATA component
        Optional<Selection> selectionOpt = WandUtils.getPlayerSelection(player);
        if (selectionOpt.isEmpty()) {
            player.sendMessage(Text.literal("Select Pos 1 and Pos 2 first.").formatted(Formatting.RED), false);
            return false;
        }

        // 3. Configure protection rules and priority for the minigame arena
        Selection selection = selectionOpt.get();
        SectorFlags flags = new SectorFlags();
        flags.setFlag(SectorFlags.ALLOW_BUILD, false);     // Prevent block placement
        flags.setFlag(SectorFlags.ALLOW_BREAK, false);     // Prevent block breaking
        flags.setFlag(SectorFlags.ALLOW_INTERACT, true);   // Allow buttons/doors if needed
        flags.setFlag(SectorFlags.ALLOW_PVP, false);       // Disable PvP inside the arena
        flags.setFlag(SectorFlags.PRIORITY, 10);           // Higher priority than lower-level overlapping zones

        // 4. Register (or overwrite) the sector in the current world's dimension
        Sector sector = SectorApi.getInstance().registerSector(
                DANGER_SECTOR_ID,
                world.getRegistryKey(),
                selection.getMinimumPoint(),
                selection.getMaximumPoint(),
                flags
        );

        // 5. Persist changes to <world>/sectors.json and sync the new bounds to all clients
        SectorStorage.save(server);
        SectorNetworking.broadcastSectorSync(server, sector);
        return true;
    }
}
```

### Example 2: Check whether a player is inside the danger zone when receiving movement data

When the server receives a movement packet (such as `MovementDataPayload`) during Red Light, check whether the player is still inside the danger sector before accumulating movement or evaluating eliminations:

```java
package com.example.greenred.game;

import lebiu.sectorapi.api.Sector;
import lebiu.sectorapi.api.SectorApi;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;

public final class MovementZoneCheck {
    public static final String DANGER_SECTOR_ID = "green_red_light_danger";

    private MovementZoneCheck() {}

    /**
     * Call this inside your server-side movement packet handler or server tick
     * before applying Red Light elimination penalties.
     */
    public static boolean isPlayerInDangerSector(ServerPlayerEntity player) {
        // 1. Ensure the player is valid and currently in a server-side world
        if (player == null || !(player.getEntityWorld() instanceof ServerWorld world)) {
            return false;
        }

        // 2. Look up the sector by dimension RegistryKey and unique ID
        Optional<Sector> sectorOpt = SectorApi.getInstance().getSector(world.getRegistryKey(), DANGER_SECTOR_ID);
        if (sectorOpt.isEmpty()) {
            // Safe fallback if the admin hasn't defined the zone yet
            return false;
        }

        // 3. Check if the player's current BlockPos falls within [min, max] bounds
        BlockPos pos = player.getBlockPos();
        return sectorOpt.get().contains(pos);
    }
}
```

### Example 3: Filter active contestants by combining the sector with `PlayerPredicates`

When applying round logic or monitoring players in a match, filter out spectators or target survival players inside the sector:

```java
package com.example.greenred.game;

import lebiu.sectorapi.api.Sector;
import lebiu.sectorapi.api.SectorApi;
import lebiu.sectorapi.utils.PlayerPredicates;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public final class ActiveContestantsFilter {
    public static final String DANGER_SECTOR_ID = "green_red_light_danger";

    // Combine built-in Sector API predicates so only active Survival players are targeted
    private static final Predicate<ServerPlayerEntity> SURVIVAL_NON_SPECTATOR =
            player -> PlayerPredicates.and(
                    PlayerPredicates.isSurvival(),
                    PlayerPredicates.isNotSpectator()
            ).test(player);

    private ActiveContestantsFilter() {}

    /**
     * Returns all active contestants currently standing inside the danger zone.
     * Useful for round start checks, timers, or winner detection.
     */
    public static List<ServerPlayerEntity> getContestantsInSector(MinecraftServer server, ServerWorld world) {
        // 1. Fetch the registered sector for the target dimension
        Optional<Sector> sectorOpt = SectorApi.getInstance().getSector(world.getRegistryKey(), DANGER_SECTOR_ID);
        if (sectorOpt.isEmpty()) {
            return List.of();
        }
        Sector sector = sectorOpt.get();

        // 2. Filter online players by world, gamemode predicate, and spatial bounds
        return server.getPlayerManager().getPlayerList().stream()
                .filter(p -> p.getEntityWorld() == world)
                .filter(SURVIVAL_NON_SPECTATOR)
                .filter(p -> sector.contains(p.getBlockPos()))
                .toList();
    }
}
```

### Example 4: Adjust sector rules when starting or stopping a round

When starting or stopping a round, update build/break flags on the sector and sync the change:

```java
package com.example.greenred.game;

import lebiu.sectorapi.api.SectorApi;
import lebiu.sectorapi.api.SectorFlags;
import lebiu.sectorapi.net.SectorNetworking;
import lebiu.sectorapi.utils.SectorStorage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;

public final class RoundSectorRules {
    public static final String DANGER_SECTOR_ID = "green_red_light_danger";

    private RoundSectorRules() {}

    /**
     * Call this when transitioning between lobby/edit mode and an active round
     * to dynamically toggle build/break protection.
     */
    public static void lockArenaForRound(MinecraftServer server, ServerWorld world, boolean locked) {
        SectorApi.getInstance().getSector(world.getRegistryKey(), DANGER_SECTOR_ID).ifPresent(sector -> {
            // 1. Mutate the flags directly on the existing Sector instance
            sector.getFlags().setFlag(SectorFlags.ALLOW_BUILD, !locked);
            sector.getFlags().setFlag(SectorFlags.ALLOW_BREAK, !locked);

            // 2. Always persist to disk and broadcast the updated flags to clients
            SectorStorage.save(server);
            SectorNetworking.broadcastSectorSync(server, sector);
        });
    }
}
```

© 2026 Lebiu Club