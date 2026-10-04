// Turns the raw benchmark CSVs in benchmarks/data/ into the tables published in
// BENCHMARKS.md and README.md. Run with: node benchmarks/analyse.mjs
//
// Every number in those tables comes out of this script. None are typed by hand.
//
// Files named paired-rN.csv measured the variants in the order off -> lod -> full.
// Files named paired-rev-rN.csv measured them in the order full -> lod -> off.
// Both orders are needed: the machine drifts during a step, so whichever variant
// runs last gets a small free advantage. Reporting each order separately, and the
// mean of the two, separates Xenon's effect from that drift.

import fs from "node:fs";
import path from "node:path";

const DIR = path.join(import.meta.dirname, "data");

// The CSV "variant" field itself contains commas, so columns are read from the
// right-hand end, where the layout is fixed.
const COLS = [
  "frames", "mean_fps", "low1pct_fps", "mean_frame_ms", "p95_frame_ms", "p99_frame_ms",
  "mean_render_ms", "mean_player_render_ms", "mean_other_entity_ms", "player_share_pct",
  "immediate_draws_per_frame", "player_draws_per_frame", "players_per_frame",
  "min_players", "max_players", "throttled",
];

const OFF = "none";
const LOD = "outer,trim,cape,helditem";
const FULL = "outer,trim,cape,helditem,nametag";

const COUNTS = [0, 10, 25, 50, 100, 200];
const CONTROLS = [0, 10]; // Xenon provably changes nothing at these counts.

const median = (xs) => {
  const s = [...xs].sort((a, b) => a - b);
  return s.length % 2 ? s[(s.length - 1) / 2] : (s[s.length / 2 - 1] + s[s.length / 2]) / 2;
};
const mean = (xs) => xs.reduce((a, b) => a + b, 0) / xs.length;
const pct = (from, to) => (to / from - 1) * 100;
const sign = (x, digits = 1) => `${x >= 0 ? "+" : ""}${x.toFixed(digits)}%`;

function load(order) {
  const re = order === "forward" ? /^paired-r\d+.*\.csv$/ : /^paired-rev-r\d+.*\.csv$/;
  const files = fs.readdirSync(DIR).filter((f) => re.test(f)).sort();
  const cell = new Map();
  const reps = [];
  for (const file of files) {
    const rep = file.match(/-(r\d+)-/)[1];
    reps.push(rep);
    for (const line of fs.readFileSync(path.join(DIR, file), "utf8").split(/\r?\n/)) {
      if (!line || line.startsWith("#") || line.startsWith("players,")) continue;
      const parts = line.split(",");
      const players = Number(parts[0]);
      const tail = parts.slice(parts.length - COLS.length);
      const variant = parts.slice(1, parts.length - COLS.length).join(",");
      const row = Object.fromEntries(COLS.map((c, i) => [c, tail[i]]));
      if (row.throttled === "true") {
        throw new Error(`${file}: ${players}/${variant} ran frame-rate capped; not a valid row`);
      }
      cell.set(`${rep}|${players}|${variant}`, row);
    }
  }
  const get = (rep, n, v, col) => {
    const row = cell.get(`${rep}|${n}|${v}`);
    if (!row) throw new Error(`${order}: missing row ${rep}/${n}/${v}`);
    return Number(row[col]);
  };
  return {
    order,
    files,
    reps,
    series: (n, v, col) => reps.map((r) => get(r, n, v, col)),
    deltas: (n, v, col) => reps.map((r) => pct(get(r, n, OFF, col), get(r, n, v, col))),
  };
}

const sets = ["forward", "reverse"].map(load).filter((s) => s.reps.length > 0);
if (sets.length === 0) throw new Error(`no paired-*.csv found in ${DIR}`);

for (const s of sets) {
  console.log(`${s.order}: ${s.reps.length} reps (${s.files.join(", ")})`);
}
console.log();

// ---------------------------------------------------------------- order control

console.log("## Order control: counts at which Xenon cannot change anything");
console.log();
console.log("| Players | Order | Off | Default on | Measured change | Per-rep |");
console.log("|---:|---|---:|---:|---:|---|");
for (const n of CONTROLS) {
  for (const s of sets) {
    const off = median(s.series(n, OFF, "mean_fps"));
    const on = median(s.series(n, FULL, "mean_fps"));
    const d = s.deltas(n, FULL, "mean_fps");
    console.log(`| ${n} | ${s.order} | ${off.toFixed(0)} | ${on.toFixed(0)} | ${sign(pct(off, on))} | ${d.map((x) => sign(x)).join(", ")} |`);
  }
}
console.log();
for (const n of CONTROLS) {
  const perOrder = sets.map((s) => median(s.deltas(n, FULL, "mean_fps")));
  console.log(`  ${n} players: order-neutral estimate ${sign(mean(perOrder))} ` +
    `(${sets.map((s, i) => `${s.order} ${sign(perOrder[i])}`).join(", ")})`);
}
console.log();
console.log("  A non-zero figure here is pure measurement error. Treat it as the floor");
console.log("  below which no frame-rate claim is meaningful.");
console.log();

// ------------------------------------------------------------------- fps tables

