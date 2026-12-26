package com.randomblockbuilder.client;

import com.randomblockbuilder.PaletteLogic;
import com.randomblockbuilder.RandomBlockBuilder;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;

/**
 * Ketuk blok di inventory: masuk slot kosong. Seret ke slot: isi slot itu.
 * Ketuk slot terisi: hapus. Item tidak pernah dipindahkan dari inventory.
 */
public class RandomBlockScreen extends Screen {
    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 206;

    private int left;
    private int top;
    private ButtonWidget toggle;
    private ItemStack dragged = ItemStack.EMPTY;
    private int draggedFrom = -1;
    private Text message;

    public RandomBlockScreen() {
        super(new TranslatableText("rbb.title"));
    }

    @Override
    protected void init() {
        left = (width - PANEL_WIDTH) / 2;
        top = (height - PANEL_HEIGHT) / 2;
        toggle = addDrawableChild(new ButtonWidget(left + 8, top + 62, 160, 20, toggleText(), b -> {
            RandomBlockBuilderClient.config().toggle();
            RandomBlockBuilderClient.saveAndSync();
            toggle.setMessage(toggleText());
        }));
        addDrawableChild(new ButtonWidget(left + 8, top + 180, 76, 20, new TranslatableText("rbb.clear"), b -> {
            RandomBlockBuilderClient.config().clear();
            RandomBlockBuilderClient.saveAndSync();
            message = null;
        }));
        addDrawableChild(new ButtonWidget(left + 92, top + 180, 76, 20, new TranslatableText("rbb.back"), b ->
                client.setScreen(new InventoryScreen(client.player))));
    }

    private Text toggleText() {
        return new TranslatableText(RandomBlockBuilderClient.config().isEnabled()
                ? "rbb.toggle.on" : "rbb.toggle.off");
    }

    private int paletteX(int slot) {
        return left + 69 + (slot % 2) * 20;
    }

    private int paletteY(int slot) {
        return top + 19 + (slot / 2) * 20;
    }

    private int inventoryX(int index) {
        return left + 8 + (index % 9) * 18;
    }

    private int inventoryY(int index) {
        // Indeks 0-8 adalah hotbar, digambar paling bawah seperti vanilla.
        return index < 9 ? top + 156 : top + 98 + (index / 9 - 1) * 18;
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y) {
        return mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18;
    }

    private int paletteAt(double mouseX, double mouseY) {
        for (int i = 0; i < RandomBlockBuilder.SLOTS; i++) {
            if (inside(mouseX, mouseY, paletteX(i), paletteY(i))) {
                return i;
            }
        }
        return -1;
    }

