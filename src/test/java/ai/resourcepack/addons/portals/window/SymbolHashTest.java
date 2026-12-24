package ai.resourcepack.addons.portals.window;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SymbolHashTest {

    /** As many distinct colours as asked for, no two sets alike. */
    private static int[] colours(int count, long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        Set<Integer> out = new HashSet<>();
        while (out.size() < count) {
            out.add(random.nextInt(0x1000000));
        }
        return out.stream().mapToInt(Integer::intValue).toArray();
    }

    @Test
    void everySymbolIsOneColourAndEveryColourIsItsOwn() {
        for (int count = 243; count <= 252; count++) {
            for (int seed = 0; seed < 5; seed++) {
                int[] colours = colours(count, seed);
                SymbolHash hash = SymbolHash.of(colours, MapColours.SYMBOLS);
                Set<Integer> codes = new HashSet<>();
                for (int colour : colours) {
                    assertTrue(codes.add(hash.code(colour)), "two colours share a symbol");
                }
                for (int symbol = 0; symbol < MapColours.SYMBOLS; symbol++) {
                    assertTrue(codes.contains(symbol), "nothing stands for " + symbol);
                }
                assertEquals(32, hash.packed().split(",").length);
            }
        }
    }

    @Test
    void theSameColoursAlwaysGiveTheSameSymbols() {
        int[] colours = colours(244, 7);
        int[] turned = colours.clone();
        for (int i = 0; i < turned.length; i++) {
            turned[i] = colours[turned.length - 1 - i];
        }
        SymbolHash a = SymbolHash.of(colours, MapColours.SYMBOLS);
        SymbolHash b = SymbolHash.of(turned, MapColours.SYMBOLS);
        for (int colour : colours) {
            assertEquals(a.code(colour), b.code(colour));
        }
    }

    @Test
    void tooFewColoursIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> SymbolHash.of(colours(200, 1), MapColours.SYMBOLS));
    }
}
