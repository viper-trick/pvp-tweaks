package com.pvptweaks.gui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.pvptweaks.PvpTweaksMod;
import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.sound.AudioEditor;
import com.pvptweaks.sound.CustomSoundManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;

public class SoundEditorScreen extends Screen {

    private final Screen parent;
    private final String originalId;
    private final String absolutePath;

    private RangeSliderWidget rangeSlider;
    private CustomSliderWidget speedSlider;
    private EditBox nameField;
    private String statusMsg = "";
    private double duration = 0.0;

    private double speedVal = 1.0;
    private double startVal = 0.0;
    private double endVal = 1.0;

    private SoundInstance preview = null;
    private boolean left = false;
    private boolean processing = false;
    private Path origPath;
    private boolean firstInit = true;

    public SoundEditorScreen(Screen parent, String originalId, String absolutePath) {
        super(Component.literal("Sound Editor"));
        this.parent = parent;
        this.originalId = originalId;
        this.absolutePath = absolutePath;
    }

    @Override
    protected void init() {
        left = false;
        if (rangeSlider != null) { // the window was resized: keep what the player set
            startVal = rangeSlider.getStartVal();
            endVal = rangeSlider.getEndVal();
        }
        String typedName = nameField == null ? originalId : nameField.getValue();
        String safeName = CustomSoundManager.safeId(baseName(originalId));
        origPath = PvpTweaksConfig.SOUNDS_DIR.resolve(safeName + ".orig");
        Path sourcePath = Files.exists(origPath) ? origPath : Path.of(absolutePath);

        if (firstInit) duration = AudioEditor.getDuration(sourcePath);
        if (duration <= 0) duration = 1.0;

        Path jsonPath = PvpTweaksConfig.SOUNDS_DIR.resolve(safeName + ".json");
        if (firstInit && Files.exists(jsonPath)) {
            try {
                String json = Files.readString(jsonPath);
                JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
                if (obj.has("start")) startVal = obj.get("start").getAsDouble() / duration;
                if (obj.has("end")) endVal = obj.get("end").getAsDouble() / duration;
                if (obj.has("speed")) speedVal = obj.get("speed").getAsDouble();
                startVal = Math.clamp(startVal, 0.0, 0.99);
                endVal = Math.clamp(endVal, startVal + 0.01, 1.0);
            } catch (Exception ignored) {}
        }
        firstInit = false;

        int cx = width / 2;
        int sy = 70;

        rangeSlider = new RangeSliderWidget(cx - 150, sy, 300, 24, duration, startVal, endVal);
        addRenderableWidget(rangeSlider);

        speedSlider = new CustomSliderWidget(cx - 150, sy + 35, 275, 20, "Speed", speedVal, 0.1, 3.0, false,
                v -> speedVal = v);
        addRenderableWidget(speedSlider);
        addRenderableWidget(new ModernButtonWidget(cx + 130, sy + 35, 20, 20, Component.literal("↺"), () -> {
            speedVal = 1.0;
            rebuildWidgets();
        }));

        nameField = new EditBox(font, cx - 150, sy + 65, 300, 20, Component.literal("Name"));
        nameField.setMaxLength(100);
        nameField.setValue(typedName);
        addRenderableWidget(nameField);

        int by = height - 45;
        addRenderableWidget(new ModernButtonWidget(cx - 150, by - 30, 300, 20, Component.literal("▶ Preview Edits"),
                () -> previewEdits()));
        addRenderableWidget(
                new ModernButtonWidget(cx - 150, by, 95, 20, Component.literal("✔ Save As"), () -> applyEdits(false)));
        addRenderableWidget(
                new ModernButtonWidget(cx - 45, by, 95, 20, Component.literal("💾 Overwrite"), () -> applyEdits(true)));
        addRenderableWidget(
                new ModernButtonWidget(cx + 60, by, 90, 20, Component.literal("Cancel"), () -> closeScreen()));
    }

    private void closeScreen() { minecraft.setScreenAndShow(parent); }

    private void stopPreview() {
        if (preview != null) minecraft.getSoundManager().stop(preview);
        preview = null;
    }

    @Override
    public void removed() {
        left = true;
        stopPreview();
        super.removed();
    }

