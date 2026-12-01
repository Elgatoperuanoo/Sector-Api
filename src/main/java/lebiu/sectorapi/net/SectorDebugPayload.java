package lebiu.sectorapi.net;

import lebiu.sectorapi.SectorApiMod;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SectorDebugPayload(boolean enabled) implements CustomPayload {
    public static final Id<SectorDebugPayload> ID = new Id<>(
            Identifier.of(SectorApiMod.MOD_ID, "debug_toggle")
    );

    public static final PacketCodec<PacketByteBuf, SectorDebugPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOL, SectorDebugPayload::enabled,
            SectorDebugPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}