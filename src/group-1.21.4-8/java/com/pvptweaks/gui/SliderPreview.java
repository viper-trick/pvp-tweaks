package com.pvptweaks.gui;

import com.mojang.math.Transformation;
import com.pvptweaks.ExplosionTracker;
import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.mixin.DisplayAccessor;
import com.pvptweaks.mixin.ItemDisplayAccessor;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * While a slider is held, the menu fades away and the game shows what the slider changes:
 * the item in your hand, fire on your screen, a crystal in front of you.
 * Everything here exists only on this client and is gone when the slider is released.
 */
public final class SliderPreview {
    private static final float FADE_MS = 150f;
    private static final int STEP_MS = 50; // one game tick

    /** What the game shows while a slider is held. A step is one game tick, also while the game is paused. */
    public abstract static class Sample {
        boolean firstPerson() { return false; }
        void start(Minecraft mc) {}
        void step(Minecraft mc, int step) {}
        void stop(Minecraft mc) {}
    }

    private static Sample active;
    private static CustomSliderWidget slider;
    private static Screen owner;
    private static CameraType cameraBefore;
    private static float alpha = 1f;
    private static boolean drawingMenu;
    private static long lastFrame, lastStep;
    private static int step;

    private SliderPreview() {}

    // Called while a screen is drawn
    /** Before a screen is drawn. Returns true if only the slider should be drawn. */
    public static boolean begin(Screen screen) {
        Minecraft mc = Minecraft.getInstance();
        CustomSliderWidget held = mc.level != null && mc.player != null && screen.isDragging()
                && screen.getFocused() instanceof CustomSliderWidget s && s.sample != null ? s : null;
        if (held != null && active == null) start(mc, screen, held);
        else if (held == null && active != null) stop();
        if (active == null && alpha >= 1f) return false;

        long now = System.nanoTime() / 1_000_000L;
        float change = Math.min(now - lastFrame, 50) / FADE_MS;
        lastFrame = now;
        alpha = Math.clamp(alpha + (active != null ? -change : change), 0f, 1f);
        if (now - lastStep > 500) lastStep = now - STEP_MS;
        while (now - lastStep >= STEP_MS) {
            lastStep += STEP_MS;
            if (active != null) active.step(mc, step++);
            if (mc.isPaused()) SliderHooks.tickLight(mc);
        }
        drawingMenu = alpha < 1f;
        return alpha <= 0f;
    }

    /** After a screen was drawn. Returns the slider to draw over the faded menu, or null. */
    public static CustomSliderWidget end() {
        boolean faded = drawingMenu;
        drawingMenu = false;
        return faded ? slider : null;
    }

    /** The screen was closed, also when that happened while the slider was held. */
    public static void closed(Screen screen) {
        if (screen != owner) return;
        if (active != null) stop();
        owner = null;
        slider = null;
        alpha = 1f;
        drawingMenu = false;
    }

    private static void start(Minecraft mc, Screen screen, CustomSliderWidget held) {
        owner = screen;
        slider = held;
        active = held.sample;
        step = 0;
        if (alpha >= 1f) lastFrame = System.nanoTime() / 1_000_000L;
        lastStep = System.nanoTime() / 1_000_000L - STEP_MS;
        cameraBefore = mc.options.getCameraType();
        if (active.firstPerson()) mc.options.setCameraType(CameraType.FIRST_PERSON);
        active.start(mc);
    }

    private static void stop() {
        Minecraft mc = Minecraft.getInstance();
        Sample old = active;
        active = null;
        if (old.firstPerson()) mc.options.setCameraType(cameraBefore);
        old.stop(mc);
    }

    /** True while a slider is held. */
    public static boolean isActive() { return active != null; }

    /** How much of the menu is visible, from 0 to 1. */
    public static float alpha() { return alpha; }

    public static float menuAlpha() { return drawingMenu ? alpha : 1f; }

    /** A color of the menu, faded. */
    public static int fade(int color) {
        return drawingMenu ? Math.round((color >>> 24) * alpha) << 24 | color & 0xFFFFFF : color;
    }

    // Asked by the game while a slider is held
    /** The item to show in a hand, or null to show the real one. */
    public static ItemStack handItem(boolean offHand) {
        return active instanceof Hands h ? offHand ? h.off : h.main : null;
    }

    public static boolean burning() { return active instanceof Burning; }

    public static boolean brightness() { return active instanceof Bright; }

    // Samples
    public static Sample fireOverlay() { return new Burning(); }

    public static Sample gamma() { return new Bright(); }

    public static Sample totemAnimation() { return new Totem(); }

    public static Sample crystal() { return new Crystal(); }

