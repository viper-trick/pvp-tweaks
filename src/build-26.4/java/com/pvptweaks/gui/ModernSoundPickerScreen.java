package com.pvptweaks.gui;

import com.pvptweaks.PvpTweaksMod;
import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.config.SoundProfile;
import com.pvptweaks.sound.CustomSoundManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class ModernSoundPickerScreen extends Screen {
    private final Screen parent;
    private final SoundProfile profile;
    private final String label;
    private final Runnable onSave;

    private SoundListWidget list;
    private EditBox searchField;
    private int tab = 0;
    private float waveAnim = 0;
    private boolean isPlaying = false;
    /** Shown next to the title when the chosen file cannot be used. */
    private String problem = "";

    public ModernSoundPickerScreen(Screen parent, SoundProfile profile, String label, Runnable onSave) {
        super(Component.literal("Sound Picker"));
        this.parent = parent;
        this.profile = profile;
        this.label = label;
        this.onSave = onSave;
    }

    @Override
    protected void init() {
        int listT = 104;
        int listB = 52;
        list = new SoundListWidget(minecraft, width - 40, height - listT - listB, listT, 36);
        list.setX(20);
        addWidget(list);
        list.refresh(tab);

        searchField = new EditBox(font, width / 2 - 100, 84, 200, 16, Component.literal("Search..."));
        searchField.setResponder(list::filter);
        addWidget(searchField);

        selectActiveSound();

        int tabW = 70;
        int tabX = width / 2 - 115;
        addRenderableWidget(
                new ModernButtonWidget(tabX, 34, tabW, 20, Component.literal("Presets"), () -> switchTab(0)));
        addRenderableWidget(
                new ModernButtonWidget(tabX + 80, 34, tabW, 20, Component.literal("Registry"), () -> switchTab(1)));
        addRenderableWidget(
                new ModernButtonWidget(tabX + 160, 34, tabW, 20, Component.literal("Custom"), () -> switchTab(2)));

        int pitchY = 60;
        addRenderableWidget(new CustomSliderWidget(width / 2 - 100, pitchY, 160, 20, "Pitch", profile.pitchPct, 0, 200,
                true, v -> profile.pitchPct = v.intValue()));
        addRenderableWidget(new ModernButtonWidget(width / 2 + 65, pitchY, 20, 20, Component.literal("↺"), () -> {
            profile.pitchPct = 100;
            rebuildWidgets();
        }));

        int btnY = height - 36;
        // seven buttons share the row, whatever the window width
        int bw = (width - 32) / 7;
        addRenderableWidget(
                new ModernButtonWidget(10 + 0 * (bw + 2), btnY, bw, 20, Component.literal("Default"), () -> {
                    profile.mode = "default";
                    onSave.run();
                    onClose();
                }));

        addRenderableWidget(
                new ModernButtonWidget(10 + 2 * (bw + 2), btnY, bw, 20, Component.literal("▶ Preview"), () -> {
                    SoundListWidget.SoundEntry selected = (SoundListWidget.SoundEntry) list.getSelected();
                    if (selected != null) previewSound(selected.id);
                }));

        addRenderableWidget(
                new ModernButtonWidget(10 + 3 * (bw + 2), btnY, bw, 20, Component.literal("§a+ Add"), () -> {
                    minecraft.setScreenAndShow(new AddSoundScreen(this));
                }));

        addRenderableWidget(new ModernButtonWidget(10 + 4 * (bw + 2), btnY, bw, 20, Component.literal("⚙ Edit"), () -> {
            SoundListWidget.SoundEntry selected = (SoundListWidget.SoundEntry) list.getSelected();
            if (selected != null && tab == 2) {
                minecraft.setScreenAndShow(new SoundEditorScreen(this, selected.name, selected.id));
            }
        }));

        addRenderableWidget(
                new ModernButtonWidget(10 + 5 * (bw + 2), btnY, bw, 20, Component.literal("✔ Apply"), () -> {
                    SoundListWidget.SoundEntry selected = (SoundListWidget.SoundEntry) list.getSelected();
                    if (selected != null) saveEntry(selected);
                }));

        addRenderableWidget(
                new ModernButtonWidget(10 + 1 * (bw + 2), btnY, bw, 20, Component.literal("§cRemove"), () -> {
                    SoundListWidget.SoundEntry selected = (SoundListWidget.SoundEntry) list.getSelected();
                    if (selected != null && tab == 2) {
                        minecraft.setScreenAndShow(new ConfirmRemoveScreen(this, () -> {
                            try {
                                Files.deleteIfExists(Path.of(selected.id));
                                String base = selected.id.replaceFirst("(?i)\\.(ogg|mp3|wav)$", "");
                                Files.deleteIfExists(Path.of(base + ".json"));
                                Files.deleteIfExists(Path.of(base + ".orig"));
                                CustomSoundManager.forget(Path.of(selected.id));
                                list.refresh(2);
                            } catch (IOException ignored) {}
                        }));
                    }
                }));
        addRenderableWidget(
                new ModernButtonWidget(10 + 6 * (bw + 2), btnY, bw, 20, Component.literal("Cancel"), this::onClose));
    }

    private void switchTab(int t) {
        this.tab = t;
        list.refresh(t);
        searchField.setValue("");
        selectActiveSound();
    }

    private void selectActiveSound() {
        if (!"preset".equals(profile.mode)) return;
        String targetId = profile.presetId;
        if (targetId == null || targetId.isEmpty()) return;

        for (SoundListWidget.SoundEntry entry : (List<SoundListWidget.SoundEntry>) (List) list.children()) {
            if (entry.id.equals(targetId)) {
                list.setSelected(entry);
                list.scrollToEntry(entry);
                return;
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void saveEntry(SoundListWidget.SoundEntry entry) {
        if (tab == 2) {
            Identifier customId = CustomSoundManager.registerCustomSound(entry.id);
            if (customId != null) {
                profile.mode = "preset";
                profile.presetId = customId.toString();
            } else {
                problem = " §r§cThis file is not a sound the game can play";
                return;
            }
        } else {
            profile.mode = "preset";
            profile.presetId = entry.id;
        }
        onSave.run();
        onClose();
    }

    private void previewSound(String idStr) {
        try {
            Identifier id = tab == 2 ? CustomSoundManager.registerCustomSound(idStr)
                    : (idStr.contains(":") ? Identifier.parse(idStr) : Identifier.withDefaultNamespace(idStr));
            if (id == null) {
                problem = " §r§cThis file is not a sound the game can play";
                return;
            }
            problem = "";
            CustomSoundManager.playPlain(id, profile.pitchPct / 100f, 1.0f);
            isPlaying = true;
            waveAnim = 0;
        } catch (Exception e) {
            PvpTweaksMod.LOGGER.error("Preview failed", e);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx) {
        int mx = ctx.mouseX();
        int my = ctx.mouseY();
        float delta = ctx.partialTicks();
        RenderUtils.drawGradientRect(ctx, 0, 0, width, height, UiPalette.GRADIENT_START, UiPalette.GRADIENT_END);
        RenderUtils.frame(ctx, 10, 10, width - 20, height - 20);
        super.extractRenderState(ctx);
        list.extractRenderState(ctx);
        searchField.extractRenderState(ctx);
        ctx.text(font, Component.literal("§l" + label + problem), 20, 16, UiStyle.highlight());
        if (isPlaying) {
            waveAnim += delta * 0.2f;
            drawSoundWave(ctx, width - 50, 25);
            if (waveAnim > 10) isPlaying = false;
        }
    }

    private void drawSoundWave(GuiGraphicsExtractor ctx, int x, int y) {
        for (int i = 0; i < 5; i++) {
            float h = (float) Math.abs(Math.sin(waveAnim + i * 0.5)) * 10;
            ctx.fill(x + i * 4, (int) (y - h / 2), x + i * 4 + 2, (int) (y + h / 2), UiStyle.highlight());
        }
    }

    /** Called by AddSoundScreen after a file has been copied to SOUNDS_DIR. */
    public void importAndApply(String absPath) {
        // The new sound is in the Custom tab
        switchTab(2);
        list.refresh(2);
        for (SoundListWidget.SoundEntry entry : (List<SoundListWidget.SoundEntry>) (List) list.children()) {
            if (entry.id.equals(absPath)) {
                list.setSelected(entry);
                saveEntry(entry); // registers + saves profile + closes
                return;
            }
        }
        // Not found in the list, so just show the tab
    }

    public void refreshCustomTab() { if (list != null && tab == 2) list.refresh(2); }

    public void selectAndSaveSound(String path) { importAndApply(path); }

    @Override
    public void onClose() { minecraft.setScreenAndShow(parent); }

    @SuppressWarnings("rawtypes")
    class SoundListWidget extends AbstractSelectionList {
        private final List<SoundEntry> all = new ArrayList<>();

        public SoundListWidget(Minecraft mc, int width, int height, int top, int entryH) {
            super(mc, width, height, top, entryH);
        }

        @Override
        protected void extractScrollbar(GuiGraphicsExtractor context) {}

        @Override
        public void updateWidgetNarration(NarrationElementOutput e) {}

        public void scrollToEntry(SoundEntry entry) {
            int idx = children().indexOf(entry);
            if (idx >= 0) {
                int entryHeight = 36;
                int visibleHeight = getHeight();
                setScrollAmount(Math.max(0, idx * entryHeight - (visibleHeight / 2.0) + (entryHeight / 2.0)));
            }
        }

        public void refresh(int tab) {
            clearEntries();
            all.clear();
            setScrollAmount(0);
            if (tab == 0) {
                String[][] presets = {{"Explosion", "minecraft:entity.generic.explode"},
                    {"Anvil", "minecraft:block.anvil.land"}, {"Totem", "minecraft:item.totem.use"}};
                for (String[] p : presets) all.add(new SoundEntry(this, p[0], p[1]));
            } else if (tab == 1) {
                BuiltInRegistries.SOUND_EVENT.keySet().stream().map(Identifier::toString).sorted()
                        .forEach(id -> all.add(new SoundEntry(this, id, id)));
            } else {
                try {
                    Path dir = PvpTweaksConfig.SOUNDS_DIR;
                    if (Files.exists(dir)) {
                        try (var stream = Files.list(dir)) {
                            stream.sorted().forEach(p -> {
                                String fn = p.getFileName().toString();
                                if (fn.matches("(?i).*\\.(ogg|mp3|wav)"))
                                    all.add(new SoundEntry(this, fn, p.toAbsolutePath().toString()));
                            });
                        }
                    }
                } catch (IOException ignored) {}
            }
            all.forEach(this::addEntry);
        }

        public void filter(String q) {
            String low = q.toLowerCase(Locale.ROOT);
            clearEntries();
            setScrollAmount(0);
            all.stream().filter(e -> e.name.toLowerCase(Locale.ROOT).contains(low)).forEach(this::addEntry);
        }

        class SoundEntry extends AbstractSelectionList.Entry<SoundEntry> {
            final String name, id;
            private final long createdAt = System.currentTimeMillis();
            private final SoundListWidget owner;

            SoundEntry(SoundListWidget owner, String name, String id) {
                this.owner = owner;
                this.name = name;
                this.id = id;
            }

            @Override
            public void extractContent(GuiGraphicsExtractor ctx, boolean hovered) {
                int mx = ctx.mouseX();
                int my = ctx.mouseY();
                float delta = ctx.partialTicks();
                int x = this.getX();
                int y = this.getY();
                boolean selected = owner.getSelected() == this;
                if (selected) RenderUtils.drawRoundedRect(ctx, x, y, owner.getRowWidth(), 32, 4,
                        RenderUtils.fade(UiStyle.highlight(), 0x40));
                int availWidth = owner.getRowWidth() - 10;
                drawMarqueeText(ctx, name, x + 5, y + 5, availWidth,
                        selected ? UiStyle.highlight() : UiPalette.TEXT_PRIMARY, selected);
                drawMarqueeText(ctx, id, x + 5, y + 18, availWidth, 0xFF666666, selected);
            }
            private void drawMarqueeText(GuiGraphicsExtractor ctx, String text, int tx, int ty, int availWidth,
                    int color, boolean selected) {
                int textWidth = ModernSoundPickerScreen.this.font.width(text);
                ctx.enableScissor(tx, ty, tx + availWidth, ty + ModernSoundPickerScreen.this.font.lineHeight);
                int offset = 0;
                if (selected && textWidth > availWidth) {
                    long elapsed = System.currentTimeMillis() - createdAt;
                    long pause = 1000;
                    double pxPerMs = 40.0 / 1000.0;
                    long scrollMs = (long) ((textWidth - availWidth) / pxPerMs);
                    long cycle = pause + scrollMs + pause;
                    long phase = elapsed % cycle;
                    if (phase >= pause) {
                        double prog = (phase - pause) / (double) scrollMs;
                        offset = -(int) (prog * (textWidth - availWidth));
                    }
                }
                ctx.text(ModernSoundPickerScreen.this.font, Component.literal(text), tx + offset, ty, color);
                ctx.disableScissor();
            }

            @Override
            public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
                owner.setSelected(this);
                if (doubled && !id.equals("invalid")) previewSound(id);
                return true;
            }
            public Component getNarration() { return Component.literal(name); }
        }
    }

    class ConfirmRemoveScreen extends Screen {
        private final Screen parent;
        private final Runnable onConfirm;

        ConfirmRemoveScreen(Screen parent, Runnable onConfirm) {
            super(Component.literal("Confirm"));
            this.parent = parent;
            this.onConfirm = onConfirm;
        }

        @Override
        protected void init() {
            addRenderableWidget(
                    new ModernButtonWidget(width / 2 - 80, height / 2 - 15, 70, 20, Component.literal("§aYes"), () -> {
                        onConfirm.run();
                        minecraft.setScreenAndShow(parent);
                    }));
            addRenderableWidget(
                    new ModernButtonWidget(width / 2 + 10, height / 2 - 15, 70, 20, Component.literal("Cancel"), () -> {
                        minecraft.setScreenAndShow(parent);
                    }));
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor ctx) {
            int mx = ctx.mouseX();
            int my = ctx.mouseY();
            float delta = ctx.partialTicks();
            RenderUtils.drawGradientRect(ctx, 0, 0, width, height, 0xCC000000, 0xCC000000);
            RenderUtils.window(ctx, width / 2 - 100, height / 2 - 40, 200, 60);
            ctx.centeredText(font, Component.literal("Remove?"), width / 2, height / 2 - 30, 0xFFFFFFFF);
            super.extractRenderState(ctx);
        }

        @Override
        public void onClose() { minecraft.setScreenAndShow(parent); }
    }
}
