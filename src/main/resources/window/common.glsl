// ---- Portals: the window maps ----
// A portal's window is a stack of maps in invisible item frames at the ring.
// Every item-frame map is drawn by the text pipeline with its own 128x128
// texture as Sampler0, so these shaders can read a map whole. Each map holds
// two horizontal layers of the place on the other side (64 across, 63 deep,
// side by side), a header row (which layers, where the portal is, how open it
// is, and a table of materials), and below that up to 32 of the real block
// textures those layers use. Every pixel is a SYMBOL 0..240, each a map colour
// of its own: a texel, a number in the header, or a cell's material and light.

// Which symbol a map colour is, by a perfect hash: the plugin chose the colour
// for every symbol so that this small table is all it takes. A table of every
// colour is what the obvious way needs, and a driver copies a table into each
// of the many places it is read: with one, linking this took half a minute.
const uint SPW_SHIFTS[32] = uint[](@SHIFTS@);
const uint SPW_MUL = @MUL@u;
// The colours that are not symbols: the two that say a map is a window's, and water's four.
const ivec2 SPW_MARKS = ivec2(@MARKS@);
const ivec4 SPW_WATER = ivec4(@WATER@);

const int SPW_W = 128;
const int SPW_D = 63;
const int SPW_LAYERS = 1;
const int SPW_TABLE = 16;
// The far side's dimension, its fog colour (three fields) and this side's dimension.
const int SPW_ENV = 122;
// The far side's block (x and z, each four digits, modulo 2^28) and its facing.
const int SPW_FAR = 111;
// How many of the material table's entries, from the first, are full blocks.
const int SPW_OCCLUDERS = 120;
// The cloud map's own fields: whether it holds clouds, where the far side is, the clouds' clock.
const int CLOUD_FIELDS = 16;
const int SPW_CLEAR = 240;
const int SPW_BASE = @BASE@;

int spw_key(vec4 texel) {
    ivec3 c = ivec3(round(texel.rgb * 255.0));
    return (c.r << 16) | (c.g << 8) | c.b;
}

// The symbol a texel is, or -1 where the map is empty. Only right for a map
// colour, which every other pixel of a window's map is.
int spw_code(vec4 texel) {
    if (texel.a < 0.5) return -1;
    uint x = uint(spw_key(texel)) * SPW_MUL;
    uint bucket = x >> 25;
    return int(((x >> 8) + (SPW_SHIFTS[bucket >> 2] >> ((bucket & 3u) * 8u))) & 255u);
}

int spw_sym(ivec2 p) {
    return spw_code(texelFetch(Sampler0, p, 0));
}

// The header row, under the two layers.
int spw_field(int i) {
    return spw_sym(ivec2(i, SPW_D));
}

bool spw_is_window_map() {
    if (textureSize(Sampler0, 0) != ivec2(128, 128)) return false;
    return spw_key(texelFetch(Sampler0, ivec2(0, SPW_D), 0)) == SPW_MARKS.x
        && spw_key(texelFetch(Sampler0, ivec2(1, SPW_D), 0)) == SPW_MARKS.y;
}
