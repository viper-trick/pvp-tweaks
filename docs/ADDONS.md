# Writing a PvP Tweaks addon

An addon is a normal Fabric mod that plugs into PvP Tweaks. You describe your settings and HUD elements; PvP Tweaks does the rest:

- your own page in the **Addons** tab, drawn in the UI style the player chose
- a switch that turns your whole addon on or off
- a reset button for every setting, and tooltips
- HUD elements the player can turn on or off, drag, and resize
- saving, profiles, export/import, "Reset to Vanilla" and "Reset to Saved Profile"

The API is in `com.pvptweaks.api`. It is part of PvP Tweaks itself, so players install only PvP Tweaks and your addon. It needs PvP Tweaks 1.9.8 or newer.

**Contents:** [Quick start](#quick-start) · [Settings](#settings) · [HUD elements](#hud-elements) · [On and off](#turning-the-whole-addon-on-and-off) · [Information and events](#information-and-events) · [Your own screen](#your-own-screen) · [One jar for every version](#one-jar-for-every-minecraft-version) · [Errors](#errors) · [Checklist](#before-you-publish)

## Quick start

The fastest way is to copy [`examples/cps-graph-addon`](../examples/cps-graph-addon), a complete addon that draws a graph of your clicks per second. To start from scratch:

**1. Add PvP Tweaks to `build.gradle`.** Modrinth serves every mod as a Maven dependency.

```gradle
repositories {
    maven { url = "https://api.modrinth.com/maven" }
}

dependencies {
    // Version number as listed on https://modrinth.com/mod/pvptweak/versions
    compileOnly "maven.modrinth:pvptweak:1.9.8-mc26.3"
}
```

On Minecraft 1.21.x use `modCompileOnly` instead of `compileOnly`, so Loom remaps the jar.

**2. Declare the entrypoint in `fabric.mod.json`.**

```json
"entrypoints": {
  "pvptweaks": [ "com.example.myaddon.MyAddon" ]
},
"depends": {
  "pvptweaks": ">=1.9.8-"
}
```

Keep the `-` at the end. PvP Tweaks versions look like `1.9.8-mc26.3`, which Fabric treats as coming *before* `1.9.8`, so `>=1.9.8` would refuse to load.

**3. Write the class.**

```java
package com.example.myaddon;

import com.pvptweaks.api.*;

public class MyAddon implements PvpTweaksAddon {
    @Override
    public void register(AddonContext addon) {
        Setting<Boolean> shadow = addon.toggle("shadow", "Text shadow", true);

        addon.hud("cps", "Big CPS", (canvas, preview) -> {
                int cps = preview ? 12 : PvpTweaksApi.leftCps();
                canvas.text(cps + " CPS", 0, 0, 0xFFFFFF, shadow.get());
            })
            .size(40, 10)
            .defaultPosition(HudAnchor.TOP_RIGHT, -4, 4);
    }
}
```

That is a finished addon: open the PvP Tweaks menu and go to **Addons**.

## Settings

Rows appear on your page in the order you register them.

| Call | What the player gets | Type |
|---|---|---|
| `toggle(key, label, default)` | ON/OFF button | `Setting<Boolean>` |
| `slider(key, label, min, max, default)` | whole-number slider | `SliderSetting` |
| `choice(key, label, default, options...)` | button that steps through the options | `ChoiceSetting` |
| `color(key, label, defaultArgb)` | color picker, `0xAARRGGBB` | `Setting<Integer>` |
| `button(label, action)` | button that runs your code | |
| `screen(label, factory)` | button that opens your own screen | |
| `section(title)` | heading above the next rows | |

```java
addon.section("Alerts");

Setting<Boolean> alert = addon.toggle("alert", "Low health alert", true)
    .tooltip("Flash the screen edge at low health");

SliderSetting hearts = addon.slider("hearts", "Alert below", 1, 10, 3)
    .format(v -> v + " hearts")          // text on the slider
    .enabledWhen(() -> alert.get())      // greyed out while the alert is off
    .onChange(v -> recalculate());

ChoiceSetting style = addon.choice("style", "Style", "Flash", "Flash", "Solid");
if (style.is("Flash")) { /* ... */ }
```

Things worth knowing:

- **Call `get()` every time you need the value.** It is cheap, and the value can change at any moment, for example when the player loads a profile.
- **`onChange` runs whatever changed the value:** your page, `set()`, a profile, an import or a reset. It does not run at startup.
- **Keys are permanent.** They identify the saved value, so renaming a key loses it. Labels can change freely. Keys use `a-z`, `0-9`, `_`, `-` and `.`.
- **Defaults are not written to the config.** If you change a default in an update, everyone who never touched the setting gets the new one.
- **"Reset to Vanilla"** gives settings their default value. If your default changes the game, say what vanilla is: `.vanillaValue(false)`.

## HUD elements

```java
addon.hud("timer", "Fight timer", this::drawTimer)
    .size(() -> PvpTweaksApi.textWidth(timeText()) + 4, () -> 13)
    .defaultPosition(HudAnchor.TOP_CENTER, 0, 20)
    .visibleWhen(() -> fighting);

private void drawTimer(HudCanvas canvas, boolean preview) {
    canvas.fill(0, 0, canvas.width(), canvas.height(), 0x90000000);
    canvas.text(preview ? "0:42" : timeText(), 2, 2, 0xFFFFFF);
}
```

- `(0, 0)` is the top-left corner **of your element**. PvP Tweaks applies the position and size the player chose.
- **`preview` is true in the Move / Resize screen.** Draw sample content there, or the player will be placing an empty frame.
- `size` is the frame the player drags. Pass two numbers, or two suppliers when it changes.
- `defaultPosition` puts the element's matching corner on the anchor. Positive offsets go right and down, so use negative ones for right and bottom anchors.
- `visibleWhen` hides the element without turning it off.
- The renderer runs every frame. Do the heavy work in a tick listener and only draw here.

`HudCanvas` has `text`, `centeredText`, `textWidth`, `lineHeight`, `fill`, `outline`, `item("minecraft:totem_of_undying", x, y)`, `width`, `height`, `screenWidth`, `screenHeight` and `accentColor`. A color without an alpha byte (`0xFF5555`) is drawn opaque.

## Turning the whole addon on and off

Every addon gets an ON/OFF switch, in the Addons tab and at the top of its page. You don't need a "master" toggle of your own. While the addon is off, PvP Tweaks:

- hides its HUD elements, also in All HUDs and in the Move screen
- pauses the `onTick` and `onProfileLoaded` listeners you added in `register`
- makes every setting return its vanilla value: `false` for a toggle, the default for the rest, or what you gave to `vanillaValue`. What the player chose is kept and comes back with the addon

**Whatever PvP Tweaks does not run for you, you have to check yourself:** mixins, Fabric events, key bindings, packets. This part needs PvP Tweaks 1.9.12 (`API_VERSION` 2):

```java
private static AddonContext self;

@Override
public void register(AddonContext addon) {
    self = addon;
    addon.defaultEnabled(false);             // optional: the player has to turn it on first
    addon.onEnabledChange(on -> tracked.clear()); // undo and forget what is still in effect
}

/** For mixins and events. */
public static boolean isOn() {
    return self != null && self.isEnabled();
}
```

| `AddonContext` | |
|---|---|
| `isEnabled()` | the addon is on. Cheap enough for every frame |
| `setEnabled(on)` | turns it on or off, like the switch |
| `defaultEnabled(on)` | how it starts. On if you don't say |
| `onEnabledChange(listener)` | runs after it was turned on or off, whatever did it. Not at startup |

If your addon had its own toggle with the key `enabled`, remove the toggle and give `defaultEnabled` the default it had. The switch then takes over what the player chose there.

"Reset to Vanilla" never turns an addon on, and turns off one that starts off.

## Information and events

| `PvpTweaksApi` | |
|---|---|
| `leftCps()`, `rightCps()` | clicks in the last second |
| `isZooming()` | the zoom key is active |
| `isInWorld()` | the player is in a world or on a server |
| `uiStyle()`, `accentColor()` | the look the player chose, for your own screens |
| `textWidth(text)` | width in pixels, for `size` |
| `onTick(listener)` | runs 20 times a second |
| `onProfileLoaded(listener)` | runs after a profile is loaded, with its name |
| `isAddonLoaded(modId)` | another addon is installed and working |
| `isAddonEnabled(modId)` | the same, and the player has it turned on. Needs PvP Tweaks 1.9.12 |
| `modVersion()`, `API_VERSION` | what is installed |

Call all of these on the client thread. For anything about the game itself (entities, items, chat), use Minecraft and Fabric API as in any other mod.

## Your own screen

```java
addon.screen("Edit kits...", parent -> new KitEditorScreen((Screen) parent));
```

`parent` is your settings page. Go back to it when your screen closes. The API uses `Object` here so that it never names a Minecraft class.

## One jar for every Minecraft version

The API is identical on all versions PvP Tweaks supports (1.21.4 to 26.4) and never mentions a Minecraft class. So:

- **An addon that uses only this API and plain Java needs one jar.** The same file works on every version. Build it with `options.release = 21`, as the example does.
- **An addon that uses Minecraft or Fabric API classes, or mixins, needs a jar per Minecraft version,** like any other mod. Keep the PvP Tweaks part in its own class and it stays the same in all of them.

When you do build for one version and need more than `HudCanvas` offers, `canvas.graphics()` returns the Minecraft object (`GuiGraphics` on 1.21.x, `GuiGraphicsExtractor` on 26.x).

**Making PvP Tweaks optional:** use `"suggests"` instead of `"depends"`, and touch `com.pvptweaks.api` only from the class in the `pvptweaks` entrypoint. Without PvP Tweaks that class is never loaded.

## Errors

A mistake in an addon does not crash the game:

- If `register` throws, the addon is listed as **failed to load**. Hover over it for the reason.
- If a HUD renderer throws, that element is turned off until the game restarts.
- If a tick listener throws, it is removed.

The full error is in the log, on a line starting with `[PVP Tweaks]`. The usual causes are the same key registered twice, and a `choice` default that is not one of its options.

## Before you publish

- [ ] HUD elements look right in the Move / Resize screen, not only in game
- [ ] Your page works in all three UI styles (Modern, MC like, Colorful)
- [ ] Nothing of your addon is left when it is turned off
- [ ] Settings survive a restart and loading a profile
- [ ] `depends` ends with `-`
- [ ] Your license fits: PvP Tweaks is [GPL v3](../LICENSE.md), so use a GPL-compatible one

Questions or a missing feature? [Open an issue](https://github.com/viper-trick/pvp-tweaks/issues).
