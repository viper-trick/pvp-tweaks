# CPS Graph

An example PvP Tweaks addon: a HUD graph of your clicks per second. All the code is in
[`CpsGraphAddon.java`](src/main/java/com/example/cpsgraph/CpsGraphAddon.java). The full guide is in
[`docs/ADDONS.md`](../../docs/ADDONS.md).

Build it from the root of this repository, against a local build of PvP Tweaks:

```sh
./gradlew :26_3:build
./gradlew -p examples/cps-graph-addon build -Ppvptweaks_jar="$PWD/src/build-26.3/build/libs/pvp-tweaks-VERSION-mc26.3.jar"
```

Without `-Ppvptweaks_jar` it downloads PvP Tweaks from Modrinth. The jar ends up in `examples/cps-graph-addon/build/libs/`.

To start your own addon, copy this folder and change the mod id, name and package.
