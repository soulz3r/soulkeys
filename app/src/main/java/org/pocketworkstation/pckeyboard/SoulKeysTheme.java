package org.pocketworkstation.pckeyboard;

/** Named keyboard palettes. IDs are stable profile data, labels may change. */
public final class SoulKeysTheme {
    private SoulKeysTheme() {}

    private static final String[] IDS = {
        "phosphor", "phosphor-dim", "phosphor-amber", "phosphor-ice",
        "phosphor-violet", "phosphor-rose", "phosphor-cyan", "phosphor-mint",
        "phosphor-red", "phosphor-high-contrast", "amber", "mono",
        "catppuccin-latte", "catppuccin-frappe", "catppuccin-macchiato", "catppuccin-mocha",
        "dracula", "dracula-soft", "dracula-alucard", "tokyo-night", "tokyo-storm", "tokyo-moon", "tokyo-day",
        "everforest-dark", "everforest-medium", "everforest-light",
        "gruvbox-dark", "gruvbox-light", "nord", "rose-pine", "rose-pine-moon",
        "kanagawa-wave", "kanagawa-dragon", "kanagawa-lotus",
        "one-dark", "solarized-dark", "solarized-light", "monokai-pro",
        "github-dark", "github-light", "ayu-dark", "ayu-mirage", "ayu-light", "material-ocean"
    };

    public static boolean isValid(String id) {
        if (id == null) return false;
        if (id.startsWith("custom:")) return customPalette(id) != null;
        for (String candidate : IDS) if (candidate.equals(id)) return true;
        return false;
    }

