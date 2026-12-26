package com.randomblockbuilder.mixin;

import com.randomblockbuilder.PaletteLogic;
import com.randomblockbuilder.RandomBlockBuilder;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

@Mixin(ServerPlayerInteractionManager.class)
public class ServerPlayerInteractionManagerMixin {
    @Redirect(method = "interactBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/item/ItemStack;useOnBlock(Lnet/minecraft/item/ItemUsageContext;)Lnet/minecraft/util/ActionResult;"))
    private ActionResult rbb$placeRandom(ItemStack held, ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        if (!(player instanceof ServerPlayerEntity serverPlayer)) {
            return held.useOnBlock(context);
        }
        List<Identifier> palette = RandomBlockBuilder.activePalette(player.getUuid());
        if (palette.isEmpty() || !PaletteLogic.isSupported(held)) {
            return held.useOnBlock(context);
        }
        List<Item> items = PaletteLogic.available(player, palette);
        if (items.isEmpty()) {
            return held.useOnBlock(context);
        }

        Item item = PaletteLogic.pick(items);
        // Survival memakai stack asli sehingga vanilla yang mengurangi 1 item, hanya jika berhasil.
        ItemStack source = player.getAbilities().creativeMode
                ? new ItemStack(item)
                : PaletteLogic.findStack(player, item);
        BlockHitResult hit = new BlockHitResult(context.getHitPos(), context.getSide(),
                context.getBlockPos(), context.hitsInsideBlock());
        ItemUsageContext randomContext = new ItemUsageContext(context.getWorld(), player,
                context.getHand(), source, hit) {
        };
        ActionResult result = source.useOnBlock(randomContext);

        if (result.isAccepted() && item instanceof BlockItem blockItem) {
            // Client tidak memprediksi pemasangan ini, jadi suaranya dikirim dari server.
            BlockSoundGroup sound = blockItem.getBlock().getDefaultState().getSoundGroup();
            serverPlayer.playSound(sound.getPlaceSound(), SoundCategory.BLOCKS,
                    (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
        }
        return result;
    }
}