    private void previewEdits() {
        if (processing) return;
        processing = true;
        statusMsg = "§eProcessing preview...";

        new Thread(() -> {
            try {
                double start = rangeSlider.getStartVal() * duration;
                double end = rangeSlider.getEndVal() * duration;
                double speed = speedVal;

                Path sourcePath = Files.exists(origPath) ? origPath : Path.of(absolutePath);
                Path tempOutput = Files.createTempFile("pvptweaks-preview", ".wav");
                tempOutput.toFile().deleteOnExit();

                if (AudioEditor.processAudio(sourcePath, tempOutput, start, end, speed)) {
                    minecraft.execute(() -> {
                        stopPreview();
                        if (!left) preview = CustomSoundManager.play(tempOutput);
                    });
                    statusMsg = "§aPlaying preview...";
                } else {
                    statusMsg = "§cFailed to process audio.";
                }
            } catch (Exception e) {
                statusMsg = "§cError running preview.";
                PvpTweaksMod.LOGGER.error("Preview failed", e);
            } finally {
                processing = false;
            }
        }).start();
    }

    private void applyEdits(boolean overwrite) {
        if (processing) return;
        processing = true;
        statusMsg = "§eProcessing and saving audio...";

        new Thread(() -> {
            try {
                double start = rangeSlider.getStartVal() * duration;
                double end = rangeSlider.getEndVal() * duration;
                double speed = speedVal;

                // Overwrite keeps the file's own name; Save As never replaces a sound
                String typed = nameField.getValue().trim();
                String base = CustomSoundManager.safeId(baseName(overwrite || typed.isEmpty() ? originalId : typed));
                if (!overwrite) {
                    if (base.equals(CustomSoundManager.safeId(baseName(originalId)))) base += "_edit";
                    String wanted = base;
                    for (int i = 2; Files.exists(PvpTweaksConfig.SOUNDS_DIR.resolve(base + ".ogg")); i++)
                        base = wanted + "_" + i;
                }

                Path original = Path.of(absolutePath);
                Path sourcePath = Files.exists(origPath) ? origPath : original;
                Path output = PvpTweaksConfig.SOUNDS_DIR.resolve(base + ".ogg");
                Path backup = PvpTweaksConfig.SOUNDS_DIR.resolve(base + ".orig");
                Path jsonPath = PvpTweaksConfig.SOUNDS_DIR.resolve(base + ".json");

                boolean newBackup = !sourcePath.equals(backup);
                if (newBackup) Files.copy(sourcePath, backup, StandardCopyOption.REPLACE_EXISTING);

                boolean success = AudioEditor.processAudio(backup, output, start, end, speed);
                if (success) {
                    JsonObject obj = new JsonObject();
                    obj.addProperty("start", start);
                    obj.addProperty("end", end);
                    obj.addProperty("speed", speed);
                    Files.writeString(jsonPath, obj.toString());
                    // "My Sound.wav" is saved as "my_sound.ogg"
                    if (overwrite && original.startsWith(PvpTweaksConfig.SOUNDS_DIR.toAbsolutePath())
                            && Files.exists(original) && !Files.isSameFile(original, output))
                        Files.delete(original);

                    CustomSoundManager.fileReplaced(output);
                    Minecraft.getInstance().execute(() -> {
                        if (parent instanceof ModernSoundPickerScreen picker) picker.refreshCustomTab();
                        if (left) return; // the player went on to something else
                        if (parent instanceof ModernSoundPickerScreen picker) {
                            picker.selectAndSaveSound(output.toAbsolutePath().toString());
                        } else {
                            closeScreen();
                        }
                    });
                } else {
                    if (newBackup) Files.deleteIfExists(backup);
                    statusMsg = "§cFailed to process audio. Check inputs.";
                }
            } catch (Exception e) {
                statusMsg = "§cError saving edits.";
                PvpTweaksMod.LOGGER.error("Audio edit failed", e);
            } finally {
                processing = false;
            }
        }).start();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx) {
        int mx = ctx.mouseX();
        int my = ctx.mouseY();
        float delta = ctx.partialTicks();
        RenderUtils.drawGradientRect(ctx, 0, 0, width, height, UiPalette.GRADIENT_START, UiPalette.GRADIENT_END);
        RenderUtils.frame(ctx, 20, 20, width - 40, height - 40);

        ctx.centeredText(font, Component.literal("§lCUSTOM SOUND EDITOR"), width / 2, 30, UiStyle.highlight());
        ctx.centeredText(font,
                Component.literal(
                        "Editing: §e" + originalId + " §7(Duration: §a" + String.format("%.2f", duration) + "s§7)"),
                width / 2, 45, UiPalette.TEXT_SECONDARY);

        if (!statusMsg.isEmpty()) {
            ctx.centeredText(font, Component.literal(statusMsg), width / 2, height - 85, 0xFFFFFFFF);
        }
        super.extractRenderState(ctx);
    }