    private static int parseHex(String value) {
        if (value == null || !value.matches("#[0-9A-Fa-f]{6}")) return -1;
        try {
            return 0xff000000 | Integer.parseInt(value.substring(1), 16);
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    private static int[] customPalette(String id) {
        if (id == null || !id.startsWith("custom:")) return null;
        String[] values = id.substring(7).split(",", -1);
        if (values.length != 7) return null;
        int[] result = new int[7];
        for (int i = 0; i < values.length; i++) {
            result[i] = parseHex(values[i]);
            if (result[i] == -1) return null;
        }
        return result;
    }

    private static int[] palette(String id) {
        int[] custom = customPalette(id);
        if (custom != null) return custom;
        switch (id == null ? "phosphor" : id) {
            case "phosphor-dim": return colors(0xff101713,0xff18221c,0xff202c24,0xffd0dbc9,0xff849b83,0xffa8c99b,0xffc1e6ad);
            case "phosphor-amber": return colors(0xff17130c,0xff211a10,0xff302415,0xffffdfaa,0xffb69a70,0xffffc66d,0xffffd28c);
            case "phosphor-ice": return colors(0xff101820,0xff18232d,0xff22313d,0xffd4e8f2,0xff8ba8ba,0xff9bd7e8,0xffb7e8f4);
            case "phosphor-violet": return colors(0xff171321,0xff211a30,0xff302342,0xffe5d8ff,0xffa99bc7,0xffc6a6ff,0xffd7c0ff);
            case "phosphor-rose": return colors(0xff1d1318,0xff2b1c23,0xff3a2630,0xffffdce6,0xffb99aa6,0xffffa9c5,0xffffc0d4);
            case "phosphor-cyan": return colors(0xff101a1d,0xff17272b,0xff20363b,0xffd3f1f1,0xff86b5b8,0xff70d6d0,0xff9bf0e7);
            case "phosphor-mint": return colors(0xff101914,0xff18251d,0xff22352a,0xffd5eadc,0xff8eaa98,0xff8fe0b0,0xffb2f2c8);
            case "phosphor-red": return colors(0xff1c1112,0xff2b191a,0xff3b2425,0xffffdddd,0xffb58c8c,0xffff7777,0xffffaaaa);
            case "phosphor-high-contrast": return colors(0xff080c09,0xff101912,0xff1b2a1e,0xfff2fff2,0xffb0c7b0,0xff9cff75,0xffc0ff9e);
            case "amber": return colors(0xff15120d,0xff211b12,0xff302719,0xffffcc80,0xffa88a60,0xffffcc80,0xffffd99e);
            case "mono": return colors(0xff111111,0xff1c1c1c,0xff2b2b2b,0xffe8e8e8,0xff929292,0xffd0d0d0,0xfff0f0f0);
            case "catppuccin-latte": return colors(0xffeff1f5,0xffe6e9ef,0xffdce0e8,0xff4c4f69,0xff7c7f93,0xff8839ef,0xff7287fd);
            case "catppuccin-frappe": return colors(0xff303446,0xff292c3c,0xff414559,0xffc6d0f5,0xffa5adce,0xffca9ee6,0xffbabbf1);
            case "catppuccin-macchiato": return colors(0xff24273a,0xff1e2030,0xff363a4f,0xffcad3f5,0xffa5adcb,0xffc6a0f6,0xffb7bdf8);
            case "catppuccin-mocha": return colors(0xff1e1e2e,0xff181825,0xff313244,0xffcdd6f4,0xffa6adc8,0xffcba6f7,0xffb4befe);
            case "dracula": return colors(0xff282a36,0xff21222c,0xff343746,0xfff8f8f2,0xffaeb0c0,0xffbd93f9,0xffff79c6);
            case "dracula-soft": return colors(0xff292d3e,0xff222638,0xff383e54,0xffd9e0ee,0xffa6accd,0xffc792ea,0xff89ddff);
            case "dracula-alucard": return colors(0xfff8f8f2,0xffeeeeea,0xffe3e3dc,0xff282a36,0xff777777,0xff644ac9,0xffa3144d);
            case "tokyo-night": return colors(0xff1a1b26,0xff16161e,0xff24283b,0xffc0caf5,0xff7982a9,0xff7aa2f7,0xffbb9af7);
            case "tokyo-storm": return colors(0xff24283b,0xff1f2335,0xff343b58,0xffc0caf5,0xff8b95b8,0xff7aa2f7,0xffbb9af7);
            case "tokyo-moon": return colors(0xff222436,0xff1b1d2b,0xff2f334d,0xffc8d3f5,0xff828bb8,0xff82aaff,0xffc099ff);
            case "tokyo-day": return colors(0xffe1e2e7,0xffd5d6db,0xffc4c8da,0xff3760bf,0xff6172a0,0xff2e7de9,0xff9854f1);
            case "everforest-dark": return colors(0xff2d353b,0xff272e33,0xff3d484d,0xffd3c6aa,0xff9da9a0,0xffa7c080,0xffa7c080);
            case "everforest-medium": return colors(0xff343f44,0xff2e383c,0xff475258,0xffd3c6aa,0xffa0ada5,0xffa7c080,0xffa7c080);
            case "everforest-light": return colors(0xfff3ead3,0xffe9dfc7,0xffdcd2bc,0xff5c6a72,0xff87928a,0xff8da101,0xff8da101);
            case "gruvbox-dark": return colors(0xff282828,0xff1d2021,0xff3c3836,0xffebdbb2,0xffa89984,0xfffabd2f,0xfffe8019);
            case "gruvbox-light": return colors(0xfffbf1c7,0xfff2e5bc,0xffebdbb2,0xff3c3836,0xff928374,0xffb57614,0xffaf3a03);
            case "nord": return colors(0xff2e3440,0xff272d38,0xff3b4252,0xffeceff4,0xffaeb8c8,0xff88c0d0,0xff81a1c1);
            case "rose-pine": return colors(0xff191724,0xff1f1d2e,0xff26233a,0xffe0def4,0xff908caa,0xffc4a7e7,0xffebbcba);
            case "rose-pine-moon": return colors(0xff232136,0xff2a273f,0xff393552,0xffe0def4,0xff908caa,0xffc4a7e7,0xffea9a97);
            case "kanagawa-wave": return colors(0xff1f1f28,0xff2a2a37,0xff363646,0xffdcd7ba,0xff727169,0xff7e9cd8,0xff98bb6c);
            case "kanagawa-dragon": return colors(0xff181616,0xff282727,0xff393836,0xffc5c9c5,0xff737c73,0xff8ba4b0,0xffa3b88c);
            case "kanagawa-lotus": return colors(0xfff2ecbc,0xffe7dfae,0xffd9d2a0,0xff545464,0xff8a8980,0xff4d699b,0xff6f894e);
            case "one-dark": return colors(0xff282c34,0xff21252b,0xff3e4451,0xffabb2bf,0xff7f848e,0xff61afef,0xffc678dd);
            case "solarized-dark": return colors(0xff002b36,0xff073642,0xff16434d,0xff839496,0xff586e75,0xff268bd2,0xff2aa198);
            case "solarized-light": return colors(0xfffdf6e3,0xffeee8d5,0xffe4ddc8,0xff657b83,0xff93a1a1,0xff268bd2,0xff2aa198);
            case "monokai-pro": return colors(0xff2d2a2e,0xff221f22,0xff403c41,0xfffcfcfa,0xff939293,0xffffd866,0xff78dce8);
            case "github-dark": return colors(0xff0d1117,0xff161b22,0xff30363d,0xffe6edf3,0xff8b949e,0xff2f81f7,0xff3fb950);
            case "github-light": return colors(0xffffffff,0xfff6f8fa,0xffeaeef2,0xff1f2328,0xff656d76,0xff0969da,0xff1a7f37);
            case "ayu-dark": return colors(0xff0b0e14,0xff11151c,0xff1b202b,0xffbfbdb6,0xff565b66,0xffe6b450,0xffe6b450);
            case "ayu-mirage": return colors(0xff1f2430,0xff242936,0xff343f4c,0xffcbccc6,0xff707a8c,0xffffcc66,0xffd4bfff);
            case "ayu-light": return colors(0xfffafafa,0xfff0f0f0,0xffe6e6e6,0xff5c6166,0xff8a9199,0xfff29718,0xff399ee6);
            case "material-ocean": return colors(0xff0f111a,0xff171c2b,0xff292d3e,0xff8f93a2,0xff676e95,0xff82aaff,0xffc792ea);
            default: return colors(0xff151822,0xff1b1f2a,0xff222b36,0xffc6cad8,0xff8991a6,0xffb8e49b,0xffb8e49b);
        }
    }

    private static int[] colors(int background, int function, int pressed,
            int text, int hint, int accent, int cursor) {
        return new int[]{background,function,pressed,text,hint,accent,cursor};
    }
    public static int background(String id) { return palette(id)[0]; }
    /** Keyboard deck color. Keycap colors must remain visibly distinct from this surface. */
    public static int keyboardBackground(String id) {
        int color = palette(id)[0];
        int red = (color >>> 16) & 0xff;
        int green = (color >>> 8) & 0xff;
        int blue = color & 0xff;
        int luminance = (red * 299 + green * 587 + blue * 114) / 1000;
        float scale = luminance > 150 ? 0.88f : 0.56f;
        return 0xff000000
                | (Math.round(red * scale) << 16)
                | (Math.round(green * scale) << 8)
                | Math.round(blue * scale);
    }
    public static int functionBackground(String id) { return palette(id)[1]; }
    public static int pressedBackground(String id) { return palette(id)[2]; }
    public static int text(String id, int fallback) { return isValid(id) ? palette(id)[3] : fallback; }
    public static int hint(String id, int fallback) { return isValid(id) ? palette(id)[4] : fallback; }
    public static int accent(String id) { return palette(id)[5]; }
    public static int cursor(String id, int fallback) { return isValid(id) ? palette(id)[6] : fallback; }

    /** Linearly interpolates all ARGB channels between two colors. */
    public static int blend(int from, int to, float amount) {
        float p = Float.isNaN(amount) || Float.isInfinite(amount)
                ? 0.0f : Math.max(0.0f, Math.min(1.0f, amount));
        int alpha = Math.round(((from >>> 24) & 0xff)
                + (((to >>> 24) & 0xff) - ((from >>> 24) & 0xff)) * p);
        int red = Math.round(((from >>> 16) & 0xff)
                + (((to >>> 16) & 0xff) - ((from >>> 16) & 0xff)) * p);
        int green = Math.round(((from >>> 8) & 0xff)
                + (((to >>> 8) & 0xff) - ((from >>> 8) & 0xff)) * p);
        int blue = Math.round((from & 0xff) + ((to & 0xff) - (from & 0xff)) * p);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    /** Multiplies a color's own ARGB alpha by an independent 0..100 opacity control. */
    public static int withOpacity(int color, int opacityPercent) {
        int percent = Math.max(0, Math.min(100, opacityPercent));
        int alpha = ((color >>> 24) & 0xff) * percent / 100;
        return (color & 0x00ffffff) | (alpha << 24);
    }
}
