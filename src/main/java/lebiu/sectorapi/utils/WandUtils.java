package lebiu.sectorapi.utils;

import lebiu.sectorapi.api.Selection;
import lebiu.sectorapi.item.SectorWandItem;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class WandUtils {
    public static final String TAG_IS_WAND = "isSectorWand";
    private static final String TAG_HAS_POS1 = "hasPos1";
    private static final String TAG_POS1_X = "pos1_x";
    private static final String TAG_POS1_Y = "pos1_y";
    private static final String TAG_POS1_Z = "pos1_z";

    private static final String TAG_HAS_POS2 = "hasPos2";
    private static final String TAG_POS2_X = "pos2_x";
    private static final String TAG_POS2_Y = "pos2_y";
    private static final String TAG_POS2_Z = "pos2_z";

    private WandUtils() {
    }

    public static boolean isValidWandStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof SectorWandItem) {
            return true;
        }
        NbtComponent customData = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (customData == null) {
            return false;
        }
        return customData.copyNbt().getBoolean(TAG_IS_WAND);
    }

    public static boolean isHoldingWand(PlayerEntity player) {
        if (player == null) {
            return false;
        }
        return isValidWandStack(player.getStackInHand(Hand.MAIN_HAND))
                || isValidWandStack(player.getStackInHand(Hand.OFF_HAND));
    }

    @Nullable
    public static ItemStack getHeldWandStack(PlayerEntity player) {
        if (player == null) {
            return null;
        }
        ItemStack main = player.getStackInHand(Hand.MAIN_HAND);
        if (isValidWandStack(main)) {
            return main;
        }
        ItemStack off = player.getStackInHand(Hand.OFF_HAND);
        if (isValidWandStack(off)) {
            return off;
        }
        return null;
    }

    public static void ensureWandTag(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        NbtCompound nbt = getOrCreateNbt(stack);
        nbt.putBoolean(TAG_IS_WAND, true);
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
        updateWandLore(stack);
    }

    public static void setFirstPosition(ServerPlayerEntity player, BlockPos pos) {
        ItemStack stack = getHeldWandStack(player);
        if (!isValidWandStack(stack)) {
            return;
        }
        NbtCompound nbt = getOrCreateNbt(stack);
        nbt.putBoolean(TAG_IS_WAND, true);
        nbt.putBoolean(TAG_HAS_POS1, true);
        nbt.putInt(TAG_POS1_X, pos.getX());
        nbt.putInt(TAG_POS1_Y, pos.getY());
        nbt.putInt(TAG_POS1_Z, pos.getZ());
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));

        updateWandLore(stack);
        player.sendMessage(
                Text.translatable("sectorapi.selection.pos1", pos.getX(), pos.getY(), pos.getZ())
                        .formatted(Formatting.AQUA),
                true
        );
    }

    public static void setSecondPosition(ServerPlayerEntity player, BlockPos pos) {
        ItemStack stack = getHeldWandStack(player);
        if (!isValidWandStack(stack)) {
            return;
        }
        NbtCompound nbt = getOrCreateNbt(stack);
        nbt.putBoolean(TAG_IS_WAND, true);
        nbt.putBoolean(TAG_HAS_POS2, true);
        nbt.putInt(TAG_POS2_X, pos.getX());
        nbt.putInt(TAG_POS2_Y, pos.getY());
        nbt.putInt(TAG_POS2_Z, pos.getZ());
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));

        updateWandLore(stack);
        player.sendMessage(
                Text.translatable("sectorapi.selection.pos2", pos.getX(), pos.getY(), pos.getZ())
                        .formatted(Formatting.GOLD),
                true
        );
    }

    public static Optional<BlockPos> getFirstPosition(ItemStack stack) {
        if (!isValidWandStack(stack)) {
            return Optional.empty();
        }
        NbtCompound nbt = getNbt(stack);
        if (nbt == null || !nbt.getBoolean(TAG_HAS_POS1)) {
            return Optional.empty();
        }
        return Optional.of(new BlockPos(
                nbt.getInt(TAG_POS1_X),
                nbt.getInt(TAG_POS1_Y),
                nbt.getInt(TAG_POS1_Z)
        ));
    }

    public static Optional<BlockPos> getSecondPosition(ItemStack stack) {
        if (!isValidWandStack(stack)) {
            return Optional.empty();
        }
        NbtCompound nbt = getNbt(stack);
        if (nbt == null || !nbt.getBoolean(TAG_HAS_POS2)) {
            return Optional.empty();
        }
        return Optional.of(new BlockPos(
                nbt.getInt(TAG_POS2_X),
                nbt.getInt(TAG_POS2_Y),
                nbt.getInt(TAG_POS2_Z)
        ));
    }

    public static Optional<Selection> getSelection(ItemStack stack) {
        Optional<BlockPos> p1 = getFirstPosition(stack);
        Optional<BlockPos> p2 = getSecondPosition(stack);
        if (p1.isEmpty() || p2.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Selection(p1.get(), p2.get()));
    }

    public static Optional<Selection> getPlayerSelection(PlayerEntity player) {
        ItemStack wand = getHeldWandStack(player);
        return wand != null ? getSelection(wand) : Optional.empty();
    }

    public static void clearSelection(ItemStack stack) {
        if (!isValidWandStack(stack)) {
            return;
        }
        NbtCompound nbt = getOrCreateNbt(stack);
        nbt.remove(TAG_HAS_POS1);
        nbt.remove(TAG_POS1_X);
        nbt.remove(TAG_POS1_Y);
        nbt.remove(TAG_POS1_Z);
        nbt.remove(TAG_HAS_POS2);
        nbt.remove(TAG_POS2_X);
        nbt.remove(TAG_POS2_Y);
        nbt.remove(TAG_POS2_Z);
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
        updateWandLore(stack);
    }

    public static void updateWandLore(ItemStack stack) {
        if (!isValidWandStack(stack)) {
            return;
        }
        List<Text> lines = new ArrayList<>();
        lines.add(Text.translatable("sectorapi.item.wand.lore.1").formatted(Formatting.GRAY));
        lines.add(Text.translatable("sectorapi.item.wand.lore.2").formatted(Formatting.GRAY));

        Optional<BlockPos> p1 = getFirstPosition(stack);
        Optional<BlockPos> p2 = getSecondPosition(stack);

        lines.add(p1.map(pos -> Text.translatable("sectorapi.item.wand.pos1", pos.getX(), pos.getY(), pos.getZ())
                        .formatted(Formatting.AQUA))
                .orElseGet(() -> Text.translatable("sectorapi.item.wand.no_pos1").formatted(Formatting.DARK_GRAY)));

        lines.add(p2.map(pos -> Text.translatable("sectorapi.item.wand.pos2", pos.getX(), pos.getY(), pos.getZ())
                        .formatted(Formatting.GOLD))
                .orElseGet(() -> Text.translatable("sectorapi.item.wand.no_pos2").formatted(Formatting.DARK_GRAY)));

        if (p1.isPresent() && p2.isPresent()) {
            long volume = new Selection(p1.get(), p2.get()).getVolume();
            lines.add(Text.translatable("sectorapi.selection.volume", volume).formatted(Formatting.GREEN));
        }

        stack.set(DataComponentTypes.LORE, new LoreComponent(lines));
    }

    @Nullable
    private static NbtCompound getNbt(ItemStack stack) {
        NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
        return data != null ? data.copyNbt() : null;
    }

    private static NbtCompound getOrCreateNbt(ItemStack stack) {
        NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
        return data != null ? data.copyNbt() : new NbtCompound();
    }
}