    private int inventoryAt(double mouseX, double mouseY) {
        for (int i = 0; i < 36; i++) {
            if (inside(mouseX, mouseY, inventoryX(i), inventoryY(i))) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int slot = paletteAt(mouseX, mouseY);
        if (slot >= 0) {
            RandomBlockBuilderClient.config().set(slot, null);
            RandomBlockBuilderClient.saveAndSync();
            message = null;
            return true;
        }
        int index = inventoryAt(mouseX, mouseY);
        if (index >= 0) {
            ItemStack stack = client.player.getInventory().main.get(index);
            if (!stack.isEmpty()) {
                dragged = stack.copy();
                draggedFrom = index;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (!dragged.isEmpty()) {
            int slot = paletteAt(mouseX, mouseY);
            boolean tapped = inventoryAt(mouseX, mouseY) == draggedFrom;
            if (slot >= 0 || tapped) {
                add(dragged, slot);
            }
            dragged = ItemStack.EMPTY;
            draggedFrom = -1;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void add(ItemStack stack, int slot) {
        PaletteConfig config = RandomBlockBuilderClient.config();
        Identifier id = Registry.ITEM.getId(stack.getItem());
        if (!PaletteLogic.isSupported(stack)) {
            message = new TranslatableText("rbb.unsupported");
            return;
        }
        if (config.contains(id)) {
            message = new TranslatableText("rbb.duplicate");
            return;
        }
        for (int i = 0; slot < 0 && i < RandomBlockBuilder.SLOTS; i++) {
            if (config.get(i) == null) {
                slot = i;
            }
        }
        if (slot < 0) {
            message = new TranslatableText("rbb.full");
            return;
        }
        config.set(slot, id);
        RandomBlockBuilderClient.saveAndSync();
        message = null;
    }

    private ItemStack paletteStack(int slot) {
        Identifier id = RandomBlockBuilderClient.config().get(slot);
        return id == null ? ItemStack.EMPTY
                : Registry.ITEM.getOrEmpty(id).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    private void drawSlot(MatrixStack matrices, int x, int y, int mouseX, int mouseY) {
        fill(matrices, x, y, x + 18, y + 18, 0xFF373737);
        fill(matrices, x + 1, y + 1, x + 17, y + 17, inside(mouseX, mouseY, x, y) ? 0xFFC5C5C5 : 0xFF8B8B8B);
    }

    private Text statusText() {
        PaletteConfig config = RandomBlockBuilderClient.config();
        if (!ClientPlayNetworking.canSend(RandomBlockBuilder.SETTINGS_PACKET)) {
            return new TranslatableText("rbb.status.no_server");
        }
        if (!config.isEnabled()) {
            return new TranslatableText("rbb.status.off");
        }
        if (config.ids().isEmpty()) {
            return new TranslatableText("rbb.status.empty");
        }
        return new TranslatableText("rbb.status.active", config.ids().size());
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        renderBackground(matrices);
        fill(matrices, left - 1, top - 1, left + PANEL_WIDTH + 1, top + PANEL_HEIGHT + 1, 0xFF000000);
        fill(matrices, left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xFFC6C6C6);
        textRenderer.draw(matrices, title, left + (PANEL_WIDTH - textRenderer.getWidth(title)) / 2.0F,
                top + 6, 0x404040);

        for (int i = 0; i < RandomBlockBuilder.SLOTS; i++) {
            drawSlot(matrices, paletteX(i), paletteY(i), mouseX, mouseY);
        }
        for (int i = 0; i < 36; i++) {
            drawSlot(matrices, inventoryX(i), inventoryY(i), mouseX, mouseY);
        }

        super.render(matrices, mouseX, mouseY, delta);

        Text status = message != null ? message : statusText();
        boolean on = RandomBlockBuilderClient.config().isEnabled() && message == null;
        textRenderer.draw(matrices, status, left + (PANEL_WIDTH - textRenderer.getWidth(status)) / 2.0F,
                top + 86, on ? 0x1B6E1B : 0x803030);

        ItemStack hovered = ItemStack.EMPTY;
        for (int i = 0; i < RandomBlockBuilder.SLOTS; i++) {
            ItemStack stack = paletteStack(i);
            itemRenderer.renderInGuiWithOverrides(stack, paletteX(i) + 1, paletteY(i) + 1);
            if (inside(mouseX, mouseY, paletteX(i), paletteY(i))) {
                hovered = stack;
            }
        }
        for (int i = 0; i < 36; i++) {
            ItemStack stack = client.player.getInventory().main.get(i);
            itemRenderer.renderInGuiWithOverrides(stack, inventoryX(i) + 1, inventoryY(i) + 1);
            itemRenderer.renderGuiItemOverlay(textRenderer, stack, inventoryX(i) + 1, inventoryY(i) + 1);
            if (inside(mouseX, mouseY, inventoryX(i), inventoryY(i))) {
                hovered = stack;
            }
        }

        if (!dragged.isEmpty()) {
            itemRenderer.zOffset = 200.0F;
            itemRenderer.renderInGuiWithOverrides(dragged, mouseX - 8, mouseY - 8);
            itemRenderer.zOffset = 0.0F;
        } else if (!hovered.isEmpty()) {
            renderTooltip(matrices, hovered, mouseX, mouseY);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
