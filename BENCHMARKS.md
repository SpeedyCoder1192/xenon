# How Xenon was measured

Everything Xenon publishes as a performance number comes from here, so this is
written to be checkable: the test machine, what the benchmark does, what each
metric means, all the results including the ones that showed nothing, and the
commands to run it yourself.

The headline: what matters is how far away the crowd is, not how many players
are in it. With a crowd spread from 12 to 78 blocks out I measured +2% fps at 25
visible players, +6% at 50, +22% at 100 and +33% at 200. Pack the same players
close together and Xenon does nothing, because none of its distance thresholds
get crossed.

The draw-call counts below are exact and came out identical in every run. The
frame rates are laptop measurements, and I've given both measurement orders for
each one so you can see how much of it is real.

---

## 1. Test machine and settings

A single machine. Nothing here has been tested on a discrete GPU, on AMD or
NVIDIA hardware, on Linux or macOS, or with a shader pack loaded.

| | |
|---|---|
| CPU | Intel Core Ultra 9 285H |
| GPU | Intel Arc 140T (integrated, 16 GB shared), driver 32.0.101.8991 |
| RAM | 32 GB LPDDR5X |
| OS | Windows 11 Home 26200 |
| Java | Azul Zulu 21.0.11 |
| Minecraft | 1.21.8, Fabric Loader 0.19.3, Fabric API 0.136.1 |
| Other mods | None. No Sodium, no Iris, no shaders. |

The published results come from one measurement session, **2026-10-04**, with
the machine on AC power and the Windows power plan set to Balanced. An earlier
session on 2026-08-22 ran on battery with battery-saver active; its data is kept
in `benchmarks/data/archive/` but is not what the tables below report, because
it used a slightly older build and only measured the variants in one order. Its
conclusions pointed the same way.

Client settings during the runs, read back from `options.txt`:

| Setting | Value |
|---|---|
| Render distance | 12 chunks |
| Simulation distance | 12 chunks |
| Graphics | Fancy |
| Particles | Minimal |
| VSync | Off |
| Frame rate limit | 260 |
| GUI scale | Auto |
| Window | Default development-client window, not pinned to a fixed size |

Two things about this machine matter as much as the numbers:

**It drifts.** Clocks move around while the benchmark runs. In the archived
battery-saver session, the same configuration measured in different client
launches differed by up to 78 percent: `off-r1` reported 274 fps at 25 players
and `off-r3`, same build, same settings, half an hour later, reported 155 fps.
That's why every comparison below happens inside a single client session,
minutes apart, and never across launches. It's also why the August and October
sessions give absolute frame rates about 1.6x apart while giving similar ratios.

**An integrated GPU at a small window size is CPU- and driver-bound.** What
Xenon removes is CPU-side work: draw submissions, model parts, text batches.
That's exactly what this machine is short of, so it's a favourable case. A
desktop with a discrete GPU at 1440p is probably bound somewhere else and will
show less.

## 2. What the benchmark does

The mod ships a benchmark harness in debug builds (`com.sca.xenon.bench`). It is
excluded from release jars.

One run launches a client, creates or reopens a superflat world named
`XenonBench`, and normalises it so nothing in the world varies between runs:

    gamerule doDaylightCycle false      time set noon
    gamerule doWeatherCycle false       weather clear
    gamerule doMobSpawning false        kill @e[type=!minecraft:player]
    gamerule randomTickSpeed 0          gamemode creative
    gamerule sendCommandFeedback false

It then pins the camera. The local player's position and all four rotation
values are rewritten every tick, so the view never drifts and every measured
frame renders the same geometry from the same angle.

For each player count in the sweep it spawns a synthetic crowd, then measures
each feature variant back to back:

| Phase | Length |
|---|---|
| Settle after spawning | 20 ticks (1 s) |
| Warm-up per variant | 60 ticks (3 s), discarded |
| Recording per variant | 200 ticks (10 s) |

Every frame in the recording window contributes one sample. A row is marked
`throttled` and rejected outright if Minecraft's frame limiter engaged or the
window was minimised during it, and the analysis script refuses to read a file
containing such a row.

### The synthetic crowd

The crowd is `RemotePlayer` entities added to the client level directly. This is
the biggest difference from a real server, and it cuts both ways:

