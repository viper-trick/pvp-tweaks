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

| Build | Folder | Minecraft | Shared code | Fabric Loader |
|---|---|---|---|---|
| `:1_21_4_5` | `src/build-1.21.4-5` | 1.21.4, 1.21.5 | `group-1.21.4-8` | 0.18.4+ |
| `:1_21_6_8` | `src/build-1.21.6-8` | 1.21.6 to 1.21.8 | `group-1.21.4-8` | 0.18.4+ |
| `:1_21_9_10` | `src/build-1.21.9-10` | 1.21.9, 1.21.10 | `group-1.21.4-8` | 0.18.4+ |
| `:1_21_11` | `src/build-1.21.11` | 1.21.11 | `group-1.21.11` | 0.18.4+ |
| `:26_1_x` | `src/build-26.1` | 26.1 to 26.1.2 | `group-26x` | 0.18.4+ |
| `:26_2` | `src/build-26.2` | 26.2 | `group-26x`, then `group-26.2-4` | 0.18.4+ |
| `:26_3` | `src/build-26.3` | 26.3 | `group-26x`, then `group-26.2-4` | 0.19.5+ |
| `:26_4` | `src/build-26.4` | 26.4, 26.4.1 | `group-26x`, then `group-26.2-4` | 0.20.0+ |

## Where the code is

```
src/
├── group-1.21.4-8/      code shared by 1.21.4 to 1.21.10
├── group-1.21.11/       code for 1.21.11
├── group-26x/           code shared by 26.1 to 26.4
├── group-26.2-4/        files that changed after 26.1 and are the same in at least two of 26.2, 26.3 and 26.4
├── shared-resources/    icon and fire models, used by every build
└── build-<version>/
    ├── java/              files that differ in this version
    ├── resources/         fabric.mod.json and the mixin list
    └── gradle.properties  Minecraft, Fabric API and mod versions
```

A file in `build-<version>/java` replaces the file with the same path in the shared code, and a file in `group-26.2-4` replaces the one in `group-26x`. So before you change a shared file, check whether `group-26.2-4` or a version has its own copy: it needs the same change.

Writing an addon instead? You don't need to build the mod. See [Writing a PvP Tweaks addon](ADDONS.md).
