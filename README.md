# KnockbackDisplacementUtility (akd)

![Disclaimer](https://img.shields.io/badge/DISCLAIMER-red?style=for-the-badge)

> [!WARNING]
> **I do not promote cheating.** This mod is meant for private worlds, testing and messing around
> with friends. Using it on public servers breaks the rules of most servers and can get you banned.
> **Use at your own risk on public servers.**

A client-side Fabric mod for **Minecraft 1.21.11**. Press a key, and the mod flicks your view to the
side, holds it for a moment, turns back to your real aim and clicks — so the hit lands where you aim
while the knockback goes out rotated by the configured angle.

> It doesnt send wierd packets to the server, it works by moving the mouse and replicating a real kb displacement

The rotation is the ordinary camera rotation vanilla sends every tick, and the click is vanilla's own
attack key. Nothing is written, replaced or sent by hand.

## Requirements

- Minecraft **1.21.11**
- Fabric Loader **0.17.0+** (built against 0.20.1)
- [Fabric API](https://modrinth.com/mod/fabric-api)
- [Cloth Config](https://modrinth.com/mod/cloth-config) **21.11+**
- [Mod Menu](https://modrinth.com/mod/modmenu) (optional, for the config screen)

## Install

1. Install Fabric Loader for 1.21.11.
2. Drop the mod jar into `.minecraft/mods` together with Fabric API and Cloth Config.
3. Launch the game. The default flick key is **Z**; change it in **Options → Controls → akd**, or in
   the Mod Menu config screen.

## How it works

1. **Turn out** — the view turns to the flick angle. The end-of-tick rotation packet carries that
   yaw to the server.
2. **Hold** — the view stays there, so the server keeps the flicked yaw for the hit.
3. **Click tick** — the view is put back on your real aim so the crosshair is on the target, and the
   click is queued. The attack goes out before the restored yaw, so the server resolves the hit with
   the flicked yaw.

## Config

Settings are saved to `config/akd.json` and edited in **Mod Menu → akd**.

### Flick

| Option | Default | Range | What it does |
| --- | --- | --- | --- |
| **Flick degree** | `90` | 1–180 | How far the knockback direction is rotated. |
| **Flick direction** | `Right` | Right / Left / Random | Which way the knockback is rotated. Random picks per flick. |
| **Angle randomization** | `0` | 0–180 | Random spread added to (or taken from) the angle on every flick. |
| **Visible flick** | `on` | on/off | Turn the camera out to the flick angle and hold it, so the flick is visible. The click still lands on your aim. |
| **Smooth flick** | `on` | on/off | Ease the turn out over the flick time. Off snaps straight to the angle. |
| **Flick time** | `200 ms` | 0–5000 | Time to turn from your aim to the flick angle. Applied in 50 ms ticks. |
| **Flick hold time** | `100 ms` | 0–5000 | How long the flicked view is held before it goes back and the click fires. |

### Hit

| Option | Default | Range | What it does |
| --- | --- | --- | --- |
| **Always kb hit** | `on` | on/off | Holds forward and sprint from the start of the flick until just after the hit, so it counts as a sprint hit. Your own sprint key and other sprint mods are left alone. |
| **Extra hold before left click** | `50 ms` | 0–5000 | Added to the flick hold time. The view goes back and the click fire on the same tick, so this only lengthens the flick. |
| **Move forward overhead** | `10 ms` | 0–1000 | How long forward stays held after the click. Only used when Always kb hit is on. |

### Controls

| Option | Default | What it does |
| --- | --- | --- |
| **Enabled** | `on` | Master switch for the whole mod. |
| **Trigger** | `Keybind` | `Always`: every left click on an entity starts a flick. `Keybind`: only the keybind does. `Both`: either one does. In Always and Both your click lands a moment after you click, when the flick finishes. |
| **Start keybind** | `Z` | Key that starts the flick. The same key shows up in Options → Controls. |

## Build

```bash
./gradlew build
```

The jar and sources jar are written to `build/libs/`.

## License

MIT
