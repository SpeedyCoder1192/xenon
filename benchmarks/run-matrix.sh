#!/usr/bin/env bash
# Reproduces the benchmark matrix published in BENCHMARKS.md.
#
#   benchmarks/run-matrix.sh [reps] [order]
#
#     reps   number of repetitions, default 4
#     order  "forward"  variants run off -> lod -> full   (default)
#            "reverse"  variants run full -> lod -> off
#
# Each rep launches a fresh Minecraft client, which creates or reopens the
# "XenonBench" superflat world, normalises it (noon, clear weather, no mob
# spawning, no random ticks), spawns the synthetic crowd, measures every
# player count against every feature variant in one session, writes a CSV to
# the run directory and quits.
#
# Measuring all three variants inside one client session is the whole point:
# frame rates on a thermally throttled laptop drift by tens of percent between
# launches, so only comparisons made minutes apart in the same process mean
# anything.
set -euo pipefail

cd "$(dirname "$0")/.."

REPS="${1:-4}"
ORDER="${2:-forward}"

MC_VERSION="1.21.8"
SWEEP="0,10,25,50,100,200"

OFF="none"
LOD="outer,trim,cape,helditem"
FULL="outer,trim,cape,helditem,nametag"

case "$ORDER" in
  forward) VARIANTS="$OFF;$LOD;$FULL"; TAG="paired" ;;
  reverse) VARIANTS="$FULL;$LOD;$OFF"; TAG="paired-rev" ;;
  *) echo "order must be 'forward' or 'reverse', got '$ORDER'" >&2; exit 2 ;;
esac

echo "matrix: $REPS reps, order=$ORDER, sweep=$SWEEP"
echo "variants: $VARIANTS"

for ((i = 1; i <= REPS; i++)); do
  echo "=== rep $i/$REPS ==="
  ./gradlew ":${MC_VERSION}:runBenchmark" \
    -PbenchSpec="$SWEEP" \
    -PbenchLabel="${TAG}-r${i}" \
    -PbenchVariants="$VARIANTS" \
    -PbenchGear=true \
    -PbenchQuit=true
done

echo "done. CSVs are in versions/${MC_VERSION}/run/xenon-bench/"
echo "copy them into benchmarks/data/ and run: node benchmarks/analyse.mjs"