- Each fake player gets a distinct procedurally generated 64x64 skin, so the
  texture-bind cost Xenon targets is real rather than fifty entities sharing one
  texture.
- They are given gear in a repeating pattern: iron armor, gold-trimmed diamond
  armor, an elytra, diamond swords, torches and shields. This is what makes the
  armor-trim, cape and held-item LOD paths do anything at all.
- They walk in a small circle and turn, so limb animation and body rotation are
  recomputed every frame as they would be for real players.
- **There is no network traffic, no server tick and no entity interpolation from
  packets.** A real crowded server also costs you packet handling and chunk
  work, which Xenon does not touch. Xenon's share of a real frame is therefore
  smaller than its share of a benchmark frame.

The crowd is laid out in a grid starting 12 blocks in front of the camera, with
2 blocks between columns and 3 blocks between rows, in `max(3, ceil(sqrt(N/3)))`
columns. That means the crowd gets *deeper* as it gets bigger, which is the
mechanism behind every result in this document:

| Visible players | Grid | Nearest | Farthest | Past 24 blocks | Past 32 | Past 40 | Past 48 |
|---:|---|---:|---:|---:|---:|---:|---:|
| 10 | 3 x 4 | 12.0 | 21.1 | 0% | 0% | 0% | 0% |
| 25 | 3 x 9 | 12.0 | 36.1 | 48% | 16% | 0% | 0% |
| 50 | 5 x 10 | 12.0 | 39.2 | 58% | 30% | 0% | 0% |
| 100 | 6 x 17 | 12.0 | 60.2 | 76% | 58% | 40% | 28% |
| 200 | 9 x 23 | 12.0 | 78.4 | 82% | 69% | 55% | 46% |

Xenon's thresholds are 24 blocks (outer skin layer), 32 (armor trims and
nametags), 40 (capes and elytra) and 48 (held items). So at 10 visible players
**Xenon is a no-op by construction**: nothing is far enough away for any feature
to fire. That row is kept deliberately, as a control.

## 3. What the metrics mean

Measured by `com.sca.xenon.profile.FrameProfiler`, hooked in at four places:

| Metric | How it is obtained |
|---|---|
| `mean_fps`, `mean_frame_ms` | Wall-clock time between consecutive ends of `Minecraft.runTick` |
| `low1pct_fps` | Mean of the slowest 1% of frames in the window, expressed as a rate |
| `mean_render_ms` | Minecraft's own `getFrameTimeNs()` |
| `mean_player_render_ms` | Time inside `EntityRenderDispatcher.render` for other players only, summed per frame |
| `player_share_pct` | `mean_player_render_ms` as a percentage of `mean_render_ms` |
| `player_draws_per_frame` | Calls to `RenderType.CompositeRenderType.draw(MeshData)` occurring inside another player's render, per frame |

`player_draws_per_frame` is a count, not a timing. It is identical between runs
of the same configuration, to the decimal: all eight repetitions reported exactly
961.3 with Xenon off at 200 players, and 620.7 to 620.8 with it on. The draw-call
reductions below are therefore exact measurements rather than estimates. The
timings are not; they move with clock speed.

The local player is excluded from all player metrics, because it is rendered at
most once and is never subject to LOD.

## 4. Experimental design

Three variants are measured inside each session:

| Variant name in the CSV | What is enabled |
|---|---|
| `none` | Xenon fully off. Vanilla rendering. |
| `outer,trim,cape,helditem` | Distance LOD only |
| `outer,trim,cape,helditem,nametag` | Distance LOD and nametag culling. The shipped default. |

Skin atlasing is **off in every run below**. See section 7.

Four repetitions per measurement order, each a fresh client launch. Published
figures are the median of the four. `node benchmarks/analyse.mjs` prints the
individual repetitions alongside every median, so you can see how much of each
figure is noise.

### Measuring each order, because order matters

Within one step the three variants run back to back, so whichever runs last
benefits from whatever the machine did in the preceding 26 seconds. That is not
a small effect here: measured in one order only, the 10-player control — where
Xenon provably changes nothing — showed a 28 percent "gain".

So the matrix is run twice:

| Order | Variants measured in sequence | Who gets the late-run advantage |
|---|---|---|
| `forward` | off, LOD, full | Xenon |
| `reverse` | full, LOD, off | vanilla |

