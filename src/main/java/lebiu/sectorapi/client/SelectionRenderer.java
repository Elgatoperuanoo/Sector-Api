package lebiu.sectorapi.client;

import com.mojang.blaze3d.systems.RenderSystem;
import lebiu.sectorapi.api.Sector;
import lebiu.sectorapi.api.Selection;
import lebiu.sectorapi.utils.WandUtils;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Optional;

@Environment(EnvType.CLIENT)
public final class SelectionRenderer {
    private static boolean registered = false;

    private SelectionRenderer() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        WorldRenderEvents.AFTER_TRANSLUCENT.register(SelectionRenderer::renderSelection);
    }

    private static void renderSelection(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) {
            return;
        }

        MatrixStack matrices = context.matrixStack();
        if (matrices == null) {
            return;
        }

        VertexConsumer lines = context.consumers() != null
                ? context.consumers().getBuffer(RenderLayer.getLines())
                : null;
        if (lines == null) {
            return;
        }

        Vec3d cameraPos = context.camera().getPos();
        matrices.push();
        matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);

        ClientSectorManager sectorManager = ClientSectorManager.getInstance();
        if (sectorManager.isDebugEnabled()) {
            renderDebugSectors(matrices, lines, client.world.getRegistryKey(), sectorManager);
        }

        if (WandUtils.isHoldingWand(client.player)) {
            ItemStack wand = WandUtils.getHeldWandStack(client.player);
            if (wand != null) {
                renderWandSelection(matrices, lines, wand);
            }
        }

        RenderSystem.lineWidth(1.0F);
        matrices.pop();
    }

    private static void renderDebugSectors(
            MatrixStack matrices,
            VertexConsumer lines,
            RegistryKey<World> currentWorldKey,
            ClientSectorManager sectorManager
    ) {
        RenderSystem.lineWidth(2.0F);
        for (Sector sector : sectorManager.getAllSectors()) {
            if (sector == null || !currentWorldKey.equals(sector.getWorldKey())) {
                continue;
            }
            Box sectorBox = new Box(
                    sector.getMinX(),
                    sector.getMinY(),
                    sector.getMinZ(),
                    sector.getMaxX() + 1.0,
                    sector.getMaxY() + 1.0,
                    sector.getMaxZ() + 1.0
            );
            if (sectorManager.isSectorActive(sector.getId())) {
                WorldRenderer.drawBox(matrices, lines, sectorBox, 1.0F, 0.55F, 0.1F, 1.0F);
            } else {
                WorldRenderer.drawBox(matrices, lines, sectorBox, 0.1F, 1.0F, 0.45F, 0.9F);
            }
        }
    }

    private static void renderWandSelection(MatrixStack matrices, VertexConsumer lines, ItemStack wand) {
        Optional<Selection> fullSelection = WandUtils.getSelection(wand);
        RenderSystem.lineWidth(2.5F);

        if (fullSelection.isPresent()) {
            Selection sel = fullSelection.get();
            BlockPos min = sel.getMinimumPoint();
            BlockPos max = sel.getMaximumPoint();

            Box fullBox = new Box(
                    min.getX(), min.getY(), min.getZ(),
                    max.getX() + 1.0, max.getY() + 1.0, max.getZ() + 1.0
            );
            WorldRenderer.drawBox(matrices, lines, fullBox, 1.0F, 0.85F, 0.1F, 1.0F);

            Box p1Box = new Box(sel.getPos1()).expand(0.004);
            WorldRenderer.drawBox(matrices, lines, p1Box, 0.1F, 0.9F, 1.0F, 1.0F);

            Box p2Box = new Box(sel.getPos2()).expand(0.004);
            WorldRenderer.drawBox(matrices, lines, p2Box, 1.0F, 0.55F, 0.1F, 1.0F);
        } else {
            WandUtils.getFirstPosition(wand).ifPresent(p1 -> {
                Box b1 = new Box(p1).expand(0.004);
                WorldRenderer.drawBox(matrices, lines, b1, 0.1F, 0.9F, 1.0F, 1.0F);
            });
            WandUtils.getSecondPosition(wand).ifPresent(p2 -> {
                Box b2 = new Box(p2).expand(0.004);
                WorldRenderer.drawBox(matrices, lines, b2, 1.0F, 0.55F, 0.1F, 1.0F);
            });
        }
    }
}