    public static Sample fireBlock() { return new Fire(); }

    /** An item of one group of the Item Sizes page. */
    public static Sample group(String key) {
        ItemStack stack = groupItem(key);
        return key.equals("shield") || key.equals("totem") ? new Hands(null, stack) : new Hands(stack, null);
    }

    /** One item by its id, such as minecraft:ender_pearl. */
    public static Sample item(String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null || !BuiltInRegistries.ITEM.containsKey(key)) return null;
        Item item = BuiltInRegistries.ITEM.getValue(key);
        ItemStack stack = new ItemStack(item);
        return item == Items.SHIELD || item == Items.TOTEM_OF_UNDYING ? new Hands(null, stack) : new Hands(stack, null);
    }

    /** What the Global slider changes in the current mode, or null if it changes nothing. */
    public static Sample global(PvpTweaksConfig cfg) {
        if ("listed".equals(cfg.itemScaleGlobalMode)) return new Hands(groupItem("sword"), groupItem("totem"));
        if ("unlisted".equals(cfg.itemScaleGlobalMode)) return group("otherItems");
        if (!"custom".equals(cfg.itemScaleGlobalMode)) return null;
        ItemStack main = null, off = null;
        for (String key : cfg.itemScaleGlobalLinked) {
            boolean offHand = key.equals("shield") || key.equals("totem");
            if (offHand && off == null) off = groupItem(key);
            if (!offHand && main == null) main = groupItem(key);
        }
        return main == null && off == null ? null : new Hands(main, off);
    }

    public static Sample particles(String kind) { return new Particles(kind); }

    /** An item of the group that has no size of its own, because that one would not change. */
    private static ItemStack groupItem(String key) {
        List<Item> items = switch (key) {
            case "sword" -> List.of(Items.NETHERITE_SWORD, Items.DIAMOND_SWORD, Items.IRON_SWORD);
            case "axe" -> List.of(Items.NETHERITE_AXE, Items.DIAMOND_AXE, Items.IRON_AXE);
            case "mace" -> List.of(Items.MACE);
            case "trident" -> List.of(Items.TRIDENT);
            case "shield" -> List.of(Items.SHIELD);
            case "armor" -> List.of(Items.NETHERITE_CHESTPLATE, Items.DIAMOND_CHESTPLATE, Items.IRON_CHESTPLATE);
            case "bow" -> List.of(Items.BOW);
            case "crossbow" -> List.of(Items.CROSSBOW);
            case "totem" -> List.of(Items.TOTEM_OF_UNDYING);
            case "goldenApple" -> List.of(Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE);
            case "anchor" -> List.of(Items.RESPAWN_ANCHOR);
            default ->
                List.of(Items.ENDER_PEARL, Items.END_CRYSTAL, Items.OBSIDIAN, Items.COBWEB, Items.EXPERIENCE_BOTTLE);
        };
        for (Item item : items) {
            if (!PvpTweaksConfig.get().customItemScales.containsKey(BuiltInRegistries.ITEM.getKey(item).toString()))
                return new ItemStack(item);
        }
        return new ItemStack(items.get(0));
    }

    /** The point the player looks at, but not farther than that and not inside a wall. */
    private static Vec3 inFront(Minecraft mc, double distance) {
        Vec3 eye = mc.player.getEyePosition(), look = mc.player.getViewVector(1f);
        HitResult hit = mc.level.clip(new ClipContext(eye, eye.add(look.scale(distance)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
        if (hit.getType() != HitResult.Type.MISS) distance = Math.max(1.5, hit.getLocation().distanceTo(eye) - 0.6);
        return eye.add(look.scale(distance));
    }

    private static final class Hands extends Sample {
        final ItemStack main, off;

        Hands(ItemStack main, ItemStack off) {
            this.main = main;
            this.off = off;
        }

        @Override
        boolean firstPerson() { return true; }
    }

    private static final class Burning extends Sample {
        @Override
        boolean firstPerson() { return true; }
    }

    private static final class Bright extends Sample {}

    private static final class Totem extends Sample {
        @Override
        void step(Minecraft mc, int step) {
            if (step % 40 == 0) SliderHooks.showTotem(mc, new ItemStack(Items.TOTEM_OF_UNDYING));
            else if (mc.isPaused()) SliderHooks.tickTotem(mc);
        }

        @Override
        void stop(Minecraft mc) { SliderHooks.hideTotem(mc); }
    }

    /** An entity that only this client knows. */
    private abstract static class EntitySample<T extends Entity> extends Sample {
        private static final int ID = -719_201; // the server only uses positive ids
        T entity;
        private ClientLevel level;

        abstract T create(ClientLevel level, Minecraft mc);

        static void place(Entity entity, Vec3 pos) {
            entity.setPos(pos.x, pos.y, pos.z);
            entity.xo = entity.xOld = pos.x;
            entity.yo = entity.yOld = pos.y;
            entity.zo = entity.zOld = pos.z;
        }

        @Override
        void start(Minecraft mc) {
            level = mc.level;
            entity = create(level, mc);
            entity.setId(ID);
            level.addEntity(entity);
        }

        @Override
        void stop(Minecraft mc) {
            if (level != null) level.removeEntity(ID, Entity.RemovalReason.DISCARDED);
            level = null;
            entity = null;
        }
    }

    private static final class Crystal extends EntitySample<EndCrystal> {
        @Override
        EndCrystal create(ClientLevel level, Minecraft mc) {
            Vec3 pos = inFront(mc, 4.5).subtract(0, 1, 0);
            EndCrystal crystal = new EndCrystal(level, pos.x, pos.y, pos.z);
            crystal.setShowBottom(false); // like the ones players place
            place(crystal, pos);
            return crystal;
        }

        @Override
        void step(Minecraft mc, int step) { if (mc.isPaused()) entity.time++; }
    }

    /** An item that looks like fire, because the real fire models only change with a resource reload before 26.1. */
    private static final class Fire extends EntitySample<Display.ItemDisplay> {
        private String shown;

        @SuppressWarnings("unchecked")
        @Override
        Display.ItemDisplay create(ClientLevel level, Minecraft mc) {
            var type = (EntityType<Display.ItemDisplay>) BuiltInRegistries.ENTITY_TYPE
                    .getValue(ResourceLocation.withDefaultNamespace("item_display"));
            Display.ItemDisplay fire = new Display.ItemDisplay(type, level);
            place(fire, inFront(mc, 3.5).subtract(0, 0.5, 0));
            ((DisplayAccessor) fire).pvptweaks$setBrightness(Brightness.FULL_BRIGHT);
            shown = null;
            return fire;
        }

        @Override
        void step(Minecraft mc, int step) {
            String preset = PvpTweaksConfig.get().firePreset;
            if (!preset.equals(shown)) {
                shown = preset;
                float height = SliderHooks.fireHeight();
                ItemStack stack = ItemStack.EMPTY;
                if (height > 0f) {
                    stack = new ItemStack(Items.FLINT_AND_STEEL);
                    stack.set(DataComponents.ITEM_MODEL, ResourceLocation.fromNamespaceAndPath("pvptweaks",
                            "sample_fire_" + SliderHooks.fireModel()));
                }
                ((ItemDisplayAccessor) entity).pvptweaks$setItemStack(stack);
                ((DisplayAccessor) entity).pvptweaks$setTransformation(new Transformation(
                        new Vector3f(0f, height / 2f, 0f), null, new Vector3f(1f, height, 1f), null));
            }
            if (mc.isPaused()) entity.tick();
        }
    }

    private static final class Particles extends Sample {
        private final String kind;

        Particles(String kind) { this.kind = kind; }

        @Override
        void step(Minecraft mc, int step) {
            if (kind.equals("totem")) {
                if (step % 40 == 0)
                    mc.particleEngine.createTrackingEmitter(mc.player, ParticleTypes.TOTEM_OF_UNDYING, 30);
                return;
            }
            if (kind.equals("endRod")) {
                Vec3 p = inFront(mc, 3.5);
                var random = mc.level.getRandom();
                for (int i = 0; i < 2; i++)
                    mc.level.addParticle(ParticleTypes.END_ROD, p.x + random.nextGaussian() * 0.4,
                            p.y + random.nextGaussian() * 0.4, p.z + random.nextGaussian() * 0.4, 0, 0.02, 0);
                return;
            }
            boolean small = kind.equals("ghast");
            if (step % (small ? 6 : 16) != 0) return;
            Vec3 p = inFront(mc, 8);
            switch (kind) {
                case "crystal" -> ExplosionTracker.recordCrystal(p.x, p.y, p.z);
                case "anchor" -> ExplosionTracker.recordAnchor(p.x, p.y, p.z);
                default -> ExplosionTracker.recordOther(p.x, p.y, p.z,
                        ExplosionTracker.OtherType.valueOf(kind.toUpperCase(Locale.ROOT)));
            }
            mc.level.addParticle(kind.equals("wind_charge") ? ParticleTypes.GUST_EMITTER_SMALL
                    : small ? ParticleTypes.EXPLOSION : ParticleTypes.EXPLOSION_EMITTER, p.x, p.y, p.z, 1, 0, 0);
        }
    }
}
