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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SectorStorage {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<SavedSector>>() {}.getType();

    private SectorStorage() {
    }

    private static Path getStorageFile(MinecraftServer server) {
        return server.getSavePath(WorldSavePath.ROOT)
                .resolve(SectorApiMod.MOD_ID)
                .resolve("sectors.json");
    }

    public static void save(MinecraftServer server) {
        if (server == null) {
            return;
        }
        try {
            Path file = getStorageFile(server);
            Files.createDirectories(file.getParent());

            List<SavedSector> serialized = new ArrayList<>();
            for (Sector sector : SectorApi.getInstance().getAllSectors()) {
                BlockPos p1 = sector.getPos1();
                BlockPos p2 = sector.getPos2();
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

            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(serialized, LIST_TYPE, writer);
            }
        } catch (Exception e) {
            SectorApiMod.LOGGER.error("Error al guardar sectores en disco", e);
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
                if (data == null || data.id() == null) {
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