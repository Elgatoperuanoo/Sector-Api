package lebiu.sectorapi.utils;

import lebiu.sectorapi.api.SectorApi;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class SectorProtections {
    private SectorProtections() {
    }

    public static void register() {
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (world.isClient() || hand != Hand.MAIN_HAND) {
                return ActionResult.PASS;
            }
            if (player instanceof ServerPlayerEntity serverPlayer && WandUtils.isHoldingWand(serverPlayer)) {
                WandUtils.setFirstPosition(serverPlayer, pos);
                return ActionResult.FAIL;
            }
            if (player instanceof ServerPlayerEntity serverPlayer && world instanceof ServerWorld serverWorld) {
                if (!SectorApi.getInstance().canBreak(serverPlayer, serverWorld, pos)) {
                    serverPlayer.sendMessage(Text.literal("No puedes romper bloques aquí.")
                            .formatted(Formatting.RED), true);
                    return ActionResult.FAIL;
                }
            }
            return ActionResult.PASS;
        });

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClient() || hand != Hand.MAIN_HAND) {
                return ActionResult.PASS;
            }
            BlockPos pos = hitResult.getBlockPos();
            if (player instanceof ServerPlayerEntity serverPlayer && WandUtils.isHoldingWand(serverPlayer)) {
                WandUtils.setSecondPosition(serverPlayer, pos);
                return ActionResult.SUCCESS;
            }
            if (player instanceof ServerPlayerEntity serverPlayer && world instanceof ServerWorld serverWorld) {
                if (!SectorApi.getInstance().canInteract(serverPlayer, serverWorld, pos)) {
                    serverPlayer.sendMessage(Text.literal("No puedes interactuar aquí.")
                            .formatted(Formatting.RED), true);
                    return ActionResult.FAIL;
                }
            }
            return ActionResult.PASS;
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient()) {
                return ActionResult.PASS;
            }
            if (player instanceof PlayerEntity && entity instanceof PlayerEntity && world instanceof ServerWorld serverWorld) {
                BlockPos pos = entity.getBlockPos();
                if (!SectorApi.getInstance().canPvP(serverWorld, pos)) {
                    player.sendMessage(Text.literal("El PvP está desactivado en este sector.")
                            .formatted(Formatting.RED), true);
                    return ActionResult.FAIL;
                }
            }
            return ActionResult.PASS;
        });
    }
}