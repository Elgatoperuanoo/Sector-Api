package lebiu.sectorapi.net;

import lebiu.sectorapi.SectorApiMod;
import lebiu.sectorapi.api.SectorApi;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SectorSyncRequestPayload() implements CustomPayload {
    public static final Id<SectorSyncRequestPayload> ID = new Id<>(
            Identifier.of(SectorApiMod.MOD_ID, "sync_request")
    );

    public static final PacketCodec<PacketByteBuf, SectorSyncRequestPayload> CODEC =
            PacketCodec.unit(new SectorSyncRequestPayload());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}