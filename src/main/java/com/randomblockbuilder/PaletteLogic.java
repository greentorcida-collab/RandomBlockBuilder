package com.randomblockbuilder;

import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.EmptyBlockView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Aturan yang dipakai bersama oleh client dan server. */
public final class PaletteLogic {
    private PaletteLogic() {
    }

    /** Hanya blok penuh biasa: tanpa data NBT dan tanpa block entity. */
    public static boolean isSupported(ItemStack stack) {
        if (stack.isEmpty() || stack.hasNbt() || !(stack.getItem() instanceof BlockItem blockItem)) {
            return false;
        }
        BlockState state = blockItem.getBlock().getDefaultState();
        return !state.hasBlockEntity() && state.isFullCube(EmptyBlockView.INSTANCE, BlockPos.ORIGIN);
    }

    /** Jenis blok di palette yang saat ini bisa dipakai pemain, tanpa duplikat. */
    public static List<Item> available(PlayerEntity player, List<Identifier> palette) {
        List<Item> result = new ArrayList<>();
        for (Identifier id : palette) {
            Item item = Registry.ITEM.getOrEmpty(id).orElse(null);
            if (item == null || result.contains(item) || !isSupported(new ItemStack(item))) {
                continue;
            }
            if (player.getAbilities().creativeMode || !findStack(player, item).isEmpty()) {
                result.add(item);
            }
        }
        return result;
    }

    /** Stack asli di inventory (utama atau tangan kiri), atau EMPTY. */
    public static ItemStack findStack(PlayerEntity player, Item item) {
        for (ItemStack stack : player.getInventory().main) {
            if (stack.isOf(item) && !stack.hasNbt()) {
                return stack;
            }
        }
        for (ItemStack stack : player.getInventory().offHand) {
            if (stack.isOf(item) && !stack.hasNbt()) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Peluang sama untuk setiap jenis blok. */
    public static Item pick(List<Item> items) {
        return items.get(ThreadLocalRandom.current().nextInt(items.size()));
    }
}
