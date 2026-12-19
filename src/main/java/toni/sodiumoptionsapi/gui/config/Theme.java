package toni.sodiumoptionsapi.gui.config;

/** The colors (0xAARRGGBB) of one mod's entry, headings and controls. */
record Theme(int base, int light, int dim) {
    private static final int[] FALLBACKS = {0xECD58C, 0xF0A8A0, 0xA9C8F5, 0xD3B5F0, 0xF3BE8E, 0xB9DE95, 0xF2AFD0, 0x9CD9E8};

    static final Theme SODIUM = new Theme(0xFF94E4D3, 0xFFCCFDEE, 0xFF7A9C9B);

    /** The theme for a mod's own color, or one picked by its id so that it stays the same. */
    static Theme of(String modId, Integer rgb) {
        int base = rgb != null ? rgb : FALLBACKS[Math.floorMod(modId.hashCode(), FALLBACKS.length)];
        int light = mix(base, 0xFFFFFF, 0.5F);
        return new Theme(0xFF000000 | base, 0xFF000000 | light, 0xFF000000 | mix(light, 0x000000, 0.32F));
    }

    private static int mix(int from, int to, float amount) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = from >> shift & 0xFF;
            int b = to >> shift & 0xFF;
            out |= Math.round(a + (b - a) * amount) << shift;
        }
        return out;
    }
}
