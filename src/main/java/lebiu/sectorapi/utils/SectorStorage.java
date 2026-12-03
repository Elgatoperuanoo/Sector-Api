package lebiu.sectorapi.utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import lebiu.sectorapi.SectorApiMod;
import lebiu.sectorapi.api.Sector;
import lebiu.sectorapi.api.SectorApi;
import lebiu.sectorapi.api.SectorFlags;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SectorStorage {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<SavedSector>>() {}.getType();

    private SectorStorage() {
    }

    public static Path getStorageFile(MinecraftServer server) {
        return server.getSavePath(WorldSavePath.ROOT)
                .resolve(SectorApiMod.MOD_ID)
                .resolve("sectors.json");
    }

    public static void save(MinecraftServer server) {
        save(server, false);
    }

    public static void save(MinecraftServer server, boolean allowEmptyOverwrite) {
        if (server == null) {
            SectorApiMod.LOGGER.warn("No se pudo guardar sectors.json: MinecraftServer es null.");
            return;
        }
        try {
            Path file = getStorageFile(server);
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }

            List<SavedSector> serialized = new ArrayList<>();
            for (Sector sector : SectorApi.getInstance().getAllSectors()) {
                if (sector == null || sector.getId() == null) {
                    continue;
                }
                BlockPos p1 = sector.getPos1();
                BlockPos p2 = sector.getPos2();
                if (p1 == null || p2 == null) {
                    SectorApiMod.LOGGER.warn("Sector '{}' omitido al guardar por tener pos1 o pos2 null.", sector.getId());
                    continue;
                }

                RegistryKey<World> worldKey = sector.getWorldKey();
                String dimension = worldKey != null
                        ? worldKey.getValue().toString()
                        : World.OVERWORLD.getValue().toString();

                Map<String, Object> flagsMap = sector.getFlags() != null
                        ? new LinkedHashMap<>(sector.getFlags().getAllFlags())
                        : new LinkedHashMap<>();

                serialized.add(new SavedSector(
                        sector.getId(),
                        dimension,
                        p1.getX(), p1.getY(), p1.getZ(),
                        p2.getX(), p2.getY(), p2.getZ(),
                        flagsMap
                ));
            }

            if (serialized.isEmpty() && !allowEmptyOverwrite && hasExistingSectorData(file)) {
                SectorApiMod.LOGGER.warn(
                        "Se omitió sobrescribir {} con una lista vacía porque el archivo existente ya contiene sectores.",
                        file
                );
                return;
            }

            try (Writer writer = Files.newBufferedWriter(
                    file,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE
            )) {
                GSON.toJson(serialized, LIST_TYPE, writer);
            }

            SectorApiMod.LOGGER.info("Guardados {} sectores en {}.", serialized.size(), file);
        } catch (Exception e) {
            SectorApiMod.LOGGER.error("Error al guardar sectores en disco", e);
        }
    }

    private static boolean hasExistingSectorData(Path file) {
        if (file == null || !Files.exists(file)) {
            return false;
        }
        try {
            if (Files.size(file) == 0L) {
                return false;
            }
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                List<SavedSector> existing = GSON.fromJson(reader, LIST_TYPE);
                return existing != null && !existing.isEmpty();
            }
        } catch (Exception e) {
            SectorApiMod.LOGGER.warn("No se pudo leer {} para verificar datos existentes antes de guardar.", file, e);
            return true;
        }
    }

    public static void load(MinecraftServer server) {
        if (server == null) {
            return;
        }
        Path file = getStorageFile(server);
        if (!Files.exists(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            List<SavedSector> loaded = GSON.fromJson(reader, LIST_TYPE);
            if (loaded == null) {
                return;
            }
            for (SavedSector data : loaded) {
                if (data == null || data.id() == null || data.id().isBlank()) {
                    continue;
                }
                Identifier dimId = data.dimension() != null
                        ? Identifier.tryParse(data.dimension())
                        : World.OVERWORLD.getValue();
                RegistryKey<World> worldKey = RegistryKey.of(
                        RegistryKeys.WORLD,
                        dimId != null ? dimId : World.OVERWORLD.getValue()
                );

                BlockPos pos1 = new BlockPos(data.x1(), data.y1(), data.z1());
                BlockPos pos2 = new BlockPos(data.x2(), data.y2(), data.z2());

                SectorFlags flags = new SectorFlags();
                if (data.flags() != null) {
                    flags.updateFrom(data.flags());
                }

                SectorApi.getInstance().registerSector(data.id(), worldKey, pos1, pos2, flags);
            }
        } catch (Exception e) {
            SectorApiMod.LOGGER.error("Error al cargar sectores desde disco", e);
        }
    }

    public record SavedSector(
            String id,
            String dimension,
            int x1, int y1, int z1,
            int x2, int y2, int z2,
            Map<String, Object> flags
    ) {}
}