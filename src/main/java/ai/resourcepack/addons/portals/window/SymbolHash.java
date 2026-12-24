package ai.resourcepack.addons.portals.window;

import java.util.Arrays;
import java.util.SplittableRandom;

/**
 * Gives every map colour a number of its own by arithmetic and one small
 * table, so the window's shader can turn a pixel back into its symbol.
 *
 * <p>The obvious way is a table from colour to symbol, over a thousand
 * numbers long to be looked up without a search. A graphics driver copies a
 * constant table into every place it is read, and the shader reads map
 * colours in dozens of places: with one, linking it froze a player's game for
 * half a minute the first time they loaded the pack. Which colour stands for
 * which symbol is ours to choose, though, so this looks for a multiplier under
 * which the colours fall one to a slot, helped by a shift for each of 128
 * groups of them, and the slot IS the symbol.
 *
 * <p>The same colours always give the same answer, so a pack and the maps
 * drawn beside it agree across restarts.
 */
final class SymbolHash {

    private static final int BUCKETS = 128;
    private static final int SLOTS = 256;

    private final int multiplier;
    private final int[] shifts;

    private SymbolHash(int multiplier, int[] shifts) {
        this.multiplier = multiplier;
        this.shifts = shifts;
    }

    /**
     * A hash that puts {@code colours} (distinct RGBs) one to a slot, with
     * every slot below {@code filled} taken and what is left over above them.
     */
    static SymbolHash of(int[] colours, int filled) {
        if (colours.length < filled || colours.length > SLOTS) {
            throw new IllegalArgumentException(colours.length + " colours for " + filled + " symbols");
        }
        int[] sorted = colours.clone();
        Arrays.sort(sorted);
        SplittableRandom random = new SplittableRandom(1);
        for (int tries = 0; tries < 100_000; tries++) {
            int multiplier = random.nextInt() | 1;
            int[] shifts = shiftsFor(sorted, multiplier, filled);
            if (shifts != null) {
                return new SymbolHash(multiplier, shifts);
            }
        }
        throw new IllegalStateException("No hash was found for this version's map colours");
    }

    /** The shift of every bucket, the fullest placed first, or null when this multiplier does not work out. */
    private static int[] shiftsFor(int[] colours, int multiplier, int filled) {
        int[][] slots = new int[BUCKETS][0];
        for (int colour : colours) {
            int x = colour * multiplier;
            int[] had = slots[x >>> 25];
            int[] now = Arrays.copyOf(had, had.length + 1);
            now[had.length] = x >>> 8 & 255;
            slots[x >>> 25] = now;
        }
        Integer[] order = new Integer[BUCKETS];
        Arrays.setAll(order, i -> i);
        Arrays.sort(order, (a, b) -> slots[b].length - slots[a].length);
        boolean[] taken = new boolean[SLOTS];
        int[] shifts = new int[BUCKETS];
        int spare = colours.length - filled;
        for (int bucket : order) {
            int[] want = slots[bucket];
            if (want.length == 0) {
                break;
            }
            int best = -1;
            int bestOver = Integer.MAX_VALUE;
            for (int shift = 0; shift < SLOTS && bestOver > 0; shift++) {
                int over = over(want, shift, taken, filled);
                if (over >= 0 && over <= spare && over < bestOver) {
                    best = shift;
                    bestOver = over;
                }
            }
            if (best < 0) {
                return null;
            }
            spare -= bestOver;
            shifts[bucket] = best;
            for (int slot : want) {
                taken[slot + best & 255] = true;
            }
        }
        return shifts;
    }

    /** How many of a bucket land past {@code filled} under a shift, or -1 when two would share a slot. */
    private static int over(int[] want, int shift, boolean[] taken, int filled) {
        int over = 0;
        for (int i = 0; i < want.length; i++) {
            int slot = want[i] + shift & 255;
            if (taken[slot]) {
                return -1;
            }
            for (int j = 0; j < i; j++) {
                if (want[j] == want[i]) {
                    return -1;
                }
            }
            if (slot >= filled) {
                over++;
            }
        }
        return over;
    }

    /** The slot a colour falls in. The shader's {@code spw_code} is this line. */
    int code(int rgb) {
        int x = rgb * multiplier;
        return (x >>> 8) + shifts[x >>> 25] & 255;
    }

    int multiplier() {
        return multiplier;
    }

    /** The shifts as GLSL unsigned numbers, four to each. */
    String packed() {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < BUCKETS; i += 4) {
            int word = shifts[i] | shifts[i + 1] << 8 | shifts[i + 2] << 16 | shifts[i + 3] << 24;
            out.append(i == 0 ? "" : ",").append(Integer.toUnsignedString(word)).append('u');
        }
        return out.toString();
    }
}
