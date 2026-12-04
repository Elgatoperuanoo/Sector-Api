# Sector API

> **Language / Idioma:** [🇺🇸 English](README.md) | **🇪🇸 Español**

**Sector API** (`lebiu.sectorapi`) es una librería y sistema de gestión de zonas/sectores para **Minecraft 1.21.1 (Fabric)**. Permite definir áreas tridimensionales con flags configurables, seleccionarlas con una varita con apariencia de vara de blaze, renderizar su contorno de selección en el cliente, proteger acciones en el mundo, persistirlas en disco (`sectors.json`) y sincronizarlas automáticamente entre servidor y clientes.

## Tabla de contenidos

* [Dónde se puede usar Sector API](#dónde-se-puede-usar-sector-api)
* [Arquitectura y para qué sirve cada componente](#arquitectura-y-para-qué-sirve-cada-componente)
* [Cómo colocar e integrar Sector API en un mod nuevo con Gradle](#cómo-colocar-e-integrar-sector-api-en-un-mod-nuevo-con-gradle)
* [Ejemplos claros tomando como referencia un mod de Luz Verde / Luz Roja](#ejemplos-claros-tomando-como-referencia-un-mod-de-luz-verde--luz-roja)

## Dónde se puede usar Sector API

* **Minijuegos y retos por zonas:** Delimitar pistas, arenas, zonas de peligro, spawn o metas, validando en el servidor si un jugador o posición está dentro del sector antes de procesar eventos o movimientos.
* **Protección y reglas de entorno:** Controlar `allow_build`, `allow_break`, `allow_interact` y `allow_pvp` (junto con `priority` cuando dos sectores se superponen) para evitar modificaciones no deseadas durante una partida o evento.
* **Administración y mapas en vivo:** Crear o ajustar áreas directamente en el mundo usando la varita (`Pos 1` y `Pos 2`), los comandos `/sector` y `/wand`, y el modo debug visual sin editar coordenadas a mano.
* **Persistencia y sincronización multijugador:** Guardar los sectores en `sectors.json` por mundo y propagar cambios al instante entre servidor y clientes.
* **Filtros de jugadores:** Combinar comprobaciones espaciales con `PlayerPredicates` (`isSurvival`, `isCreative`, `isAdventure`, `isSpectator`, `isOperator`, `hasPermissionLevel`, `and`, `or`, `not`) para aplicar reglas solo a quienes correspondan.
* **Integración con mods externos:** Registrar o consultar sectores desde otro mod (como un mod de minijuegos, gestión de roles/estado de jugadores o administración) manteniendo una única fuente de verdad para las zonas.

## Arquitectura y para qué sirve cada componente

| Componente / Paquete | Rol en el sistema | Para qué sirve | 
| ----- | ----- | ----- | 
| `lebiu.sectorapi.api.SectorApi` | Núcleo en servidor (singleton) | Registra, consulta y elimina sectores por dimensión (`RegistryKey<World>`) e `id`, y evalúa permisos/flags (`canBuild`, `canBreak`, `canInteract`, `canPvP`). También gestiona el estado de debug por jugador. | 
| `lebiu.sectorapi.api.Sector` | Modelo de zona | Representa un sector con su `id`, dimensión (`RegistryKey<World>`), esquinas (`pos1`, `pos2` o `min`/`max`), comprobación espacial (`contains(BlockPos)`), punto seguro (`getSafeCenter`) y `SectorFlags`. | 
| `lebiu.sectorapi.api.SectorFlags` | Configuración de reglas | Almacena y valida flags de comportamiento como `allow_build`, `allow_break`, `allow_interact`, `allow_pvp` y `priority` (prioridad cuando se superponen sectores). | 
| `lebiu.sectorapi.api.Selection` | Representación de selección | Calcula los puntos mínimos y máximos (`getMinimumPoint()`, `getMaximumPoint()`) y el volumen en bloques (`getVolume()`) a partir de dos esquinas. | 
| `lebiu.sectorapi.item.SectorWandItem` & `WandUtils` | Herramienta de selección | Gestiona la varita (`sectorapi:wand` con modelo de vara de blaze), guarda `pos1` y `pos2` en `DataComponentTypes.CUSTOM_DATA`, actualiza el `DataComponentTypes.LORE` con coordenadas y volumen, y limpia la selección al crear el sector. | 
| `lebiu.sectorapi.utils.SectorStorage` | Persistencia en disco | Guarda y carga los sectores desde `sectors.json` (en la carpeta raíz del mundo mediante `WorldSavePath.ROOT`) usando Gson para conservarlos tras reiniciar el servidor. | 
| `lebiu.sectorapi.utils.SectorProtections` | Eventos de protección en servidor | Escucha eventos de Fabric (`AttackBlockCallback`, `UseBlockCallback`, `AttackEntityCallback`) para asignar posiciones con la varita y bloquear rotura, interacción o PvP según los flags del sector. | 
| `lebiu.sectorapi.utils.PlayerPredicates` | Filtros reutilizables de jugadores | Proporciona predicados (`isSurvival`, `isCreative`, `isOperator`, `isSpectator`, `and`, `or`, `not`) para combinar reglas de jugadores fácilmente. | 
| `lebiu.sectorapi.net.SectorNetworking` | Sincronización de red | Envía `CustomPayload` entre servidor y cliente para sincronizar altas/actualizaciones, eliminaciones, solicitudes de sincronización y toggles de debug. | 
| `lebiu.sectorapi.client.ClientSectorManager` & `SelectionRenderer` | Estado y renderizado en cliente | Mantiene la caché local de sectores en el cliente, detecta los sectores activos en la posición del jugador y dibuja el contorno 3D de la selección en el mundo (ocultándolo al limpiar la selección). | 
| `lebiu.sectorapi.command.SectorCommand` & `WandCommand` | Comandos administrativos | Expone `/wand` y `/sector <create\|remove\|list\|info\|tp\|flag\|debug>` con autocompletado para sectores y flags, guardado inmediato en disco y limpieza de selección al crear. | 
| `assets/sectorapi/lang/en_us.json` & `es_es.json` | Archivos de idioma | Centralizan los textos traducibles mediante `Text.translatable(...)` para nombres, lore, avisos de selección y mensajes de comandos. | 

## Cómo colocar e integrar Sector API en un mod nuevo con Gradle

### 1. Colocar el `.jar` y configurar `build.gradle`

Si consumes **Sector API** como dependencia local (por ejemplo, copiando el `.jar` compilado de `sectorapi` dentro de una carpeta `libs/` en la raíz de tu nuevo mod):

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

    // Ajusta el nombre y versión del archivo según el jar en tu carpeta libs/
    modImplementation "lebiu:sectorapi:1.0.0"
}
```

> **Consejo:** Usa `modImplementation` si tu mod compila y ejecuta junto a `sectorapi` in desarrollo y producción. Si solo quieres compilar contra su API sin empaquetarlo ni forzarlo en tiempo de compilación igual que un mod normal, evalúa `modCompileOnly` junto con `fabric.mod.json`.

Después de editar `build.gradle`, refresca/sincroniza Gradle en tu IDE (IntelliJ IDEA o VS Code) y ejecuta:

```bash
./gradlew build
```

### 2. Declarar la dependencia en `fabric.mod.json`

En el `fabric.mod.json` de tu nuevo mod, añade `sectorapi` en `depends` (si es obligatoria) o en `suggests` (si es opcional):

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

### 3. Respetar el ciclo de vida del servidor, el hilo y la red

* **No consultes sectores en `onInitialize()`:** Los sectores de cada mundo se cargan desde `sectors.json` cuando el servidor inicia (`SERVER_STARTED`).
* **Ejecuta en el hilo del servidor:** Si modificas sectores o envías paquetes desde callbacks de red o tareas asíncronas, usa `server.execute(...)`.
* **Persiste y sincroniza al cambiar un sector:** Cada vez que crees, edites flags o elimines un sector desde código, llama a `SectorStorage.save(server)` y a `SectorNetworking.broadcastSectorSync(...)` o `SectorNetworking.broadcastSectorRemove(...)` para mantener el disco y los clientes sincronizados.
* **Mantén la autoridad en el servidor:** Usa los paquetes de red propios de tu mod (por ejemplo, de estado de partida, movimiento o modo vigilancia) para la UI y el cliente, pero valida siempre la pertenencia al sector y las reglas en el servidor.

## Ejemplos claros tomando como referencia un mod de Luz Verde / Luz Roja

### Ejemplo 1: Registrar o actualizar la zona de peligro desde la varita de selección

En un comando de configuración de partida (como `/greenred setregion`), puedes tomar la selección activa del jugador en la varita y registrarla como el sector de peligro del mundo, guardándola en `sectors.json` y sincronizándola con los clientes:

```java
package com.ejemplo.greenred.zone;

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
    // ID único del sector que usarás en todo tu mod para consultar esta zona
    public static final String DANGER_SECTOR_ID = "green_red_light_danger";

    private DangerZoneSetup() {}

    /**
     * Llama a este metodo desde tu comando de servidor (ej. /greenred setregion)
     * asegurándote de estar ejecutando en el hilo principal del servidor.
     */
    public static boolean configureFromWand(ServerPlayerEntity player, ServerWorld world, MinecraftServer server) {
        // 1. Verifica que el jugador tenga en la mano la varita de Sector API (sectorapi:wand)
        if (!WandUtils.isHoldingWand(player)) {
            player.sendMessage(Text.literal("Debes sostener la varita de sector.").formatted(Formatting.RED), false);
            return false;
        }

        // 2. Obtiene Pos 1 y Pos 2 guardados en el componente CUSTOM_DATA de la varita
        Optional<Selection> selectionOpt = WandUtils.getPlayerSelection(player);
        if (selectionOpt.isEmpty()) {
            player.sendMessage(Text.literal("Selecciona Pos 1 y Pos 2 primero.").formatted(Formatting.RED), false);
            return false;
        }

        // 3. Configura las reglas de protección y prioridad para la arena del minijuego
        Selection selection = selectionOpt.get();
        SectorFlags flags = new SectorFlags();
        flags.setFlag(SectorFlags.ALLOW_BUILD, false);     // Impide colocar bloques
        flags.setFlag(SectorFlags.ALLOW_BREAK, false);     // Impide romper bloques
        flags.setFlag(SectorFlags.ALLOW_INTERACT, true);   // Permite interactuar con botones/puertas si hace falta
        flags.setFlag(SectorFlags.ALLOW_PVP, false);       // Desactiva el PvP dentro de la arena
        flags.setFlag(SectorFlags.PRIORITY, 10);           // Prioridad mayor frente a otras zonas superpuestas

        // 4. Registra (o sobrescribe) el sector en la dimensión del mundo actual
        Sector sector = SectorApi.getInstance().registerSector(
                DANGER_SECTOR_ID,
                world.getRegistryKey(),
                selection.getMinimumPoint(),
                selection.getMaximumPoint(),
                flags
        );

        // 5. Guarda los cambios en <mundo>/sectors.json y sincroniza los límites con todos los clientes
        SectorStorage.save(server);
        SectorNetworking.broadcastSectorSync(server, sector);
        return true;
    }
}
```

### Ejemplo 2: Comprobar si un jugador está en la zona de peligro al recibir datos de movimiento

Cuando el servidor recibe un paquete de movimiento (como `MovementDataPayload`) durante la luz roja, puede verificar primero si el jugador sigue dentro del sector de peligro antes de acumular movimiento o evaluar eliminaciones:

```java
package com.ejemplo.greenred.game;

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
     * Llama a este metodo dentro de tu handler de paquetes de movimiento o tick del servidor
     * antes de aplicar penalizaciones o eliminaciones por Luz Roja.
     */
    public static boolean isPlayerInDangerSector(ServerPlayerEntity player) {
        // 1. Verifica que el jugador sea válido y esté en un mundo del servidor
        if (player == null || !(player.getEntityWorld() instanceof ServerWorld world)) {
            return false;
        }

        // 2. Busca el sector por la RegistryKey de la dimensión y su ID único
        Optional<Sector> sectorOpt = SectorApi.getInstance().getSector(world.getRegistryKey(), DANGER_SECTOR_ID);
        if (sectorOpt.isEmpty()) {
            // Valor seguro si el administrador aún no ha configurado la zona
            return false;
        }

        // 3. Comprueba si el BlockPos actual del jugador está dentro de los límites [min, max]
        BlockPos pos = player.getBlockPos();
        return sectorOpt.get().contains(pos);
    }
}
```

### Ejemplo 3: Filtrar participantes activos combinando el sector con `PlayerPredicates`

Al aplicar efectos de ronda o vigilar jugadores en una partida, puedes excluir espectadores o filtrar jugadores en supervivencia dentro del sector:

```java
package com.ejemplo.greenred.game;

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

    // Combina predicados integrados de Sector API para filtrar solo jugadores activos en Supervivencia
    private static final Predicate<ServerPlayerEntity> SURVIVAL_NON_SPECTATOR =
            player -> PlayerPredicates.and(
                    PlayerPredicates.isSurvival(),
                    PlayerPredicates.isNotSpectator()
            ).test(player);

    private ActiveContestantsFilter() {}

    /**
     * Devuelve todos los participantes activos que se encuentran dentro de la zona de peligro.
     * Útil para validaciones de inicio de ronda, temporizadores o detección de ganadores.
     */
    public static List<ServerPlayerEntity> getContestantsInSector(MinecraftServer server, ServerWorld world) {
        // 1. Obtiene el sector registrado para la dimensión objetivo
        Optional<Sector> sectorOpt = SectorApi.getInstance().getSector(world.getRegistryKey(), DANGER_SECTOR_ID);
        if (sectorOpt.isEmpty()) {
            return List.of();
        }
        Sector sector = sectorOpt.get();

        // 2. Filtra los jugadores conectados por mundo, predicado de modo de juego y límites espaciales
        return server.getPlayerManager().getPlayerList().stream()
                .filter(p -> p.getEntityWorld() == world)
                .filter(SURVIVAL_NON_SPECTATOR)
                .filter(p -> sector.contains(p.getBlockPos()))
                .toList();
    }
}
```

### Ejemplo 4: Ajustar reglas del sector al iniciar o detener una ronda

Al iniciar o detener una ronda, puedes actualizar las flags de construcción/rotura del sector y sincronizar el cambio:

```java
package com.ejemplo.greenred.game;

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
     * Llama a este metodo al cambiar entre modo lobby/edición y una ronda activa
     * para activar o desactivar dinámicamente la protección de bloques.
     */
    public static void lockArenaForRound(MinecraftServer server, ServerWorld world, boolean locked) {
        SectorApi.getInstance().getSector(world.getRegistryKey(), DANGER_SECTOR_ID).ifPresent(sector -> {
            // 1. Modifica las flags directamente sobre la instancia existente del Sector
            sector.getFlags().setFlag(SectorFlags.ALLOW_BUILD, !locked);
            sector.getFlags().setFlag(SectorFlags.ALLOW_BREAK, !locked);

            // 2. Persiste siempre en disco y sincroniza las flags actualizadas con los clientes
            SectorStorage.save(server);
            SectorNetworking.broadcastSectorSync(server, sector);
        });
    }
}
```

© 2026 Lebiu Club