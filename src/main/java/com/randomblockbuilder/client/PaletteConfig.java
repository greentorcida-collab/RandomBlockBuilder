package com.randomblockbuilder.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.randomblockbuilder.RandomBlockBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Palette dan status ON/OFF, disimpan di config/randomblockbuilder.json. */
public final class PaletteConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("randomblockbuilder.json");

    private boolean enabled = false;
    private String[] slots = new String[RandomBlockBuilder.SLOTS];

    public static PaletteConfig load() {
        PaletteConfig config = null;
        try {
            if (Files.exists(FILE)) {
                config = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), PaletteConfig.class);
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[RandomBlockBuilder] Config rusak, memakai default: " + e);
        }
        if (config == null) {
            config = new PaletteConfig();
        }
        config.slots = config.slots == null
                ? new String[RandomBlockBuilder.SLOTS]
                : Arrays.copyOf(config.slots, RandomBlockBuilder.SLOTS);
        return config;
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[RandomBlockBuilder] Gagal menyimpan config: " + e);
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void toggle() {
        enabled = !enabled;
    }

    public Identifier get(int slot) {
        return slots[slot] == null ? null : Identifier.tryParse(slots[slot]);
    }

    public void set(int slot, Identifier id) {
        slots[slot] = id == null ? null : id.toString();
    }

    public boolean contains(Identifier id) {
        for (int i = 0; i < slots.length; i++) {
            if (id.equals(get(i))) {
                return true;
            }
        }
        return false;
    }

    public void clear() {
        Arrays.fill(slots, null);
    }

    public List<Identifier> ids() {
        List<Identifier> ids = new ArrayList<>();
        for (int i = 0; i < slots.length; i++) {
            Identifier id = get(i);
            if (id != null && !ids.contains(id)) {
                ids.add(id);
            }
        }
        return ids;
    }
}
