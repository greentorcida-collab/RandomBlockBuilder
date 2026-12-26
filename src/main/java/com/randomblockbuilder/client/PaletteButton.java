package com.randomblockbuilder.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.LiteralText;
import net.minecraft.text.TranslatableText;

/** Tombol 20x20 dengan ikon blok di samping inventory. */
public class PaletteButton extends ButtonWidget {
    public PaletteButton(Screen screen) {
        super(0, 0, 20, 20, new LiteralText(""),
                button -> open(),
                (button, matrices, mouseX, mouseY) ->
                        screen.renderTooltip(matrices, new TranslatableText("rbb.title"), mouseX, mouseY));
    }

    private static void open() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) {
            client.player.closeHandledScreen();
            client.setScreen(new RandomBlockScreen());
        }
    }

    @Override
    public void renderButton(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        super.renderButton(matrices, mouseX, mouseY, delta);
        MinecraftClient.getInstance().getItemRenderer()
                .renderInGui(new ItemStack(Items.BRICKS), x + 2, y + 2);
    }
}
