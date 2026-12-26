package com.randomblockbuilder.client;

import com.randomblockbuilder.PaletteLogic;
import com.randomblockbuilder.RandomBlockBuilder;
import com.randomblockbuilder.mixin.client.HandledScreenAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.C2SPlayChannelEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.Identifier;

import java.util.List;

public class RandomBlockBuilderClient implements ClientModInitializer {
    private static PaletteConfig config;
    private static boolean warnedEmpty;

    @Override
    public void onInitializeClient() {
        config = PaletteConfig.load();

        // Kirim pengaturan begitu server menyatakan mendukung channel mod ini.
        C2SPlayChannelEvents.REGISTER.register((handler, sender, client, channels) -> {
            if (channels.contains(RandomBlockBuilder.SETTINGS_PACKET)) {
                client.execute(RandomBlockBuilderClient::sync);
            }
        });

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof InventoryScreen || screen instanceof CreativeInventoryScreen) {
                addButton((HandledScreen<?>) screen);
            }
        });
    }

    private static void addButton(HandledScreen<?> screen) {
        PaletteButton button = new PaletteButton(screen);
        position(screen, button);
        Screens.getButtons(screen).add(button);
        // Buku resep menggeser inventory tanpa membuat ulang layar.
        ScreenEvents.beforeRender(screen).register((s, matrices, mouseX, mouseY, delta) ->
                position(screen, button));
    }

    private static void position(Screen screen, PaletteButton button) {
        HandledScreenAccessor access = (HandledScreenAccessor) screen;
        boolean bookOpen = screen instanceof InventoryScreen inventory
                && inventory.getRecipeBookWidget().isOpen();
        int x;
        int y;
        if (bookOpen) {
            x = access.rbb$getX() + access.rbb$getBackgroundWidth() + 4;
            y = access.rbb$getY() + access.rbb$getBackgroundHeight() - 20;
        } else {
            x = access.rbb$getX() - 24;
            y = access.rbb$getY() + 4;
        }
        button.x = Math.max(0, Math.min(x, screen.width - 20));
        button.y = Math.max(0, Math.min(y, screen.height - 20));
    }

    public static PaletteConfig config() {
        return config;
    }

    public static void saveAndSync() {
        warnedEmpty = false;
        config.save();
        sync();
    }

    private static void sync() {
        if (!ClientPlayNetworking.canSend(RandomBlockBuilder.SETTINGS_PACKET)) {
            return;
        }
        PacketByteBuf buf = PacketByteBufs.create();
        List<Identifier> ids = config.ids();
        buf.writeBoolean(config.isEnabled());
        buf.writeVarInt(ids.size());
        ids.forEach(buf::writeIdentifier);
        ClientPlayNetworking.send(RandomBlockBuilder.SETTINGS_PACKET, buf);
    }

    public static boolean serverWillRandomize(PlayerEntity player, ItemStack held) {
        if (player == null || !config.isEnabled() || config.ids().isEmpty()
                || !PaletteLogic.isSupported(held)
                || !ClientPlayNetworking.canSend(RandomBlockBuilder.SETTINGS_PACKET)) {
            return false;
        }
        if (PaletteLogic.available(player, config.ids()).isEmpty()) {
            if (!warnedEmpty) {
                player.sendMessage(new TranslatableText("rbb.out_of_blocks"), true);
                warnedEmpty = true;
            }
            return false;
        }
        warnedEmpty = false;
        return true;
    }
}