A real effect shows up in both orders; drift flips sign between them. So every
result table below gives both orders plus their mean, and the mean is the number
to quote.

## 5. Warm-up, and why the first two steps are thrown away

Player counts are measured in ascending order, so the 0- and 10-player steps run
first, while the client is still warming up. Those two steps turned out not to be
usable at all.

Here's the same configuration, Xenon off, measured in both orders:

| Players | Off, forward order | Off, reverse order | Disagreement |
|---:|---:|---:|---:|
| 0 | 283 fps | 340 fps | 20% |
| 10 | 250 fps | 326 fps | 30% |
| 25 | 258 fps | 254 fps | 1.6% |
| 50 | 185 fps | 186 fps | 0.5% |
| 100 | 122 fps | 123 fps | 0.8% |
| 200 | 74 fps | 76 fps | 2.7% |

It's identical work, so these should be identical numbers. From 25 players up
they are, to within a few percent. At 0 and 10 players they're nowhere near. The
client seems to reach steady state somewhere in the third step, and anything
measured before that is warm-up rather than performance.

Here is why that matters. At 10 visible players Xenon is provably
doing nothing: nothing is past its nearest threshold, and the draw counter is
identical with the mod on and off, to the decimal, in all eight runs. Measure it
anyway and you get this:

| Players | Forward order | Reverse order | Mean |
|---:|---:|---:|---:|
| 0 | +14.8% | -5.8% | +3.9% |
| 10 | **+28.3%** | **-11.2%** | +5.8% |

A 28 percent "improvement" out of a feature that was switched off, purely
because it got measured second. Run it the other way round and the same
non-effect reads as an 11 percent regression. That's how easy it is to publish a
number that means nothing, which is why both orders are reported throughout and
why the 0- and 10-player rows are thrown out.

Section 6 starts at 25 players, where the two orders agree, and gives both so
you can check that they do.

## 6. Results

Minecraft 1.21.8, synthetic crowd with gear, skin atlasing off, four
repetitions per order, median of each set of four. "Mean" is the mean of the two
order medians, and that is the number to quote.

One repetition (forward, r4) was disturbed by something else on the machine: its
Xenon-off rows at 50, 100 and 200 players show player rendering at 37-46% of the
frame instead of the 50-72% every other repetition reported. Medians are used
throughout rather than means-of-reps precisely so that one bad repetition cannot
move a published number, and the per-repetition columns in
`node benchmarks/analyse.mjs` show it plainly.

### Mean frame rate, default features (distance LOD + nametag culling)

| Visible players | Off, fwd | Off, rev | On, fwd | On, rev | Change, fwd | Change, rev | **Mean** |
|---:|---:|---:|---:|---:|---:|---:|---:|
| 25 | 258 | 254 | 261 | 266 | +1.6% | +3.0% | **+2.3%** |
| 50 | 185 | 186 | 195 | 198 | +5.0% | +7.4% | **+6.2%** |
| 100 | 122 | 123 | 149 | 152 | +22.1% | +22.8% | **+22.4%** |
| 200 | 74 | 76 | 99 | 101 | +33.2% | +33.1% | **+33.2%** |

At 100 and 200 players the two orders agree to within 0.7 of a percentage point.
At 25 players the gain is small enough that it is not worth claiming.

### 1% low frame rate

| Visible players | Off, fwd | Off, rev | On, fwd | On, rev | Change, fwd | Change, rev | **Mean** |
|---:|---:|---:|---:|---:|---:|---:|---:|
| 25 | 127 | 123 | 125 | 131 | +2.3% | +6.1% | **+4.2%** |
| 50 | 101 | 103 | 108 | 106 | +6.5% | +2.8% | **+4.6%** |
| 100 | 73 | 73 | 85 | 86 | +17.2% | +17.1% | **+17.2%** |
| 200 | 47 | 48 | 60 | 62 | +25.2% | +30.2% | **+27.7%** |

### Time spent rendering other players, per frame

