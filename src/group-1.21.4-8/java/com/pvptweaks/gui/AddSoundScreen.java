package com.pvptweaks.gui;

import com.pvptweaks.PvpTweaksMod;
import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.sound.CustomSoundManager;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import javax.swing.JFileChooser;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class AddSoundScreen extends Screen {
    private final Screen parent;
    private EditBox pathField;
    private String statusMsg = "";
    private long statusTime = 0;
    private volatile boolean importing = false;
    private boolean left = false;

    public AddSoundScreen(Screen parent) {
        super(Component.literal("Import Sound"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        left = false;
        String typed = pathField == null ? "" : pathField.getValue();
        int cx = width / 2;
        int panelY = height / 2 - 90;

        pathField = new EditBox(font, cx - 155, panelY + 30, 310, 20,
                Component.literal("Drag & drop file, or paste path / URL"));
        pathField.setMaxLength(1024);
        pathField.setValue(typed);
        addRenderableWidget(pathField);

        int row1 = panelY + 58;
        addRenderableWidget(new ModernButtonWidget(cx - 155, row1, 310, 24,
                Component.literal("📂 Choose from Files"), this::openFilePicker));

        int row2 = row1 + 32;
        addRenderableWidget(new ModernButtonWidget(cx - 155, row2, 150, 20,
                Component.literal("📋 Paste Clipboard"), () -> {
                    String clip = minecraft.keyboardHandler.getClipboard();
                    if (clip != null && !clip.isEmpty()) {
                        pathField.setValue(clip.trim());
                        setStatus("§eReady. Click Import & Save.");
                    }
                }));

        addRenderableWidget(new ModernButtonWidget(cx + 5, row2, 150, 20,
                Component.literal("📁 Open Sounds Folder"), () -> {
                    try {
                        Files.createDirectories(PvpTweaksConfig.SOUNDS_DIR);
                    } catch (Exception ignored) {}
                    Util.getPlatform().openFile(PvpTweaksConfig.SOUNDS_DIR.toFile());
                }));

        int row3 = row2 + 28;
        addRenderableWidget(new ModernButtonWidget(cx - 155, row3, 310, 24,
                Component.literal("§a✔ Import & Save"), () -> {
                    String input = pathField.getValue().trim();
                    if (input.isEmpty()) {
                        setStatus("§cNo path entered!");
                        return;
                    }
                    importAndSave(input);
                }));

        int row4 = row3 + 32;
        addRenderableWidget(new ModernButtonWidget(cx - 75, row4, 150, 20,
                Component.literal("✖ Cancel"), () -> minecraft.setScreen(parent)));
    }

    /** Vanilla drag-and-drop (may be blocked in Flatpak - Browse button is the fallback). */
    @Override
    public void onFilesDrop(List<Path> paths) {
        if (!paths.isEmpty()) {
            pathField.setValue(paths.get(0).toAbsolutePath().toString());
            setStatus("§eFile dropped. Click Import & Save.");
        }
    }

    // Cross-platform file picker
    private void openFilePicker() {
        if (importing) return;
        setStatus("§eOpening file picker…");
        new Thread(() -> {
            String picked = null;

            // Every kind of file picker gets its turn, until one of them opens
            picked = swingPicker();

            // Linux, from inside Flatpak
            if (picked == null) picked = proc("flatpak-spawn", "--host", "zenity",
                    "--file-selection", "--title=Select Audio File",
                    "--file-filter=Audio files (*.ogg *.wav *.mp3) | *.ogg *.wav *.mp3");

            // Linux with GNOME and others
            if (picked == null) picked = proc("zenity", "--file-selection",
                    "--title=Select Audio File",
                    "--file-filter=Audio files (*.ogg *.wav *.mp3) | *.ogg *.wav *.mp3");

            // Linux with KDE
            if (picked == null) picked = proc("kdialog", "--getopenfilename", ".",
                    "*.ogg *.wav *.mp3|Audio files");

            // macOS
            if (picked == null) {
                String raw = proc("osascript", "-e",
                        "POSIX path of (choose file with prompt \"Select Audio File\")");
                if (raw != null) picked = raw.trim();
            }

            // Windows
            if (picked == null) {
                String raw = proc("powershell", "-Command",
                        "[Reflection.Assembly]::LoadWithPartialName('System.Windows.Forms')|Out-Null;" +
                                "$f=New-Object System.Windows.Forms.OpenFileDialog;" +
                                "$f.Filter='Audio files (*.ogg;*.wav;*.mp3)|*.ogg;*.wav;*.mp3';" +
                                "if($f.ShowDialog() -eq 'OK'){$f.FileName}");
                if (raw != null) picked = raw.trim();
            }

            final String result = picked;
            Minecraft.getInstance().execute(() -> {
                if (result != null && !result.isEmpty()) {
                    pathField.setValue(result);
                    setStatus("§eSelected. Click Import & Save.");
                } else {
                    setStatus("§7No file selected. You can paste a path manually.");
                }
            });
        }, "PvpTweaks-FilePicker").start();
    }

    /** Swing JFileChooser - runs in its own daemon thread to avoid EDT/LWJGL conflicts. */
    private String swingPicker() {
        final String[] result = {null};
        // Swing and the game window deadlock on macOS; osascript is used there
        if (System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac")) return null;
        try {
            Thread t = new Thread(() -> {
                try {
                    System.setProperty("java.awt.headless", "false");
                    UIManager.setLookAndFeel(
                            UIManager.getSystemLookAndFeelClassName());
                    JFileChooser fc = new JFileChooser();
                    fc.setDialogTitle("Select Audio File");
                    fc.setFileFilter(new FileNameExtensionFilter(
                            "Audio files (*.ogg, *.wav, *.mp3)", "ogg", "wav", "mp3"));
                    fc.setAcceptAllFileFilterUsed(false);
                    result[0] = ""; // the dialog opened; stays empty if cancelled
                    if (fc.showOpenDialog(null) == JFileChooser.APPROVE_OPTION
                            && fc.getSelectedFile() != null) {
                        result[0] = fc.getSelectedFile().getAbsolutePath();
                    }
                } catch (Throwable ignored) {
                    result[0] = null; // no dialog, so the next kind of picker gets its turn
                }
            }, "PvpTweaks-Swing");
            t.setDaemon(true);
            t.start();
            t.join();
        } catch (Throwable ignored) {}
        return result[0];
    }

    /** Run a process, return the first stdout line on exit-0, else null. */
    private String proc(String... cmd) {
        try {
            Process p = new ProcessBuilder(cmd).start();
            String line;
            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(p.getInputStream()))) {
                line = r.readLine();
            }
            int code = p.waitFor();
            if (code == 0) return line == null ? "" : line.trim();
            if (code == 1) return ""; // cancelled by the user
        } catch (Throwable ignored) {}
        return null;
    }

    private static final int MAX_DOWNLOAD = 50 * 1024 * 1024;

    private void importAndSave(String input) {
        if (importing) return;
        importing = true;
        setStatus("§eImporting…");

        Thread importer = new Thread(() -> {
            Path download = null;
            try {
                Path src;
                String name;
                if (input.startsWith("http://") || input.startsWith("https://")) {
                    URI uri = URI.create(input);
                    String path = uri.getPath() == null ? "" : uri.getPath();
                    name = path.substring(path.lastIndexOf('/') + 1);
                    if (name.isEmpty()) name = "sound";
                    URLConnection connection = uri.toURL().openConnection();
                    connection.setConnectTimeout(15_000);
                    connection.setReadTimeout(15_000);
                    byte[] data;
                    try (InputStream in = connection.getInputStream()) {
                        data = in.readNBytes(MAX_DOWNLOAD + 1);
                    }
                    if (data.length > MAX_DOWNLOAD) throw new IOException("the file is larger than 50 MB");
                    src = download = Files.createTempFile("pvptweaks-download", ".tmp");
                    Files.write(src, data);
                } else {
                    String p = input;
                    if (p.length() > 1 && p.startsWith("\"") && p.endsWith("\"")) p = p.substring(1, p.length() - 1);
                    src = p.startsWith("file:") ? Path.of(URI.create(p.replace(" ", "%20"))) : Path.of(p);
                    if (!Files.isRegularFile(src)) {
                        setStatus("§cFile not found: " + src);
                        return;
                    }
                    name = src.getFileName().toString();
                }

                Path dest = CustomSoundManager.importFile(src, name);
                if (dest == null) {
                    setStatus("§cThis file is not a sound the game can play");
                    return;
                }
                PvpTweaksMod.LOGGER.info("[PVP Tweaks] Imported sound to {}", dest);
                final String absPath = dest.toAbsolutePath().toString();

                Minecraft.getInstance().execute(() -> {
                    if (left) return; // the player went on to something else; the sound is in the list
                    minecraft.setScreen(parent);
                    // The picker selects, registers and saves it
                    if (parent instanceof ModernSoundPickerScreen m) {
                        m.importAndApply(absPath);
                    }
                });
            } catch (Exception e) {
                PvpTweaksMod.LOGGER.error("[PVP Tweaks] Import failed", e);
                setStatus("§cError: " + e.getMessage());
            } finally {
                importing = false;
                try {
                    if (download != null) Files.deleteIfExists(download);
                } catch (IOException ignored) {}
            }
        }, "PvpTweaks-Importer");
        importer.setDaemon(true); // a slow download must not keep the game from closing
        importer.start();
    }

    @Override
    public void removed() {
        left = true;
        super.removed();
    }

    private void setStatus(String msg) {
        Minecraft.getInstance().execute(() -> {
            this.statusMsg = msg;
            this.statusTime = System.currentTimeMillis();
        });
    }

    /** Part of the background, so 1.21.4-1.21.5 does not blur it. */
    @Override
    public void renderBackground(GuiGraphics ctx, int mx, int my, float delta) {
        super.renderBackground(ctx, mx, my, delta);
        int cx = width / 2;
        int panelX = cx - 175, panelY = height / 2 - 95, panelW = 350, panelH = 215;

        ctx.fill(0, 0, width, height, 0xBB000000);
        RenderUtils.window(ctx, panelX, panelY, panelW, panelH);

        ctx.drawCenteredString(font,
                Component.literal("§lImport Custom Sound"), cx, panelY + 7, UiStyle.highlight());

        ctx.drawString(font,
                Component.literal("§e▼ Drag & drop a file here, or use the buttons below"),
                cx - 155, panelY + 20, 0xFFFFFF00, true);
    }

    @Override
    public void render(GuiGraphics ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);

        if (!statusMsg.isEmpty() && System.currentTimeMillis() - statusTime < 5000) {
            ctx.drawCenteredString(font,
                    Component.literal(statusMsg), width / 2, height / 2 + 105, 0xFFFFFFFF);
        }
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }
}
