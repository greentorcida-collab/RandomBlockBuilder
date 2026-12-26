package com.randomblockbuilder.mixin.client;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(HandledScreen.class)
public interface HandledScreenAccessor {
    @Accessor("x")
    int rbb$getX();

    @Accessor("y")
    int rbb$getY();

    @Accessor("backgroundWidth")
    int rbb$getBackgroundWidth();

    @Accessor("backgroundHeight")
    int rbb$getBackgroundHeight();
}
