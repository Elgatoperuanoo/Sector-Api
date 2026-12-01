package lebiu.sectorapi.net;

import lebiu.sectorapi.SectorApiMod;
import lebiu.sectorapi.api.SectorApi;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;

public record SectorSyncPayload(
        String id,
        RegistryKey<World> worldKey,
        BlockPos pos1,
        BlockPos pos2,
        Map<String, Object> flags
) implements CustomPayload {

    public static final Id<SectorSyncPayload> ID = new Id<>(
            Identifier.of(SectorApiMod.MOD_ID, "sector_sync")
    );

    private static final PacketCodec<PacketByteBuf, Map<String, Object>> FLAGS_CODEC = new PacketCodec<>() {
        @Override
        public Map<String, Object> decode(PacketByteBuf buf) {
            int size = buf.readVarInt();
            Map<String, Object> map = new HashMap<>(size);
            for (int i = 0; i < size; i++) {
                String key = buf.readString();
                byte type = buf.readByte();
                Object value = switch (type) {
                    case 1 -> buf.readBoolean();
                    case 2 -> buf.readVarInt();
                    case 3 -> buf.readDouble();
                    case 4 -> buf.readString();
                    default -> buf.readString();
                };
                map.put(key, value);
            }
            return map;
        }

        @Override
        public void encode(PacketByteBuf buf, Map<String, Object> map) {
            buf.writeVarInt(map.size());
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                buf.writeString(entry.getKey());
                Object val = entry.getValue();
                if (val instanceof Boolean b) {
                    buf.writeByte(1);
                    buf.writeBoolean(b);
                } else if (val instanceof Integer i) {
                    buf.writeByte(2);
                    buf.writeVarInt(i);
                } else if (val instanceof Double d) {
                    buf.writeByte(3);
                    buf.writeDouble(d);
                } else {
                    buf.writeByte(4);
                    buf.writeString(String.valueOf(val));
                }
            }
        }
    };

    public static final PacketCodec<PacketByteBuf, SectorSyncPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, SectorSyncPayload::id,
            RegistryKey.createPacketCodec(RegistryKeys.WORLD), SectorSyncPayload::worldKey,
            BlockPos.PACKET_CODEC, SectorSyncPayload::pos1,
            BlockPos.PACKET_CODEC, SectorSyncPayload::pos2,
            FLAGS_CODEC, SectorSyncPayload::flags,
            SectorSyncPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}