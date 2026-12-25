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
 * button on both NeoForge versions. Every editable item has its own "Default"
 * button that resets only that item; the values are saved with Save & Close.
 */
public final class SpawnConfigScreen extends Screen {
    private static final String DEFAULT_MAX_MONSTERS = "70";
    private static final String DEFAULT_MULTIPLIER = "1.00";
    private static final String DEFAULT_RANGE = "128";
    private static final String DEFAULT_WEIGHT = "10";
    private static final String DEFAULT_GROUP_COUNT = "1";

    private final Screen parent;
    private final List<Label> labels = new ArrayList<>();
    private SpawnConfig draft;
    private int statusY;
    private String status = "";

    private EditBox maxMonstersBox;
    private EditBox spawnRateBox;
    private EditBox spawnCountBox;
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
        int editWidth = 246;
        int resetWidth = 60;

        this.enabledButton = this.addRenderableWidget(
                Button.builder(enabledText(), button -> {
                    this.draft.enabled = !this.draft.enabled;
                    button.setMessage(enabledText());
                }).bounds(left, y, editWidth, 20).build());
        this.addRenderableWidget(Button.builder(defaultLabel(false), button -> {
            this.draft.enabled = true;
            this.enabledButton.setMessage(enabledText());
        }).bounds(left + editWidth + 4, y, resetWidth, 20).build());
        y += 27;

        this.maxMonstersBox = addField("screen.adjustablemobspawning.max_monsters",
                Integer.toString(draft.maxMonstersPerPlayer), DEFAULT_MAX_MONSTERS, left, y, editWidth, 6, resetWidth);
        y += rowH;
        this.spawnRateBox = addField("screen.adjustablemobspawning.spawn_rate",
                String.format(Locale.ROOT, "%.2f", draft.spawnRate), DEFAULT_MULTIPLIER,
                left, y, editWidth, 16, resetWidth);
        y += rowH;
        this.spawnCountBox = addField("screen.adjustablemobspawning.spawn_count",
                String.format(Locale.ROOT, "%.2f", draft.spawnCountMultiplier), DEFAULT_MULTIPLIER,
                left, y, editWidth, 16, resetWidth);
        y += rowH;
        this.rangeBox = addField("screen.adjustablemobspawning.spawn_range",
                Integer.toString(draft.spawnRangeBlocks), DEFAULT_RANGE, left, y, editWidth, 8, resetWidth);
        y += rowH;
        this.disabledBox = addField("screen.adjustablemobspawning.disabled_mobs",
                String.join(", ", draft.disabledMobs), "", left, y, editWidth, 512, resetWidth);
        y += rowH;
        this.extraBox = addField("screen.adjustablemobspawning.extra_mobs",
                String.join(", ", draft.extraMobs), "", left, y, editWidth, 512, resetWidth);
        y += rowH;

        int smallEdit = 62;
        int smallReset = 34;
        this.extraWeightBox = addField("screen.adjustablemobspawning.extra_weight",
                Integer.toString(draft.extraMobWeight), DEFAULT_WEIGHT, left, y, smallEdit, 6, smallReset);
        this.extraMinBox = addField("screen.adjustablemobspawning.extra_min_count",
                Integer.toString(draft.extraMobMinCount), DEFAULT_GROUP_COUNT, left + 105, y, smallEdit, 5, smallReset);
        this.extraMaxBox = addField("screen.adjustablemobspawning.extra_max_count",
                Integer.toString(draft.extraMobMaxCount), DEFAULT_GROUP_COUNT, left + 210, y, smallEdit, 5, smallReset);
        y += rowH;

        int bw = 150;
        this.addRenderableWidget(Button.builder(Component.translatable("screen.adjustablemobspawning.save"),
                b -> this.saveAndClose()).bounds(left, y, bw, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.adjustablemobspawning.cancel"),
                b -> this.onClose()).bounds(left + 160, y, bw, 20).build());

        this.statusY = y + 28;
    }

    private Component defaultLabel(boolean shortLabel) {
        return Component.translatable(shortLabel
                ? "screen.adjustablemobspawning.default_short"
                : "screen.adjustablemobspawning.default");
    }

    private EditBox addField(String labelKey, String value, String defaultValue, int x, int y,
                             int editWidth, int maxLength, int resetWidth) {
        labels.add(new Label(labelKey, x, y));
        EditBox box = new EditBox(this.font, x, y + 11, editWidth, 18, Component.empty());
        box.setMaxLength(maxLength);
        box.setValue(value);
        this.addRenderableWidget(box);
        this.addRenderableWidget(Button.builder(defaultLabel(resetWidth < 50), button -> box.setValue(defaultValue))
                .bounds(x + editWidth + 4, y + 11, resetWidth, 18).build());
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
            draft.maxMonstersPerPlayer = Integer.parseInt(maxMonstersBox.getValue().trim());
            draft.spawnRate = Double.parseDouble(spawnRateBox.getValue().trim());
            draft.spawnCountMultiplier = Double.parseDouble(spawnCountBox.getValue().trim());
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
