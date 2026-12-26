package com.randomblockbuilder;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class RandomBlockBuilder implements ModInitializer {
    public static final String MOD_ID = "randomblockbuilder";
    public static final Identifier SETTINGS_PACKET = new Identifier(MOD_ID, "settings");
    public static final int SLOTS = 4;

    /** Pengaturan tiap pemain di sisi server. */
    private static final Map<UUID, List<Identifier>> ACTIVE = new ConcurrentHashMap<>();

    @Override
    public void onInitialize() {
        ServerPlayNetworking.registerGlobalReceiver(SETTINGS_PACKET, (server, player, handler, buf, sender) -> {
            boolean enabled = buf.readBoolean();
            int count = Math.min(Math.max(buf.readVarInt(), 0), SLOTS);
            List<Identifier> ids = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                ids.add(buf.readIdentifier());
            }
            server.execute(() -> {
                if (enabled && !ids.isEmpty()) {
                    ACTIVE.put(player.getUuid(), ids);
                } else {
                    ACTIVE.remove(player.getUuid());
                }
            });
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                ACTIVE.remove(handler.player.getUuid()));
    }

    /** Daftar palette aktif, kosong jika fitur OFF. */
    public static List<Identifier> activePalette(UUID player) {
        return ACTIVE.getOrDefault(player, List.of());
    }
}