| Visible players | Off, fwd | Off, rev | On, fwd | On, rev | Change, fwd | Change, rev | **Mean** |
|---:|---:|---:|---:|---:|---:|---:|---:|
| 25 | 1.24 ms | 1.25 ms | 1.17 ms | 1.18 ms | -5.4% | -6.4% | **-5.9%** |
| 50 | 2.38 ms | 2.39 ms | 2.16 ms | 2.13 ms | -10.5% | -11.6% | **-11.0%** |
| 100 | 4.60 ms | 4.56 ms | 3.38 ms | 3.32 ms | -25.8% | -27.0% | **-26.4%** |
| 200 | 8.76 ms | 8.55 ms | 6.10 ms | 5.96 ms | -31.0% | -30.7% | **-30.8%** |

This is the direct measurement of what Xenon claims to do, and it is the reason
the frame-rate numbers come out where they do. At 200 players it removes 2.7 ms
from a 13.5 ms frame, which on its own predicts about 92 fps against the 74 fps
baseline; 99-101 fps was measured, the rest coming from work outside the
per-entity render call, such as nametag text layout.

### Draw submissions inside player rendering, per frame

These are counts, not timings. The last column is the spread of the "Off" figure
across all eight repetitions in both orders: it is zero. The other two columns
vary by at most 0.1 of a draw between repetitions. These are exact measurements,
not estimates.

| Visible players | Off | LOD only | Default on | Change | Spread, 8 reps |
|---:|---:|---:|---:|---:|---:|
| 10 | 59 | 59 | 59 | **0%**, correctly does nothing | 0.0 |
| 25 | 134 | 131 | 123 | -8.2% | 0.0 |
| 50 | 267 | 255 | 225 | -15.7% | 0.0 |
| 100 | 521 | 465 | 349 | -33.0% | 0.0 |
| 200 | 961 | 819 | 621 | -35.4% | 0.0 |

### Which feature does the work

| Visible players | Draws removed | By distance LOD | By nametag culling |
|---:|---:|---:|---:|
| 10 | 0 | 0 | 0 |
| 25 | 11 | 3 | 8 |
| 50 | 42 | 12 | 30 |
| 100 | 172 | 56 | 116 |
| 200 | 341 | 143 | 198 |

Nametag culling removes roughly twice as many draw submissions as distance LOD
does. Dropping the outer skin layer removes a lot of geometry but no draw calls
at all, because the outer layer shares a render type with the body; the LOD
column above is almost entirely armor trims, capes and held items.

### Distance LOD on its own, without nametag culling

| Visible players | Change, fwd | Change, rev | **Mean** |
|---:|---:|---:|---:|
| 25 | +0.8% | +0.4% | **+0.6%** |
| 50 | +0.1% | +0.4% | **+0.2%** |
| 100 | +5.6% | +7.0% | **+6.3%** |
| 200 | +15.7% | +14.0% | **+14.8%** |

On its own, distance LOD does nothing measurable below 100 visible players. If
you only want one feature, keep nametag culling.

### Checking the draw-call numbers against the mechanism

The draw counts are not just reproducible, they are predictable, which is the
best evidence that the harness measures what it claims to.

Vanilla already stops drawing nametags past 64 blocks:
`EntityRenderer.extractRenderState` sets `nameTag` only when
`distanceToCameraSq < 4096.0`. Xenon's threshold is 32 blocks, so nametag
culling can only act on players in the **32-to-64 block band** — never on ones
nearer than its threshold, and never on ones vanilla has already dropped.

Counting crowd positions in that band and dividing into the measured saving
gives the cost of one nametag:

| Visible players | In the 32-64 band | Already past vanilla's 64 | Draws saved | Per nametag |
|---:|---:|---:|---:|---:|
| 10 | 0 | 0 | 0 | n/a |
| 25 | 4 | 0 | 8 | **2.00** |
| 50 | 15 | 0 | 30 | **2.00** |
| 100 | 58 | 0 | 116 | **2.00** |
| 200 | 99 | 38 | 198 | **2.00** |

Exactly two draw submissions per nametag — one for the background quad, one for
the text — at every player count. The 200-player row saves less per visible
player only because 38 of those players were already beyond vanilla's own limit
and had no nametag to remove. This also sets a hard ceiling on the feature: it
can never save more than two draws per player, and only for players inside a
32-block-wide shell.

### Was the premise right?

The design assumes rendering other players is a large enough share of the frame
to be worth attacking. With Xenon off:

