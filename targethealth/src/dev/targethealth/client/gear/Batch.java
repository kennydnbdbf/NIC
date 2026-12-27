package dev.targethealth.client.gear;

import java.util.BitSet;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;
import java.util.function.IntSupplier;

/** Walks a fixed list of items once, at most one click per tick. Knows nothing of Minecraft, so it can be tested. */
final class Batch {
    static final int SETTLE = 10; // ticks the server gets to undo a refused move before the count

    private final int size;
    private final BooleanSupplier open;
    private final IntPredicate ready, moved;
    private final IntConsumer click;
    private final IntSupplier delayMs;
    private final BitSet clicked = new BitSet();
    private int next, since = 1000;
    private boolean over;
    private String text;

    Batch(int size, BooleanSupplier open, IntPredicate ready, IntConsumer click, IntPredicate moved, IntSupplier delayMs) {
        this.size = size;
        this.open = open;
        this.ready = ready;
        this.click = click;
        this.moved = moved;
        this.delayMs = delayMs;
        progress();
    }

    static int ticks(int ms) {
        return Math.max(1, (ms + 49) / 50);
    }

    boolean over() {
        return over;
    }

    /** Progress while running, the result afterwards. */
    String text() {
        return text;
    }

    void tick() {
        if (over) return;
        if (!open.getAsBoolean()) {
            over = true;
            text = "Stopped at " + next + "/" + size;
            return;
        }
        since++;
        if (next < size) {
            if (since < ticks(delayMs.getAsInt())) return;
            while (next < size) {
                int i = next++; // before the click: whatever happens, this item is never tried again
                if (!ready.test(i)) continue;
                clicked.set(i);
                since = 0;
                click.accept(i);
                break;
            }
            progress();
        } else if (since >= SETTLE) {
            over = true;
            text = "Added " + clicked.stream().filter(moved).count() + "/" + size;
        }
    }

    private void progress() {
        text = "Adding items\u2026 " + next + "/" + size;
    }
}
