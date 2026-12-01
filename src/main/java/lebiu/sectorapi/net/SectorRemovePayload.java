package lebiu.sectorapi.net;

import lebiu.sectorapi.SectorApiMod;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

public record SectorRemovePayload(
        String id,
        RegistryKey<World> worldKey
) implements CustomPayload {

    public static final Id<SectorRemovePayload> ID = new Id<>(
            Identifier.of(SectorApiMod.MOD_ID, "sector_remove")
    );

    public static final PacketCodec<PacketByteBuf, SectorRemovePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, SectorRemovePayload::id,
            RegistryKey.createPacketCodec(RegistryKeys.WORLD), SectorRemovePayload::worldKey,
            SectorRemovePayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}