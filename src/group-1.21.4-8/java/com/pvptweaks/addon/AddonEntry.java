package com.pvptweaks.addon;

import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.ChoiceSetting;
import com.pvptweaks.api.HudElement;
import com.pvptweaks.api.HudRenderer;
import com.pvptweaks.api.ScreenFactory;
import com.pvptweaks.api.Setting;
import com.pvptweaks.api.SliderSetting;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/** One installed addon and everything it registered, in order. */
public final class AddonEntry implements AddonContext {
    private static final Pattern KEY = Pattern.compile("[a-z0-9_.-]{1,64}");

    /** One line of the addon's page. */
    public sealed interface Row permits Section, SettingRow, ButtonRow, ScreenRow, HudRow {}
    public record Section(String title) implements Row {}
    public record SettingRow(SettingImpl<?> setting) implements Row {}
    public record ButtonRow(String label, String tooltip, Runnable action) implements Row {}
    public record ScreenRow(String label, ScreenFactory factory) implements Row {}
    public record HudRow(HudElementImpl element) implements Row {}

    final String modId;
    final String version;
    private String name;
    private String description;
    /** Why the addon failed to register, or null. */
    String error;
    private final List<Row> rows = new ArrayList<>();
    private final List<SettingImpl<?>> settings = new ArrayList<>();
    private final List<HudElementImpl> huds = new ArrayList<>();
    private final Set<String> keys = new HashSet<>();

    AddonEntry(String modId, String name, String version, String description) {
        this.modId = modId;
        this.name = name;
        this.version = version;
        this.description = description == null ? "" : description;
    }

    public String name() { return name; }
    public String version() { return version; }
    public String descriptionText() { return description; }
    public String error() { return error; }
    public List<Row> rows() { return Collections.unmodifiableList(rows); }
    public List<SettingImpl<?>> settings() { return Collections.unmodifiableList(settings); }
    public List<HudElementImpl> huds() { return Collections.unmodifiableList(huds); }

    @Override
    public String modId() {
        return modId;
    }

    @Override
    public AddonContext name(String displayName) {
        if (displayName != null && !displayName.isBlank()) this.name = displayName;
        return this;
    }

    @Override
    public AddonContext description(String text) {
        this.description = text == null ? "" : text;
        return this;
    }

    @Override
    public AddonContext section(String title) {
        rows.add(new Section(Objects.requireNonNull(title, "title")));
        return this;
    }

    private void claim(String key) {
        if (key == null || !KEY.matcher(key).matches()) {
            throw new IllegalArgumentException("Invalid key '" + key + "': use 1-64 of a-z, 0-9, _ - .");
        }
        if (key.startsWith("hud.")) {
            throw new IllegalArgumentException("Keys starting with 'hud.' are reserved: '" + key + "'");
        }
        if (!keys.add(key)) {
            throw new IllegalArgumentException("Key '" + key + "' is registered twice");
        }
    }

    private <S extends SettingImpl<?>> S add(S setting) {
        settings.add(setting);
        rows.add(new SettingRow(setting));
        setting.startWatching();
        return setting;
    }

    @Override
    public Setting<Boolean> toggle(String key, String label, boolean defaultValue) {
        claim(key);
        return add(new SettingImpl.Toggle(this, key, label, defaultValue));
    }

    @Override
    public SliderSetting slider(String key, String label, int min, int max, int defaultValue) {
        claim(key);
        return add(new SettingImpl.Slider(this, key, label, min, max, defaultValue));
    }

    @Override
    public ChoiceSetting choice(String key, String label, String defaultValue, String... options) {
        claim(key);
        return add(new SettingImpl.Choice(this, key, label, defaultValue, Arrays.asList(options)));
    }

    @Override
    public Setting<Integer> color(String key, String label, int defaultArgb) {
        claim(key);
        return add(new SettingImpl.Color(this, key, label, defaultArgb));
    }

    @Override
    public AddonContext button(String label, Runnable action) {
        return button(label, null, action);
    }

    @Override
    public AddonContext button(String label, String tooltip, Runnable action) {
        rows.add(new ButtonRow(Objects.requireNonNull(label, "label"), tooltip, Objects.requireNonNull(action, "action")));
        return this;
    }

    @Override
    public AddonContext screen(String label, ScreenFactory factory) {
        rows.add(new ScreenRow(Objects.requireNonNull(label, "label"), Objects.requireNonNull(factory, "factory")));
        return this;
    }

    @Override
    public HudElement hud(String key, String label, HudRenderer renderer) {
        if (key == null || !KEY.matcher(key).matches()) {
            throw new IllegalArgumentException("Invalid HUD key '" + key + "': use 1-64 of a-z, 0-9, _ - .");
        }
        if (!keys.add("hud." + key)) {
            throw new IllegalArgumentException("HUD key '" + key + "' is registered twice");
        }
        HudElementImpl element = new HudElementImpl(this, key, label, renderer);
        huds.add(element);
        rows.add(new HudRow(element));
        return element;
    }

    /** Drops what was registered, after register() threw. */
    void clear() {
        rows.clear();
        settings.clear();
        huds.clear();
    }
}
