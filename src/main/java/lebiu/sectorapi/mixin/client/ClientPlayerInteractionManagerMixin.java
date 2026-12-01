package lebiu.sectorapi.mixin.client;

import lebiu.sectorapi.client.ClientSectorManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(ClientPlayerInteractionManager.class)
public abstract class ClientPlayerInteractionManagerMixin {
    private ClientPlayerEntity player;

    private boolean shouldBypassClientCheck() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.player == null || client.world == null || client.player.isCreative();
    }

    @Inject(method = "attackBlock", at = @At("HEAD"), cancellable = true)
    private void onAttackBlock(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (shouldBypassClientCheck()) {
            return;
        }
        if (!ClientSectorManager.getInstance().canBreakAt(pos)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "updateBlockBreakingProgress", at = @At("HEAD"), cancellable = true)
    private void onUpdateBlockBreakingProgress(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (shouldBypassClientCheck()) {
            return;
        }
        if (!ClientSectorManager.getInstance().canBreakAt(pos)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "interactBlock", at = @At("HEAD"), cancellable = true)
    private void onInteractBlock(
            ClientPlayerEntity player,
            Hand hand,
            BlockHitResult hitResult,
            CallbackInfoReturnable<ActionResult> cir
    ) {
        if (shouldBypassClientCheck()) {
            return;
        }
        BlockPos pos = hitResult.getBlockPos();
        ItemStack stack = player.getStackInHand(hand);
        if (stack.getItem() instanceof BlockItem) {
            if (!ClientSectorManager.getInstance().canBuildAt(pos)) {
                cir.setReturnValue(ActionResult.FAIL);
            }
        } else if (!ClientSectorManager.getInstance().canInteractAt(pos)) {
            cir.setReturnValue(ActionResult.FAIL);
        }
    }

    @Inject(method = "interactItem", at = @At("HEAD"), cancellable = true)
    private void onInteractItem(
            net.minecraft.entity.player.PlayerEntity player,
            Hand hand,
            CallbackInfoReturnable<ActionResult> cir
    ) {
        if (shouldBypassClientCheck()) {
            return;
        }
        ItemStack stack = player.getStackInHand(hand);
        if (stack.getItem() instanceof BlockItem && !ClientSectorManager.getInstance().canBuild()) {
            cir.setReturnValue(ActionResult.FAIL);
        }
    }
}