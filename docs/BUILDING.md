# Building PvP Tweaks

You need Git, JDK 25 for the 26.x versions and JDK 21 for the 1.21.x versions.

Build one version:

```sh
./gradlew :26_3:build
```

The jar ends up in `src/build-26.3/build/libs/`.

Build all of them, and collect the jars in `final-jars/`:

```sh
./build-all.sh      # Linux and macOS
build-all.bat       # Windows
```

## Versions

One jar covers several Minecraft versions, so there are 8 builds:

| Build | Minecraft | Groups it uses | Fabric Loader |
|---|---|---|---|
| `:1_21_4_5` | 1.21.4, 1.21.5 | `group-1.21.4-8` | 0.18.4+ |
| `:1_21_6_8` | 1.21.6 to 1.21.8 | `group-1.21.4-8` | 0.18.4+ |
| `:1_21_9_10` | 1.21.9, 1.21.10 | `group-1.21.4-8` | 0.18.4+ |
| `:1_21_11` | 1.21.11 | `group-1.21.11` | 0.18.4+ |
| `:26_1_x` | 26.1 to 26.1.2 | `group-26x` | 0.18.4+ |
| `:26_2` | 26.2 | `group-26x`, `group-26.2-4` | 0.18.4+ |
| `:26_3` | 26.3 | `group-26x`, `group-26.2-4` | 0.19.5+ |
| `:26_4` | 26.4, 26.4.1 | `group-26x`, `group-26.2-4` | 0.20.0+ |

## Where the code is

```
src/
├── common/              code for every version
├── group-1.21.4-8/      code for 1.21.4 to 1.21.10
├── group-1.21.11/       code for 1.21.11
├── group-26x/           code for 26.1 to 26.4
├── group-26.2-4/        code for 26.2 to 26.4
├── build-<version>/
│   ├── java/              code for this version only
│   ├── resources/         fabric.mod.json and the mixin list
│   └── gradle.properties  Minecraft, Fabric API and mod versions
└── shared-resources/    icon and fire models
```

A build puts these folders on top of each other: first `common`, then its groups, then its own `java` folder. When two folders have the same file, the later one wins.

**Before you change a file, look for other copies of it.** They need the same change:

```sh
find src -name CpsHudRenderer.java -not -path "*/build/*"
```

## Main packages

Everything is under `com/pvptweaks`:

| Package | What is in it |
|---|---|
| `gui` | The menu, its screens, and the CPS, Durability and Lunge HUDs |
| `fight` | The Fight, Inventory, Keystrokes and Potion HUDs |
| `config` | Settings, the competitive preset and profiles |
| `mixin` | Changes to the game itself |
| `sound` | Custom sounds |
| `resources` | The built-in resource pack: custom sounds and fire models |
| `glint`, `lunge`, `zoom` | One feature each |
| `integration` | Mod Menu |
| `util` | Small helpers |
| `api` | What addons can use |
| `addon` | Loads addons, and draws their settings and HUDs |

The mod starts in `PvpTweaksMod` and `PvpTweaksClient`.

Want to write an addon? You don't need to build the mod. See [Writing a PvP Tweaks addon](ADDONS.md).
