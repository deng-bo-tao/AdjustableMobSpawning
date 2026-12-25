package com.adjustablemobspawning.client;

import com.adjustablemobspawning.SpawnConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Vanilla-widget config screen used by Mod Menu on Fabric and by the Config
 * button on both NeoForge versions. All values are saveable from one screen.
 */
public final class SpawnConfigScreen extends Screen {
    private final Screen parent;
    private final List<Label> labels = new ArrayList<>();
    private SpawnConfig draft;
    private int statusY;
    private String status = "";

    private EditBox spawnRateBox;
    private EditBox mobCapBox;
    private EditBox maxMonstersBox;
    private EditBox rangeBox;
    private EditBox disabledBox;
    private EditBox extraBox;
    private EditBox extraWeightBox;
    private EditBox extraMinBox;
    private EditBox extraMaxBox;
    private Button enabledButton;

    public SpawnConfigScreen(Screen parent) {
        super(Component.translatable("screen.adjustablemobspawning.title"));
        this.parent = parent;
        this.draft = SpawnConfig.get().copy();
    }

    @Override
    protected void init() {
        super.init();
        labels.clear();
        int left = this.width / 2 - 155;
        int y = Math.max(30, this.height / 2 - 140);
        int rowH = 34;
        int fieldWidth = 310;

        this.enabledButton = this.addRenderableWidget(
                Button.builder(enabledText(), button -> {
                    this.draft.enabled = !this.draft.enabled;
                    button.setMessage(enabledText());
                }).bounds(left, y, fieldWidth, 20).build());
        y += 27;

        this.maxMonstersBox = addField("screen.adjustablemobspawning.max_monsters",
                Integer.toString(draft.maxMonstersPerPlayer), left, y, fieldWidth, 6);
        y += rowH;
        this.spawnRateBox = addField("screen.adjustablemobspawning.spawn_rate",
                String.format(Locale.ROOT, "%.2f", draft.spawnRate), left, y, fieldWidth, 16);
        y += rowH;
        this.mobCapBox = addField("screen.adjustablemobspawning.mob_cap",
                String.format(Locale.ROOT, "%.2f", draft.mobCapMultiplier), left, y, fieldWidth, 16);
        y += rowH;
        this.rangeBox = addField("screen.adjustablemobspawning.spawn_range",
                Integer.toString(draft.spawnRangeBlocks), left, y, fieldWidth, 8);
        y += rowH;
        this.disabledBox = addField("screen.adjustablemobspawning.disabled_mobs",
                String.join(", ", draft.disabledMobs), left, y, fieldWidth, 512);
        y += rowH;
        this.extraBox = addField("screen.adjustablemobspawning.extra_mobs",
                String.join(", ", draft.extraMobs), left, y, fieldWidth, 512);
        y += rowH;

        this.extraWeightBox = addFieldAt("screen.adjustablemobspawning.extra_weight",
                Integer.toString(draft.extraMobWeight), left, y, 96, 6);
        this.extraMinBox = addFieldAt("screen.adjustablemobspawning.extra_min_count",
                Integer.toString(draft.extraMobMinCount), left + 110, y, 96, 5);
        this.extraMaxBox = addFieldAt("screen.adjustablemobspawning.extra_max_count",
                Integer.toString(draft.extraMobMaxCount), left + 214, y, 96, 5);
        y += rowH;

        int bw = 99;
        this.addRenderableWidget(Button.builder(Component.translatable("screen.adjustablemobspawning.save"),
                b -> this.saveAndClose()).bounds(left, y, bw, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.adjustablemobspawning.cancel"),
                b -> this.onClose()).bounds(left + 105, y, bw, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.adjustablemobspawning.reset"),
                b -> {
                    this.draft = new SpawnConfig();
                    this.draft.normalize();
                    this.status = "";
                    this.rebuildWidgets();
                }).bounds(left + 210, y, bw, 20).build());

        this.statusY = y + 28;
    }

    private EditBox addField(String labelKey, String value, int x, int y, int width, int maxLength) {
        labels.add(new Label(labelKey, x, y));
        return addFieldAtNoLabel(value, x, y + 11, width, maxLength);
    }

    private EditBox addFieldAt(String labelKey, String value, int x, int y, int width, int maxLength) {
        labels.add(new Label(labelKey, x, y));
        return addFieldAtNoLabel(value, x, y + 11, width, maxLength);
    }

    private EditBox addFieldAtNoLabel(String value, int x, int y, int width, int maxLength) {
        EditBox box = new EditBox(this.font, x, y, width, 18, Component.empty());
        box.setMaxLength(maxLength);
        box.setValue(value);
        this.addRenderableWidget(box);
        return box;
    }

    private Component enabledText() {
        return Component.translatable("screen.adjustablemobspawning.enabled")
                .append(": ")
                .append(Component.translatable(draft.enabled
                        ? "screen.adjustablemobspawning.on"
                        : "screen.adjustablemobspawning.off"));
    }

    private boolean applyFields() {
        try {
            draft.spawnRate = Double.parseDouble(spawnRateBox.getValue().trim());
            draft.mobCapMultiplier = Double.parseDouble(mobCapBox.getValue().trim());
            draft.maxMonstersPerPlayer = Integer.parseInt(maxMonstersBox.getValue().trim());
            draft.spawnRangeBlocks = Integer.parseInt(rangeBox.getValue().trim());
            draft.disabledMobs = splitList(disabledBox.getValue());
            draft.extraMobs = splitList(extraBox.getValue());
            draft.extraMobWeight = Integer.parseInt(extraWeightBox.getValue().trim());
            draft.extraMobMinCount = Integer.parseInt(extraMinBox.getValue().trim());
            draft.extraMobMaxCount = Integer.parseInt(extraMaxBox.getValue().trim());
            draft.normalize();
            return true;
        } catch (NumberFormatException e) {
            this.status = Component.translatable("screen.adjustablemobspawning.invalid_number").getString();
            return false;
        }
    }

    private static List<String> splitList(String value) {
        List<String> result = new ArrayList<>();
        for (String part : value.split("[,\\n\\r]+")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    private void saveAndClose() {
        if (!applyFields()) {
            return;
        }
        SpawnConfig.save(draft);
        this.onClose();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFF);
        for (Label label : labels) {
            guiGraphics.drawString(this.font, Component.translatable(label.key), label.x, label.y, 0xA0A0A0);
        }
        if (!status.isEmpty()) {
            guiGraphics.drawCenteredString(this.font, Component.literal(status), this.width / 2, statusY, 0xFF5555);
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private record Label(String key, int x, int y) {
    }
}