function fpsTable(title, variant) {
  console.log(`## ${title}`);
  console.log();
  const head = ["Players", ...sets.map((s) => `${s.order} off`), ...sets.map((s) => `${s.order} on`),
    ...sets.map((s) => `${s.order} change`), "Order-neutral"];
  console.log(`| ${head.join(" | ")} |`);
  console.log(`|${head.map(() => "---:").join("|")}|`);
  for (const n of COUNTS.filter((c) => c > 0)) {
    const offs = sets.map((s) => median(s.series(n, OFF, "mean_fps")));
    const ons = sets.map((s) => median(s.series(n, variant, "mean_fps")));
    const ds = sets.map((s) => median(s.deltas(n, variant, "mean_fps")));
    console.log(`| ${n} | ${offs.map((x) => x.toFixed(0)).join(" | ")} | ${ons.map((x) => x.toFixed(0)).join(" | ")} | ${ds.map((x) => sign(x)).join(" | ")} | **${sign(mean(ds))}** |`);
  }
  console.log();
}

fpsTable("Mean frame rate, default features (distance LOD + nametag culling)", FULL);
fpsTable("Mean frame rate, distance LOD only", LOD);

console.log("## Per-repetition spread, default features, mean fps");
console.log();
console.log("| Players | Order | Per-rep change |");
console.log("|---:|---|---|");
for (const n of COUNTS.filter((c) => c > 0)) {
  for (const s of sets) {
    console.log(`| ${n} | ${s.order} | ${s.deltas(n, FULL, "mean_fps").map((x) => sign(x)).join(", ")} |`);
  }
}
console.log();

console.log("## 1% low frame rate, default features");
console.log();
console.log(`| Players | ${sets.map((s) => `${s.order} off | ${s.order} on | ${s.order} change`).join(" | ")} | Order-neutral |`);
console.log(`|---:|${sets.map(() => "---:|---:|---:|").join("")}---:|`);
for (const n of COUNTS.filter((c) => c > 0)) {
  const cells = [];
  const ds = [];
  for (const s of sets) {
    const off = median(s.series(n, OFF, "low1pct_fps"));
    const on = median(s.series(n, FULL, "low1pct_fps"));
    const d = median(s.deltas(n, FULL, "low1pct_fps"));
    ds.push(d);
    cells.push(off.toFixed(0), on.toFixed(0), sign(d));
  }
  console.log(`| ${n} | ${cells.join(" | ")} | **${sign(mean(ds))}** |`);
}
console.log();

// --------------------------------------------------------------- mechanism data

console.log("## Time spent rendering other players, per frame (ms)");
console.log();
console.log(`| Players | ${sets.map((s) => `${s.order} off | ${s.order} on | ${s.order} change`).join(" | ")} | Order-neutral |`);
console.log(`|---:|${sets.map(() => "---:|---:|---:|").join("")}---:|`);
for (const n of COUNTS.filter((c) => c > 0)) {
  const cells = [];
  const ds = [];
  for (const s of sets) {
    const off = median(s.series(n, OFF, "mean_player_render_ms"));
    const on = median(s.series(n, FULL, "mean_player_render_ms"));
    const d = median(s.deltas(n, FULL, "mean_player_render_ms"));
    ds.push(d);
    cells.push(off.toFixed(2), on.toFixed(2), sign(d));
  }
  console.log(`| ${n} | ${cells.join(" | ")} | **${sign(mean(ds))}** |`);
}
console.log();

console.log("## Draw submissions inside player rendering, per frame");
console.log();
console.log("These are counts, not timings, and are identical between runs of the same");
console.log("configuration. The spread column proves it.");
console.log();
console.log("| Players | Off | LOD only | Default on | Change, default | Spread across all reps |");
console.log("|---:|---:|---:|---:|---:|---:|");
for (const n of COUNTS.filter((c) => c > 0)) {
  const all = (v) => sets.flatMap((s) => s.series(n, v, "player_draws_per_frame"));
  const off = median(all(OFF));
  const lod = median(all(LOD));
  const on = median(all(FULL));
  const spread = Math.max(...all(OFF)) - Math.min(...all(OFF));
  console.log(`| ${n} | ${off.toFixed(0)} | ${lod.toFixed(0)} | ${on.toFixed(0)} | ${sign(pct(off, on))} | ${spread.toFixed(1)} |`);
}
console.log();

console.log("## How the two default features split the draw-call saving");
console.log();
console.log("| Players | Total removed | By distance LOD | By nametag culling |");
console.log("|---:|---:|---:|---:|");
for (const n of COUNTS.filter((c) => c > 0)) {
  const all = (v) => sets.flatMap((s) => s.series(n, v, "player_draws_per_frame"));
  const off = median(all(OFF));
  const lod = median(all(LOD));
  const on = median(all(FULL));
  console.log(`| ${n} | ${(off - on).toFixed(0)} | ${(off - lod).toFixed(0)} | ${(lod - on).toFixed(0)} |`);
}
console.log();

console.log("## Share of frame time spent rendering other players, Xenon off");
console.log();
console.log("| Players | Share | Per-rep |");
console.log("|---:|---:|---|");
for (const n of COUNTS.filter((c) => c > 0)) {
  const all = sets.flatMap((s) => s.series(n, OFF, "player_share_pct"));
  console.log(`| ${n} | ${median(all).toFixed(0)}% | ${all.map((x) => x.toFixed(0) + "%").join(", ")} |`);
}
console.log();

console.log("## Absolute frame rates differ between sessions; ratios do not");
console.log();
console.log("| Players | Order | Off, mean fps |");
console.log("|---:|---|---:|");
for (const n of COUNTS) {
  for (const s of sets) {
    console.log(`| ${n} | ${s.order} | ${median(s.series(n, OFF, "mean_fps")).toFixed(0)} |`);
  }
}
