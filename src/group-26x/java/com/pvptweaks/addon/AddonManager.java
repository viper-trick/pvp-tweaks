package com.pvptweaks.addon;

import com.pvptweaks.api.PvpTweaksAddon;
import com.pvptweaks.config.PvpTweaksConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Finds the installed addons, keeps what they registered and runs their listeners. */
public final class AddonManager {
    public static final String ENTRYPOINT = "pvptweaks";
    static final Logger LOGGER = LoggerFactory.getLogger("pvptweaks");

    private static final List<AddonEntry> ADDONS = new ArrayList<>();
    private static final List<Consumer<String>> PROFILE_LISTENERS = new ArrayList<>();
    private static final List<Runnable> TICK_LISTENERS = new ArrayList<>();
    private static boolean initialized;
    /** The mod's own pages. They use the addon API too, but are opened from the mod's own tabs. */
    private static final AddonEntry FIGHT = new AddonEntry("pvptweaks.fight", "Fight HUD", modVersion(), "");
    private static final AddonEntry INVENTORY = new AddonEntry("pvptweaks.inventory", "Inventory HUD", modVersion(), "");
    private static final AddonEntry KEYSTROKES = new AddonEntry("pvptweaks.keystrokes", "Keystrokes", modVersion(), "");
    private static final AddonEntry MACE_GLINT = new AddonEntry("pvptweaks.mace_glint", "Mace Glint", modVersion(), "");
    private static final AddonEntry POTIONS = new AddonEntry("pvptweaks.potions", "Potion HUD", modVersion(), "");

    private AddonManager() {}

