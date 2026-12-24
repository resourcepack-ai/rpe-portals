package ai.resourcepack.addons.portals.window;

/** Which blocks the game tints, and with what: the list its own renderer keeps, which no data file holds. */
final class BlockTints {

    private BlockTints() {
    }

    /** What colour the game tints a block's tinted faces with, as it does for these. */
    static int of(String name, int grass, int foliage) {
        // Drawn as they are, though cherry and pale oak use the model whose faces ask for a tint.
        if (name.equals("cherry_leaves") || name.equals("pale_oak_leaves") || name.contains("azalea_leaves")) return 0xFFFFFF;
        if (name.equals("spruce_leaves")) return 0x619961;
        if (name.equals("birch_leaves")) return 0x80A755;
        if (name.equals("lily_pad")) return 0x208030;
        if (name.contains("leaves") || name.contains("vine")) return foliage;
        if (name.equals("grass_block") || name.contains("grass") || name.contains("fern") || name.equals("sugar_cane")
                || name.equals("bush") || name.equals("pink_petals") || name.equals("wildflowers")) return grass;
        if (name.equals("leaf_litter")) return 0xA37546;
        if (name.equals("water_cauldron")) return 0x3F76E4;
        if (name.contains("stem")) return 0xE0C71C;
        return 0xFFFFFF;
    }
}
