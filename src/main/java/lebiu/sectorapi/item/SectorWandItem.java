package lebiu.sectorapi.item;

import lebiu.sectorapi.utils.WandUtils;
import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class SectorWandItem extends Item {
    public SectorWandItem(Settings settings) {
        super(settings);
    }

    public static ItemStack createStack() {
        ItemStack stack = new ItemStack(net.minecraft.registry.Registries.ITEM.get(
                net.minecraft.util.Identifier.of("sectorapi", "wand")
        ));
        if (stack.isEmpty()) {
            stack = new ItemStack(lebiu.sectorapi.SectorApiMod.SECTOR_WAND);
        }
        NbtComponent existing = stack.get(DataComponentTypes.CUSTOM_DATA);
        NbtCompound nbt = existing != null ? existing.copyNbt() : new NbtCompound();
        nbt.putBoolean(WandUtils.TAG_IS_WAND, true);
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
        stack.set(
                DataComponentTypes.CUSTOM_NAME,
                Text.translatable("sectorapi.item.wand.name").formatted(Formatting.GOLD, Formatting.BOLD)
        );
        WandUtils.updateWandLore(stack);
        return stack;
    }

    public static void clearPlayerSelection(ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        ItemStack heldWand = WandUtils.getHeldWandStack(player);
        if (heldWand != null) {
            WandUtils.clearSelection(heldWand);
        }
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (WandUtils.isValidWandStack(stack)) {
                WandUtils.clearSelection(stack);
            }
        }
    }

    @Override
    public boolean canMine(BlockState state, World world, BlockPos pos, PlayerEntity miner) {
        return false;
    }
}