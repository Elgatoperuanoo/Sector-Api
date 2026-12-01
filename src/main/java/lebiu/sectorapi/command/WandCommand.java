package lebiu.sectorapi.command;

import com.mojang.brigadier.CommandDispatcher;
import lebiu.sectorapi.SectorApiMod;
import lebiu.sectorapi.item.SectorWandItem;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class WandCommand {
    private WandCommand() {}

    public static void register(
            CommandDispatcher<ServerCommandSource> dispatcher,
            CommandRegistryAccess registryAccess,
            CommandManager.RegistrationEnvironment environment
    ) {
        dispatcher.register(CommandManager.literal("wand")
                .requires(source -> source.hasPermissionLevel(2))
                .executes(context -> {
                    ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                    ItemStack wand = SectorApiMod.SECTOR_WAND instanceof SectorWandItem
                            ? SectorWandItem.createStack()
                            : new ItemStack(SectorApiMod.SECTOR_WAND);

                    player.getInventory().offerOrDrop(wand);
                    player.sendMessage(Text.literal("Has recibido la Varita de Sector.")
                            .formatted(Formatting.GREEN), false);
                    return 1;
                }));
    }
}