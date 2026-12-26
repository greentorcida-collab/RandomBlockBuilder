package com.randomblockbuilder.mixin.client;

import com.randomblockbuilder.client.RandomBlockBuilderClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.util.ActionResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ClientPlayerInteractionManager.class)
public class ClientPlayerInteractionManagerMixin {
    @Redirect(method = "interactBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/item/ItemStack;useOnBlock(Lnet/minecraft/item/ItemUsageContext;)Lnet/minecraft/util/ActionResult;"))
    private ActionResult rbb$skipPrediction(ItemStack held, ItemUsageContext context) {
        // Jika acak aktif, server yang menentukan blok; client tidak boleh menebak.
        if (RandomBlockBuilderClient.serverWillRandomize(context.getPlayer(), held)) {
            return ActionResult.SUCCESS;
        }
        return held.useOnBlock(context);
    }
}
