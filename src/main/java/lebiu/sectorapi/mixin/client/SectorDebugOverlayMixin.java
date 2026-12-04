package lebiu.sectorapi.mixin.client;

import lebiu.sectorapi.client.ClientSectorManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Environment(EnvType.CLIENT)
@Mixin(InGameHud.class)
public abstract class SectorDebugOverlayMixin {

    @Inject(method = "render", at = @At("TAIL"))
    private void onRender(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        ClientSectorManager manager = ClientSectorManager.getInstance();
        if (!manager.isDebugEnabled()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) {
            return;
        }

        TextRenderer textRenderer = client.textRenderer;
        List<ClientSectorManager.ClientSectorEntry> activeSectors = manager.getActiveSectors();

        int x = 8;
        int y = 8;
        int width = 175;
        int lineHeight = 11;
        int linesCount = 4 + (activeSectors.isEmpty() ? 1 : activeSectors.size());
        int height = linesCount * lineHeight + 8;

        context.fill(x - 4, y - 4, x + width, y + height, 0x90000000);

        int currentY = y;
        context.drawText(
                textRenderer,
                Text.translatable("overlay.sectorapi.debug.title").formatted(Formatting.GOLD, Formatting.BOLD),
                x,
                currentY,
                0xFFFFFF,
                true
        );
        currentY += lineHeight;

        context.drawText(
                textRenderer,
                Text.translatable("overlay.sectorapi.debug.total", manager.getTotalSectors()).formatted(Formatting.GRAY),
                x,
                currentY,
                0xFFFFFF,
                true
        );
        currentY += lineHeight;

        context.drawText(
                textRenderer,
                Text.translatable("overlay.sectorapi.debug.active").formatted(Formatting.AQUA),
                x,
                currentY,
                0xFFFFFF,
                true
        );
        currentY += lineHeight;

        if (activeSectors.isEmpty()) {
            context.drawText(
                    textRenderer,
                    Text.translatable("overlay.sectorapi.debug.none").formatted(Formatting.DARK_GRAY),
                    x,
                    currentY,
                    0xFFFFFF,
                    true
            );
            currentY += lineHeight;
        } else {
            for (ClientSectorManager.ClientSectorEntry entry : activeSectors) {
                context.drawText(
                        textRenderer,
                        Text.translatable("overlay.sectorapi.debug.sector_line", entry.id(), entry.priority()).formatted(Formatting.GREEN),
                        x,
                        currentY,
                        0xFFFFFF,
                        true
                );
                currentY += lineHeight;
            }
        }

        String buildMark = manager.canBuild() ? "✔" : "✖";
        String breakMark = manager.canBreak() ? "✔" : "✖";
        String useMark = manager.canInteract() ? "✔" : "✖";

        context.drawText(
                textRenderer,
                Text.translatable("overlay.sectorapi.debug.perms", buildMark, breakMark, useMark)
                        .formatted(Formatting.YELLOW),
                x,
                currentY,
                0xFFFFFF,
                true
        );
    }
}