    private static class RangeSliderWidget extends AbstractWidget {
        private double startVal;
        private double endVal;
        private boolean draggingStart = false;
        private boolean draggingEnd = false;
        private final double duration;

        public RangeSliderWidget(int x, int y, int width, int height, double duration, double startVal, double endVal) {
            super(x, y, width, height, Component.empty());
            this.duration = duration;
            this.startVal = startVal;
            this.endVal = endVal;
        }

        public double getStartVal() { return startVal; }
        public double getEndVal() { return endVal; }

        @Override
        public void extractWidgetRenderState(GuiGraphicsExtractor ctx) {
            int mx = ctx.mouseX();
            int my = ctx.mouseY();
            float delta = ctx.partialTicks();
            boolean modern = UiStyle.isModern();
            if (modern) {
                RenderUtils.drawRoundedRect(ctx, getX(), getY(), width, height, 4, 0x50000000);
            } else {
                ctx.fill(getX(), getY(), getX() + width, getY() + height, 0xFF000000);
                ctx.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1,
                        UiStyle.isMc() ? 0xFF2B2B2B : 0xFF141422);
            }

            int sX = getX() + (int) (startVal * width);
            int eX = getX() + (int) (endVal * width);
            ctx.fill(sX, getY() + 2, eX, getY() + height - 2, RenderUtils.fade(UiStyle.highlight(), 0x70));

            for (int knob : new int[] {sX, eX}) {
                if (modern) {
                    ctx.fill(knob - 2, getY(), knob + 2, getY() + height, 0xFFFFFFFF);
                    continue;
                }
                ctx.fill(knob - 4, getY(), knob + 4, getY() + height, 0xFF000000);
                ctx.fill(knob - 3, getY() + 1, knob + 3, getY() + height - 1, UiStyle.isMc() ? 0xFFAAAAAA : 0xFFEEEEEE);
                ctx.fill(knob - 2, getY() + 2, knob + 3, getY() + height - 1, UiStyle.isMc() ? 0xFF6F6F6F : 0xFFEEEEEE);
            }

            String msg = String.format("Trim: %.2fs -> %.2fs", startVal * duration, endVal * duration);
            ctx.centeredText(Minecraft.getInstance().font, Component.literal(msg), getX() + width / 2,
                    getY() + (height - 8) / 2, 0xFFFFFFFF);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
            if (click.x() >= getX() && click.x() <= getX() + width && click.y() >= getY()
                    && click.y() <= getY() + height) {
                int sX = getX() + (int) (startVal * width);
                int eX = getX() + (int) (endVal * width);
                if (Math.abs(click.x() - sX) <= Math.abs(click.x() - eX)) draggingStart = true;
                else draggingEnd = true;
                updateValuesFromMouse(click.x());
                return true;
            }
            return false;
        }

        @Override
        public boolean mouseReleased(MouseButtonEvent click) {
            draggingStart = false;
            draggingEnd = false;
            return super.mouseReleased(click);
        }

        @Override
        public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
            if (draggingStart || draggingEnd) {
                updateValuesFromMouse(click.x());
                return true;
            }
            return super.mouseDragged(click, deltaX, deltaY);
        }

        private void updateValuesFromMouse(double mx) {
            double val = Math.clamp((mx - getX()) / (double) width, 0.0, 1.0);
            if (draggingStart) startVal = Math.min(val, endVal - 0.01);
            else if (draggingEnd) endVal = Math.max(val, startVal + 0.01);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput builder) {}
    }

    private static String baseName(String fileName) { return fileName.replaceFirst("(?i)\\.(ogg|mp3|wav)$", ""); }

    @Override
    public void onClose() { closeScreen(); }
}
