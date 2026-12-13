package gilek.modularmonolith.ui;

import java.awt.Color;

final class ModuleColors {
    private static final double TINT_STRENGTH = 0.22;
    private static final double MINIMUM_CONTRAST = 4.5;

    private ModuleColors() {
    }

    static Color forModule(String module, Color background, Color foreground) {
        float hue = Math.floorMod(module.hashCode(), 360) / 360.0f;
        Color tint = Color.getHSBColor(hue, 0.65f, 0.85f);
        Color result = new Color(
                blend(background.getRed(), tint.getRed()),
                blend(background.getGreen(), tint.getGreen()),
                blend(background.getBlue(), tint.getBlue())
        );

        return contrast(result, foreground) >= MINIMUM_CONTRAST ? result : background;
    }

    static Color backgroundForModule(String module, Color background, Color foreground, Color override) {
        return override != null ? override : forModule(module, background, foreground);
    }

    static Color readableForeground(Color background, Color preferred) {
        if (contrast(background, preferred) >= MINIMUM_CONTRAST) {
            return preferred;
        }
        return contrast(background, Color.WHITE) > contrast(background, Color.BLACK) ? Color.WHITE : Color.BLACK;
    }

    static double contrast(Color first, Color second) {
        double firstLuminance = luminance(first);
        double secondLuminance = luminance(second);
        return (Math.max(firstLuminance, secondLuminance) + 0.05)
                / (Math.min(firstLuminance, secondLuminance) + 0.05);
    }

    private static int blend(int background, int tint) {
        return (int) Math.round(background * (1 - TINT_STRENGTH) + tint * TINT_STRENGTH);
    }

    private static double luminance(Color color) {
        return 0.2126 * linearize(color.getRed())
                + 0.7152 * linearize(color.getGreen())
                + 0.0722 * linearize(color.getBlue());
    }

    private static double linearize(int channel) {
        double value = channel / 255.0;
        return value <= 0.04045 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
    }
}