    /** Called once from the client initializer, after the config is loaded. */
    public static void init() {
        if (initialized) return;
        initialized = true;
        com.pvptweaks.fight.FightHud.register(FIGHT);
        com.pvptweaks.fight.InventoryHud.register(INVENTORY);
        com.pvptweaks.fight.KeystrokesHud.register(KEYSTROKES);
        com.pvptweaks.fight.PotionHud.register(POTIONS);
        com.pvptweaks.glint.MaceGlint.register(MACE_GLINT);
        for (EntrypointContainer<PvpTweaksAddon> container
                : FabricLoader.getInstance().getEntrypointContainers(ENTRYPOINT, PvpTweaksAddon.class)) {
            ModMetadata meta = container.getProvider().getMetadata();
            AddonEntry entry = new AddonEntry(meta.getId(), meta.getName(), meta.getVersion().getFriendlyString(), meta.getDescription());
            ADDONS.add(entry);
            try {
                container.getEntrypoint().register(entry);
                LOGGER.info("[PVP Tweaks] Loaded addon {} {}", meta.getId(), entry.version);
            } catch (Throwable t) {
                entry.clear();
                entry.error = t.toString();
                LOGGER.error("[PVP Tweaks] Addon {} failed to register", meta.getId(), t);
            }
        }
        ADDONS.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            checkChanges();
            for (int i = 0; i < TICK_LISTENERS.size(); i++) {
                Runnable listener = TICK_LISTENERS.get(i);
                try {
                    listener.run();
                } catch (Throwable t) {
                    TICK_LISTENERS.remove(i--);
                    LOGGER.error("[PVP Tweaks] Addon tick listener failed and was removed", t);
                }
            }
        });
    }

    public static List<AddonEntry> addons() {
        return Collections.unmodifiableList(ADDONS);
    }

    public static AddonEntry fightPage() {
        return FIGHT;
    }

    public static AddonEntry inventoryPage() {
        return INVENTORY;
    }

    public static AddonEntry keystrokesPage() {
        return KEYSTROKES;
    }

    public static AddonEntry potionPage() {
        return POTIONS;
    }

    public static AddonEntry maceGlintPage() {
        return MACE_GLINT;
    }

    public static boolean hasAddons() {
        return !ADDONS.isEmpty();
    }

    public static boolean isLoaded(String modId) {
        for (AddonEntry entry : ADDONS) {
            if (entry.modId.equals(modId)) return entry.error == null;
        }
        return false;
    }

    /** The mod's own pages and every addon. */
    private static List<AddonEntry> pages() {
        List<AddonEntry> all = new ArrayList<>();
        all.add(FIGHT);
        all.add(INVENTORY);
        all.add(KEYSTROKES);
        all.add(POTIONS);
        all.add(MACE_GLINT);
        all.addAll(ADDONS);
        return all;
    }

    /** Everything drawn on the HUD: the mod's own first, then the addons. */
    static List<HudElementImpl> drawnElements() {
        List<HudElementImpl> all = new ArrayList<>();
        all.addAll(FIGHT.huds());
        all.addAll(INVENTORY.huds());
        all.addAll(KEYSTROKES.huds());
        all.addAll(POTIONS.huds());
        all.addAll(hudElements());
        return all;
    }

    /** Every HUD element of every working addon. */
    public static List<HudElementImpl> hudElements() {
        List<HudElementImpl> all = new ArrayList<>();
        for (AddonEntry entry : ADDONS) {
            if (entry.error == null) all.addAll(entry.huds());
        }
        return all;
    }

    public static String modVersion() {
        return FabricLoader.getInstance().getModContainer("pvptweaks")
            .map(ModContainer::getMetadata)
            .map(m -> m.getVersion().getFriendlyString())
            .orElse("unknown");
    }

    // ── Storage ───────────────────────────────────────────────────────────

    static String raw(String modId, String key) {
        Map<String, Map<String, String>> all = PvpTweaksConfig.get().addonSettings;
        if (all == null) return null;
        Map<String, String> values = all.get(modId);
        return values == null ? null : values.get(key);
    }

    /** Stores a value; {@code null} removes it, so the default applies. */
    static void store(String modId, String key, String value) {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        if (cfg.addonSettings == null) cfg.addonSettings = new LinkedHashMap<>();
        if (value == null) {
            Map<String, String> values = cfg.addonSettings.get(modId);
            if (values == null) return;
            values.remove(key);
            if (values.isEmpty()) cfg.addonSettings.remove(modId);
        } else {
            cfg.addonSettings.computeIfAbsent(modId, k -> new LinkedHashMap<>()).put(key, value);
        }
    }

    /** A copy of every addon value, for screens that can be cancelled. */
    public static Map<String, Map<String, String>> snapshot() {
        Map<String, Map<String, String>> copy = new LinkedHashMap<>();
        Map<String, Map<String, String>> all = PvpTweaksConfig.get().addonSettings;
        if (all != null) all.forEach((mod, values) -> copy.put(mod, new LinkedHashMap<>(values)));
        return copy;
    }

    public static void restore(Map<String, Map<String, String>> snapshot) {
        PvpTweaksConfig.get().addonSettings = snapshot;
    }

    /** Every value of one addon back to its default (its HUD elements too). */
    public static void resetAddon(String modId) {
        Map<String, Map<String, String>> all = PvpTweaksConfig.get().addonSettings;
        if (all != null) all.remove(modId);
    }

    // ── Resets and events ─────────────────────────────────────────────────

    /** "Reset to Vanilla": every addon value back to its vanilla value, HUD elements off. */
    public static void applyVanilla() {
        PvpTweaksConfig.get().addonSettings = new LinkedHashMap<>();
        for (AddonEntry entry : pages()) {
            for (SettingImpl<?> setting : entry.settings()) setting.applyVanilla();
            for (HudElementImpl hud : entry.huds()) hud.applyVanilla();
        }
    }

    /** The competitive preset: keys, effects with their time, the inventory with its low totem warning, the fight and the mace colors. */
    public static void applyCompetitive() {
        for (HudElementImpl hud : POTIONS.huds()) hud.setEnabledWithoutSaving(true);
        for (HudElementImpl hud : INVENTORY.huds()) hud.setEnabledWithoutSaving(true);
        for (HudElementImpl hud : KEYSTROKES.huds()) hud.setEnabledWithoutSaving(true);
        for (HudElementImpl hud : FIGHT.huds()) hud.setEnabledWithoutSaving(true);
        for (SettingImpl<?> setting : MACE_GLINT.settings()) {
            if (setting instanceof SettingImpl.Toggle toggle) toggle.setWithoutSaving(true);
        }
    }

    public static void onTick(Runnable listener) {
        TICK_LISTENERS.add(java.util.Objects.requireNonNull(listener));
    }

    public static int textWidth(String text) {
        return net.minecraft.client.Minecraft.getInstance().font.width(text);
    }

    public static boolean inWorld() {
        return net.minecraft.client.Minecraft.getInstance().player != null;
    }

    public static void onProfileLoaded(Consumer<String> listener) {
        PROFILE_LISTENERS.add(listener);
    }

    public static void fireProfileLoaded(String name) {
        for (Consumer<String> listener : PROFILE_LISTENERS) {
            try {
                listener.accept(name);
            } catch (Throwable t) {
                LOGGER.error("[PVP Tweaks] Addon profile listener failed", t);
            }
        }
        checkChanges();
    }

    /** Runs onChange listeners for values changed by profiles, imports and resets. */
    public static void checkChanges() {
        for (AddonEntry entry : pages()) {
            for (SettingImpl<?> setting : entry.settings()) setting.checkChanged();
        }
    }
}
