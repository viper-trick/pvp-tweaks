## 1.9.11

### Added
- **Keystrokes**: your movement keys, jump and mouse buttons on the screen, lit up while you hold them, with clicks per second. Shows the keys you really use, and can also show sneak and sprint. Change its colors and spacing, drag it anywhere and scroll to resize
- **Potion HUD**: your active effects on the screen, with the time left as a number, a bar that gets shorter, or both. The time blinks when a good effect is about to end, with a sound if you want one. Show them in rows or side by side, and drag and scroll to place them. While it is on, it can hide Minecraft's own effect icons

## 1.9.10

Only for Minecraft 1.21.4-1.21.5.

### Fixed
- 1.21.5: rotating the shield crashed the game

## 1.9.9

### Added
- **Inventory HUD**: a compact view of what is in your inventory while you play, or the full grid. It warns you when you run low on totems or have none in your hand
- **Fight HUD**: the reach of your last hit, your combo, and a summary after each fight with hits, best combo and totems used
- **Adjusters**: drag with the mouse and scroll to resize, for the CPS counter, Durability HUD, Lunge counter and shield. Scrolling in the crosshair adjuster changes its size

### Changed
- **Color picker**: a color square with hue and opacity bars, next to the hex code and ready colors. The crosshair uses it too, instead of separate red, green and blue sliders, and its preview is larger
- **MC like** is now the default UI style. If you already ran 1.9.8, your saved style is kept; change it in the UI settings

### Fixed
- Saving a custom accent or an addon color did not close the color picker
- The Durability HUD size setting had no effect
- Four-digit numbers in the horizontal Durability HUD touched the number next to them
- The CPS counter started on top of the Durability HUD
- Some sliders showed and saved one less than the chosen value

## 1.9.8

### Added
- **Addon API**: other mods can add their own settings page and movable HUD elements to PvP Tweaks. Addon settings are saved with profiles, exports and resets. Guide: `docs/ADDONS.md`, example: `examples/cps-graph-addon`
- **Addons** tab in the menu, shown when at least one addon is installed
- **UI styles**: Modern, MC like and Colorful, with a settings screen for accent color, text color, background, icons, spacing and borders
- **CS2 crosshair codes** can be imported
- Reset buttons next to settings

### Removed
- Plants Control
- The Optimization option

### Fixed
- Fullbright did not brighten the game
- 26.x: zoom, scrolling while zoomed, custom item backgrounds and changing the menu key did not work
- "Reset to Profile Defaults" did nothing; "Reset to Vanilla" missed several settings
- Profiles: names in non-Latin letters could overwrite each other, and hotbar keys were not saved
- Sounds: custom volume replaced the category volume, the Wind Charge volume had no effect
- Sounds: the Competitive Preset muted crystal and anchor explosions and lowered the totem sound, with no way to turn them back up. **Sounds → Explosions → Volume by Type** and **Sounds → Combat → Totem Vol** now control them
- Torch flames and ordinary smoke were hidden, and some explosions were recognized as the wrong type
- 1.21.4-1.21.5: blurred menu, search lists and sound import screen
- Escape and Cancel now go back without applying changes, long lists scroll, and overlapping buttons and titles were separated

## 1.9.5

### Added
- **Minecraft 26.4 and 26.4.1** support (requires Fabric Loader 0.20.0 or newer)
- **Lunge counter** HUD (1.21.11 and newer): shows how many spear lunges your hunger and saturation still allow; can be moved, resized and nudged with the arrow keys
- Disabled-button styling and fire presets on 1.21.9-1.21.10

### Changed
- License changed from All Rights Reserved to GNU GPL v3

### Fixed
- 26.3: the item size sliders had no effect
- 1.21.4-1.21.8: the Crystal Entity Size slider had no effect
- 26.1: the durability HUD was not drawn
- 1.21.4-1.21.11: the fire overlay could leave the render transform unbalanced with the "none" preset

## 1.9.4

### Added
- **Shield Adjuster: sample shield** - "Show Sample Shield" toggle displays a shield in the off-hand while the adjuster is open, so scale/position changes are visible in real time
- **Shield Adjuster: Active Pose** - "Active Pose" toggle shows the sample shield in the blocking pose

### Changed
- Removed the "Full" fire block height preset (presets are now vanilla/mid/low/flat/none)
- Updated mod version to 1.9.4 across all supported Minecraft versions
- Ported the sample shield / Active Pose feature set to all 1.21.x branches (1.21.4–1.21.11), using a shared `ShieldSampleStack` so the sample renders reliably across group builds
- Added missing `pvptweaks.mixins.json` to the 1.21.4–5, 1.21.6–8, and 1.21.9–10 build trees

## 1.9.3

### Added
- **Fire Block Height controls** - presets (vanilla/full/mid/low/flat/none) now directly control fire block height; renamed from "Entity Fire Height" to "Fire Block Height"
- **Disabled widget styling** - buttons and sliders render grayed out when inactive
- **Flash hint on disabled crosshair settings** - clicking a disabled crosshair control briefly highlights the "Custom" toggle

### Changed
- Fire block height preset changes now only apply via "Save Fire" button or "Done" (no auto-reload on preset cycle)
- "Save Fire" button now only triggers chunk rebuild (no resource pack reload)
- Auto-reload tick handler removed (was causing unwanted reloads on preset change)
- Updated mod version to 1.9.3 across all supported Minecraft versions

### Fixed
- GUI buttons no longer visible above the title bar when scrolling
- Crosshair Adjuster: removed the center vertical divider bar
- Crosshair Adjuster: all settings are locked when Custom is toggled OFF

## 1.9.1

### Added
- **Modern GUI** - rounded corners (radius 8) across all buttons, sliders, and tabs with proper circular-arc rendering
- **Explosion particle controls** - per-type sliders for TNT, Creeper, Bed, Ghast, and Wind Charge particles
- **Pitch control in sound picker** - pitch/tempo slider moved to the top of the sound picker screen

### Changed
- Updated mod version to 1.9.1 across all supported Minecraft versions (1.21.4–1.21.11)

### Fixed
- Slider fill overflowing the container outline at both low and high fill percentages
- Bottom arc direction in rounded rectangle rendering
- Sidebar selected outline using plain rect instead of rounded outline

## 1.9.0

### Added
- **Crosshair Tweak** (HUD tab) - custom crosshair with color, size, and transparency adjustments; supports importing crosshair codes from other games (e.g. CS2)
- **Info tab** - new tab with mod description, version, author, clickable links (GitHub, Issues, Modrinth), and contact information
- **Global "Item Size" slider** - global item scaling control

### Fixed
- Hotbar labels not displaying correctly
- Item background rendering
- Scrolling behavior in menus
- Various crosshair tweak issues

### Changed
- Updated mod version to 1.9.0 across all supported Minecraft versions (1.21.4–1.21.11)
