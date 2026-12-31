## 1.9.12

### Added
- **All HUDs**, at the top of the HUD tab: see every HUD on your screen at once, the ones that are off in gray. Drag to move, scroll to resize, double-click to turn on or off, and right-click for the settings and to reset the place. Undo takes back the last change. Turn All Off clears the screen, and the same button brings back the HUDs you had on. HUDs of addons are there too
- **Addons can be turned off completely.** Every addon has an ON/OFF switch, in the Addons tab and on its page. While it is off, its HUDs are gone, its settings do nothing, and it stops running. Your settings are kept for when you turn it on again
- For addon makers: `isEnabled`, `setEnabled`, `defaultEnabled` and `onEnabledChange` in `AddonContext`, and `PvpTweaksApi.isAddonEnabled`. Guide: `docs/ADDONS.md`

### Fixed
- Fight Summary is a bit wider, so the hits no longer touch their label
- An enlarged CPS counter could be drawn up to 2 pixels away from where you put it

## 1.9.11

### Added
- **Live preview for sliders**: hold a slider and the menu fades away, leaving only the slider and a sample of what it changes. The item in your hand, fire on your screen or on a block, a crystal in front of you, the totem animation, the shield, particles and brightness. Let go and the menu comes back. Works while you are in a world
- **Keystrokes**: your movement keys, jump and mouse buttons on the screen, lit up while you hold them, with clicks per second. Shows the keys you really use, and can also show sneak and sprint. Change its colors and spacing, drag it anywhere and scroll to resize
- **Potion HUD**: your active effects on the screen, with the time left as a number, a bar that gets shorter, or both. The time blinks when a good effect is about to end, with a sound if you want one. Show them in rows or side by side, and drag and scroll to place them. While it is on, it can hide Minecraft's own effect icons
- **Mace Glint**: your Density and Breach maces get an enchantment glint in their own color, orange and cyan unless you pick others, so you can tell them apart in the hotbar and in your hand. Other players' maces keep the normal glint. Off by default; turn it on in the Visuals tab
- **Double-click a HUD** to open the screen that moves and resizes it, in the HUD settings and in the chat

### Changed
- **Durability HUD** items now sit in slots that look exactly like the hotbar's. Resource packs that change the hotbar change these too
- **Competitive preset** is now made for crystal PvP: no explosion particles, quiet explosions, a small totem, shield and sword, a small totem pop, and low fire that still shows when you burn. The pumpkin overlay is hidden, and the keystrokes, durability, potion, inventory and fight HUDs turn on. Gapples, pearls, obsidian, anchors, glowstone and XP bottles get a slot color, next to totems and crystals. The button now shows **✔ Applied** and lists what it set
- The preset no longer deletes your custom sounds
- **Sounds**: each sound now has one volume slider. Hits, totem pops and every kind of explosion had two or three sliders for the same volume. Your volumes are kept. All explosions are in one list, and the Misc page and the duplicate Volume by Type page are gone
- **Fight Summary** now shows right after you kill a player. Choose After Every Fight to also see it when you die or the fight just stops, as before
- **Particles**: the slider called Crystal Particles changed end rod particles, and is now called End Rod Particles. Crystal explosions are now Crystal Particles
- **Fire Block Height** is now a slider, so it has a live preview too
- Particle sliders above 100% now really add particles
- **Reset to Saved Profile** (was "Reset to Profile Defaults") now brings back the profile you saved or loaded last. Before, it erased all your settings
- CPS counter: labels, shadow, rainbow and color can be set in the menu. Durability HUD: choose armor, main hand, off hand and the low durability alert
- The sound editor plays its preview through the game, at the game's volume

### Fixed
- **Alert Sound Once** still played the low durability sound every time you switched back to the same worn item. It now plays once for each worn item, until you repair it
- Explosion volume sliders did almost nothing: Minecraft plays explosions four times louder than its limit, so 40% sounded the same as 100%. Every volume slider now changes what you really hear, and quiet explosions can still be heard from far away
- 1.21.4-1.21.8: the mod could not tell explosions apart, so the crystal, anchor, TNT, creeper and bed sliders had no effect on real explosions, for particles and for sounds
- Explosion particle sliders showed either all particles or none. They now show the part you set
- Wind Particles had no effect on wind charge bursts
- The Durability HUD and the CPS counter could not be moved all the way into the corners
- Item background colors were missing on items in the Durability HUD and Inventory HUD
- **Combo** counted things that are not combo hits: crystals, arrows, thorns, fire and falls, and others caught in a sweep. It is now melee hits on one opponent who does not hit you back, and a hit on someone else starts a new one. The time for the next hit was always 3 seconds; it now follows your weapon, about 1.3 seconds with a sword and 2.4 with a mace, and **Time for the Next Hit** changes it
- Some parts of the menus ignored the UI style: the lists for adding items and sounds, the frames and small windows, the trim slider of the sound editor, tooltips and titles. They also ignored a custom accent color
- Fire on blocks now updates when you leave the menu after a preset, a reset, a profile or an import
- 1.21.x: **Fire Block Height** did nothing, and an error was written to the log on every start
- 26.x: your own sound files did not play, and MP3 files could not be imported
- 26.x: the menu key and the zoom key were missing from Controls and went back to default on every start
- 26.x: the folder buttons and the GitHub and Modrinth links did nothing
- 1.21.4-1.21.8: zoom did not work with its default key, because Minecraft already uses C
- Zoom in toggle mode could start the wrong way round
- 26.1: the CPS counter did not show, and Minecraft's own crosshair stayed under the custom one
- The sound editor could freeze the game, and the game kept playing the old version of a sound after you edited it
- 24-bit and 32-bit WAV files played as noise. A file that is not a sound now shows a message, where before the import just got stuck
- Closing the menu with Escape did not save
- A damaged or half-empty settings file could crash the game. Your settings are now kept and missing ones get their normal value
- The reset buttons for totem, end rod, crystal and anchor particles set the wrong value
- The custom crosshair and hotbar labels no longer show in spectator mode
- The custom crosshair hid Minecraft's attack cooldown bar. The X shape was slightly off center, and a broken crosshair code could change some of your settings
- Explosions close together could get each other's sound and particles
- The end crystal particle slider also changed the flash of fireworks
- The shield adjuster's sample shield could show in other players' hands
- Hotbar labels were wrong when the game was not in English. On 26.1 they were drawn under the hotbar, and stayed when you hid the HUD with F1
- A sound you added yourself in Custom sounds was ignored if a category, like hits, covered it too
- A broken sound file was converted again every time it should play, which could make the game stutter
- Sound preview in the sound list now plays the sound you picked, also when that sound is replaced or turned down
- Sound editor: **Save As** could replace another file, and the reset button also cleared your cut and the file name
- Importing a file with the name of a sound you edited before kept the old edits
- Importing text that is not a profile said it worked and saved an empty profile
- Searching for a sound after scrolling down showed an empty list
- Enter and Space did not press the selected button, slow scrolling did nothing in the item and sound lists, and Escape in the zoom settings closed the whole menu
- Buttons and text that were cut off in small windows, and the Info page scrolled past its end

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