| Visible players | Share of frame time spent rendering other players |
|---:|---:|
| 10 | 21% |
| 25 | 38% |
| 50 | 51% |
| 100 | 63% |
| 200 | 72% |

On this machine, in this scene, yes. On a real server, where packet handling and
world updates also compete for the frame, the share will be lower, and so will
the benefit.

## 7. What has *not* been measured

- **Skin atlasing.** It is implemented, it works, and it is **off by default**.
  It appears in no benchmark in this document, so Xenon makes no performance
  claim about it at all. It also restricts itself to modern 64x64 skins, caps out
  at 256 of them, and routes them through a translucent render type, so it is
  capable of changing how players look. Treat it as experimental.
- **Any machine other than the one in section 1.** No discrete GPU, no AMD or
  NVIDIA driver, no Linux or macOS, no high resolution.
- **Real servers.** Every number here comes from a synthetic local crowd.
- **Shader packs.** No run included Iris or a shader pack. Skin atlasing is
  auto-disabled when Iris is present for that reason.
- **Interaction with other optimization mods.** No benchmark here had another
  optimization mod installed, and running alongside each of them in every
  combination has not been exhaustively tested. What is verified is that Xenon
  loads and runs standalone and that the detection pass reports what it found.
- **Crowds that are close rather than deep.** The harness can do this
  (`-PbenchNear=true`), and by inspection Xenon is inactive in that case because
  no distance threshold is crossed, but no numbers for it are published here.

## 8. Reproducing this

Requires JDK 21, a GPU, and about forty minutes.

    git clone https://github.com/SpeedyCoder1192/xenon.git
    cd xenon

    # Four repetitions of the matrix in each order. Each rep launches a client
    # and quits itself; the whole thing takes about 40 minutes.
    benchmarks/run-matrix.sh 4 forward
    benchmarks/run-matrix.sh 4 reverse

    # Copy the CSVs it wrote next to the published ones, then rebuild every table.
    cp versions/1.21.8/run/xenon-bench/paired-*.csv benchmarks/data/
    node benchmarks/analyse.mjs

`benchmarks/analyse.mjs` prints every table in sections 5 and 6 as Markdown.
Each number in this document is copied from its output; none were typed by hand.

A single run, if you want to vary one thing:

    ./gradlew :1.21.8:runBenchmark \
      -PbenchSpec=0,10,25,50,100,200 \
      -PbenchLabel=my-run \
      -PbenchVariants="none;outer,trim,cape,helditem;outer,trim,cape,helditem,nametag" \
      -PbenchGear=true \
      -PbenchQuit=true

| Property | Meaning |
|---|---|
| `benchSpec` | Player counts to sweep, or `sweep` for the default |
| `benchVariants` | Feature sets to compare, separated by `;`. Names: `outer`, `trim`, `cape`, `helditem`, `nametag`, `atlas`, plus `none` and `all` |
| `benchGear` | Give the crowd armor, trims, elytras and held items |
| `benchNear` | Pack the crowd close instead of deep, so no LOD threshold is crossed |
| `benchScreenshot` | Capture a frame per step, for checking visual parity |
| `benchQuit` | Quit the client when the sweep finishes |

In-game equivalents, usable on a real server: `/xenon bench <counts>`,
`/xenon hud`, `/xenon status`.

## 9. Raw data

Everything is exactly as the harness wrote it, no post-processing.

| Path | What it is |
|---|---|
| `benchmarks/data/paired-rN-*.csv` | The published dataset, forward order, 2026-10-04 |
| `benchmarks/data/paired-rev-rN-*.csv` | The published dataset, reverse order, 2026-10-04 |
| `benchmarks/data/archive/2026-08-22-battery-saver/paired-rN-*.csv` | Earlier session, battery saver, forward order only |
| `benchmarks/data/archive/2026-08-22-battery-saver/unpaired/` | Earliest runs, one configuration per client launch |

**Do not draw conclusions from the `unpaired/` files.** They compare different
client launches, and section 1 explains why that is meaningless on this machine.
They are kept only so the record is complete, including the runs whose numbers
did not hold up.

The first line of every CSV records the configuration the harness believed it
was running: label, Minecraft version, and whether each feature was active.
