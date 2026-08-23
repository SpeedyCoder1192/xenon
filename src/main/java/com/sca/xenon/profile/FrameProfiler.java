package com.sca.xenon.profile;

public final class FrameProfiler {

    private static boolean enabled;

    private static long playerNanos;
    private static long otherEntityNanos;
    private static int playersRendered;
    private static int otherEntitiesRendered;
    private static int drawCalls;
    private static int drawCallsInPlayers;

    private static long sectionStart;
    private static int sectionDepth;
    private static boolean sectionIsPlayer;

    private static long lastFrameEnd;

    private static Frame last = Frame.EMPTY;

    private static java.util.function.Consumer<Frame> listener;

    private FrameProfiler() {
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        if (enabled == value) return;
        enabled = value;
        resetFrame();
        lastFrameEnd = 0;
        last = Frame.EMPTY;
    }

    public static void beginEntity(boolean isPlayer) {
        if (sectionDepth++ > 0) return;
        sectionIsPlayer = isPlayer;
        sectionStart = System.nanoTime();
    }

    public static void endEntity() {
        if (sectionDepth == 0) return;
        if (--sectionDepth > 0) return;
        long elapsed = System.nanoTime() - sectionStart;
        if (sectionIsPlayer) {
            playerNanos += elapsed;
            playersRendered++;
        } else {
            otherEntityNanos += elapsed;
            otherEntitiesRendered++;
        }
        sectionIsPlayer = false;
    }

    public static void onDrawCall() {
        drawCalls++;
        if (sectionDepth > 0 && sectionIsPlayer) {
            drawCallsInPlayers++;
        }
    }

    public static void endFrame(long renderNanos) {
        long now = System.nanoTime();
        long wall = lastFrameEnd == 0 ? renderNanos : now - lastFrameEnd;
        lastFrameEnd = now;
        last = new Frame(renderNanos, wall, playerNanos, otherEntityNanos, playersRendered,
                otherEntitiesRendered, drawCalls, drawCallsInPlayers);
        resetFrame();
        if (listener != null) listener.accept(last);
    }

    private static void resetFrame() {
        playerNanos = 0;
        otherEntityNanos = 0;
        playersRendered = 0;
        otherEntitiesRendered = 0;
        drawCalls = 0;
        drawCallsInPlayers = 0;
        sectionDepth = 0;
        sectionIsPlayer = false;
    }

    public static void setListener(java.util.function.Consumer<Frame> value) {
        listener = value;
    }

    public static Frame last() {
        return last;
    }

    public record Frame(
            long frameNanos,
            long wallNanos,
            long playerNanos,
            long otherEntityNanos,
            int playersRendered,
            int otherEntitiesRendered,
            int drawCalls,
            int drawCallsInPlayers
    ) {
        public static final Frame EMPTY = new Frame(0, 0, 0, 0, 0, 0, 0, 0);

        public double playerSharePercent() {
            return frameNanos == 0 ? 0.0 : playerNanos * 100.0 / frameNanos;
        }

        public double frameMs() {
            return frameNanos / 1_000_000.0;
        }

        public double wallMs() {
            return wallNanos / 1_000_000.0;
        }

        public double playerMs() {
            return playerNanos / 1_000_000.0;
        }
    }
}
