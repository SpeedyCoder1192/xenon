package com.sca.xenon.bench;

import com.sca.xenon.profile.FrameProfiler;

import java.util.Arrays;

public final class FrameStats {

    private final long[] wallNanos;
    private final long[] renderNanos;
    private final long[] playerNanos;
    private final long[] otherEntityNanos;
    private final int[] drawCalls;
    private final int[] playerDrawCalls;
    private final int[] playersRendered;
    private int count;
    private boolean overflowed;

    public FrameStats(int capacity) {
        this.wallNanos = new long[capacity];
        this.renderNanos = new long[capacity];
        this.playerNanos = new long[capacity];
        this.otherEntityNanos = new long[capacity];
        this.drawCalls = new int[capacity];
        this.playerDrawCalls = new int[capacity];
        this.playersRendered = new int[capacity];
    }

    public void record(FrameProfiler.Frame frame) {
        if (count >= wallNanos.length) {
            overflowed = true;
            return;
        }
        wallNanos[count] = frame.wallNanos();
        renderNanos[count] = frame.frameNanos();
        playerNanos[count] = frame.playerNanos();
        otherEntityNanos[count] = frame.otherEntityNanos();
        drawCalls[count] = frame.drawCalls();
        playerDrawCalls[count] = frame.drawCallsInPlayers();
        playersRendered[count] = frame.playersRendered();
        count++;
    }

    public int frameCount() {
        return count;
    }

    public boolean overflowed() {
        return overflowed;
    }

    public Summary summarise() {
        if (count == 0) return Summary.EMPTY;

        long[] sortedWall = Arrays.copyOf(wallNanos, count);
        Arrays.sort(sortedWall);

        long wallSum = 0, renderSum = 0, playerSum = 0, otherSum = 0;
        long drawSum = 0, playerDrawSum = 0, playersSum = 0;
        for (int i = 0; i < count; i++) {
            wallSum += wallNanos[i];
            renderSum += renderNanos[i];
            playerSum += playerNanos[i];
            otherSum += otherEntityNanos[i];
            drawSum += drawCalls[i];
            playerDrawSum += playerDrawCalls[i];
            playersSum += playersRendered[i];
        }

        double meanWallMs = wallSum / (double) count / 1e6;
        double p95Ms = sortedWall[Math.min(count - 1, (int) (count * 0.95))] / 1e6;
        double p99Ms = sortedWall[Math.min(count - 1, (int) (count * 0.99))] / 1e6;

        int lowCount = Math.max(1, count / 100);
        long lowSum = 0;
        for (int i = count - lowCount; i < count; i++) lowSum += sortedWall[i];
        double lowMeanMs = lowSum / (double) lowCount / 1e6;

        int minPlayers = Integer.MAX_VALUE, maxPlayers = 0;
        for (int i = 0; i < count; i++) {
            if (playersRendered[i] < minPlayers) minPlayers = playersRendered[i];
            if (playersRendered[i] > maxPlayers) maxPlayers = playersRendered[i];
        }

        double meanRenderMs = renderSum / (double) count / 1e6;
        double meanPlayerMs = playerSum / (double) count / 1e6;
        double meanOtherMs = otherSum / (double) count / 1e6;

        return new Summary(
                count,
                meanWallMs,
                meanWallMs == 0 ? 0 : 1000.0 / meanWallMs,
                p95Ms,
                p99Ms,
                lowMeanMs == 0 ? 0 : 1000.0 / lowMeanMs,
                meanRenderMs,
                meanPlayerMs,
                meanOtherMs,
                renderSum == 0 ? 0 : playerSum * 100.0 / renderSum,
                drawSum / (double) count,
                playerDrawSum / (double) count,
                playersSum / (double) count,
                minPlayers,
                maxPlayers
        );
    }

    public record Summary(
            int frames,
            double meanFrameMs,
            double meanFps,
            double p95FrameMs,
            double p99FrameMs,
            double onePercentLowFps,
            double meanRenderMs,
            double meanPlayerRenderMs,
            double meanOtherEntityRenderMs,
            double playerSharePercent,
            double drawCallsPerFrame,
            double playerDrawCallsPerFrame,
            double playersPerFrame,
            int minPlayersRendered,
            int maxPlayersRendered
    ) {
        public static final Summary EMPTY =
                new Summary(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
    }
}
