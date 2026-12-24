package ai.resourcepack.addons.portals.window;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Which blocks a window tints, against the list the game tints itself. */
class BlockTintsTest {

    private static final int GRASS = 0x91BD59;
    private static final int FOLIAGE = 0x77AB2F;
    private static final int NONE = 0xFFFFFF;

    private static void check(int expected, String... names) {
        for (String name : names) assertEquals(expected, BlockTints.of(name, GRASS, FOLIAGE), name);
    }

    @Test
    void tintsWhatTheGameTints() {
        check(NONE, "cherry_leaves", "pale_oak_leaves", "azalea_leaves", "flowering_azalea_leaves", "stone");
        check(FOLIAGE, "oak_leaves", "jungle_leaves", "acacia_leaves", "dark_oak_leaves", "mangrove_leaves", "vine");
        check(GRASS, "grass_block", "short_grass", "tall_grass", "fern", "large_fern", "sugar_cane", "bush",
                "pink_petals", "wildflowers");
        check(0x619961, "spruce_leaves");
        check(0x80A755, "birch_leaves");
    }
}
