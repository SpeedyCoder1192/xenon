# Xenon

Client-side Fabric mod that makes distant players cheaper to render. Minecraft
1.21.5 to 1.21.8, client only, nothing needed on the server.

Vanilla draws other players at almost full detail nearly all the way out: both
skin layers, armor trims, capes, held items, and nametags that keep rendering
until 64 blocks. Each skin is its own texture, so none of it batches. At 200
visible players I counted 961 draw submissions per frame inside player rendering
alone.

Xenon drops the parts you can't resolve at distance. It never changes anything
inside 16 blocks, so nearby players look exactly as they always did.

The text used for the Modrinth listing is in [MODRINTH.md](MODRINTH.md).
Measurement methodology and raw data are in [BENCHMARKS.md](BENCHMARKS.md).

## Features

Distance LOD, on by default. Distance is from the camera:

| Beyond | Stops being drawn |
|---:|---|
| 24 blocks | Outer skin layer: hat, jacket, sleeves, trouser overlay |
| 32 blocks | Armor trims |
| 40 blocks | Capes and elytra |
| 48 blocks | Held and worn items |

Nametag culling, on by default. Nametags stop at 32 blocks instead of vanilla's
64. This is the most effective part of the mod: a nametag costs exactly two draw
submissions, one for the background quad and one for the text, and neither
batches with anything. At 200 players it removes 198 draw calls against the
distance LOD's 143.

Skin atlasing, off by default and experimental. Copies loaded skins into one
1024x1024 texture (256 slots) so player models can batch. It works, but it isn't
benchmarked, it only handles 64x64 skins, and it draws them through a translucent
render type, so it can change how players look. No performance claim is made for
it.

Not in scope: occlusion culling (Entity Culling already does that, and Xenon is
meant to sit next to it), block entities, anything server-side, and any visual
change within 16 blocks. A visible difference at close range is a bug.

## Measured performance

One machine, integrated GPU, synthetic crowd spread from 12 to 78 blocks out.
Eight runs, measuring Xenon on and off inside the same client session, in both
measurement orders. See [BENCHMARKS.md](BENCHMARKS.md) for the full method, the
runs that showed nothing, and what was never measured.

| Visible players | Vanilla fps | Xenon fps | Change | Draw calls |
|---:|---:|---:|---:|---:|
| 25 | 256 | 263 | +2% | 134 → 123 |
| 50 | 186 | 197 | +6% | 267 → 225 |
| 100 | 123 | 150 | **+22%** | 521 → 349 |
| 200 | 75 | 100 | **+33%** | 961 → 621 |

The draw call column is exact; all eight runs reported the same counts to the
decimal. The fps column is a laptop measurement, and the two orders agreed to
within 0.7 of a point at 100 and 200 players.

Two things to know before quoting any of this:

- The gain tracks **how far away** the crowd is, not how many players there are.
  Everything Xenon saves comes from players past 32 blocks. Put 50 players inside
  20 blocks of you and it does nothing at all, because no threshold is crossed.
- An integrated GPU at a small window size is the friendliest possible case for
  a mod that removes CPU-side draw work. On a discrete GPU at a higher resolution
  expect less. That hasn't been measured, nor have AMD or NVIDIA drivers, Linux,
  macOS, shader packs, or a real server.

If you want to know what it does on your hardware, `/xenon hud` shows the player
draw count live. Toggle the mod off and on and watch it.

## Compatibility

No dependency on any other mod; runs fine with none installed.

At startup Xenon checks what else is loaded and switches off only the feature
that would collide, never the whole mod, and logs what it disabled and why. A
conflict degrades to vanilla behaviour rather than failing.

| Mod | Mod ids checked | Effect |
|---|---|---|
| 3D Skin Layers | `skinlayers3d`, `3dskinlayers` | Outer-layer LOD off; that mod renders the outer layer itself |
| Entity Texture Features | `entity_texture_features` | Skin atlas off; it swaps entity textures at bind time |
| Entity Model Features | `entity_model_features` | Skin atlas off |
| Iris / Oculus | `iris`, `oculus`, `irisshaders` | Skin atlas off; shadow passes re-bind textures |
| Sodium | `sodium` | Nothing, different code path |
| Entity Culling | `entityculling` | Nothing. Complementary: it skips players you can't see, Xenon makes the ones you can see cheaper |
| ImmediatelyFast | `immediatelyfast` | Nothing |
| Lithium, FerriteCore, ModernFix | `lithium`, `ferritecore`, `modernfix` | Nothing |

What's verified is that Xenon loads and runs standalone and that the detection
pass reports what it found. Every combination hasn't been tested exhaustively,
and no benchmark above had another optimization mod installed. If something
breaks, switch off the one feature instead of uninstalling.

## Configuration

Everything is in `config/xenon.json`. Every feature has its own toggle and every
distance is adjustable, with a 16-block floor so it can't be configured into
changing nearby players. Mod Menu, if installed, gets a screen for the toggles.

| Command | Does |
|---|---|
| `/xenon status` | What's on, and what was auto-disabled |
| `/xenon toggle` | Master on/off |
| `/xenon hud` | Debug overlay: players rendered, draw submissions, what LOD dropped |
| `/xenon reload` | Re-read the config file |
| `/xenon bench <counts>` | Run the benchmark harness in place (debug builds) |
| `/xenon sweep` | Default benchmark sweep (debug builds) |
| `/xenon stop` | Abort a running benchmark |

## Building

JDK 21. Mojang mappings, no Yarn. Bytecode targets Java 21 whatever the Gradle
JVM is, because that's what Minecraft 1.21.x runs on. Stonecutter handles the
four Minecraft versions.

    ./gradlew build                  # all four versions
    ./gradlew :1.21.8:build          # one version
    ./gradlew :1.21.8:runClient

Release jars leave out the benchmark harness:

    ./gradlew :1.21.8:copyOutput -PxenonVariant=release

## License

MIT. See [LICENSE](LICENSE).
