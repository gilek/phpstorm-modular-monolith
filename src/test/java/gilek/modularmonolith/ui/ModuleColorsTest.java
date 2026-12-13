package gilek.modularmonolith.ui;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.awt.Color;

public final class ModuleColorsTest {

    @Test
    void validatesModuleColorsAndContrast() {
        Color dark = new Color(30, 31, 34);
        Color light = Color.WHITE;
        Color foreground = new Color(220, 220, 220);

        Color product = ModuleColors.forModule("Product", dark, foreground);
        Color order = ModuleColors.forModule("Order", dark, foreground);
        check(product.equals(ModuleColors.forModule("Product", dark, foreground)), "Module color must be deterministic");
        check(!product.equals(order), "Different module names must produce different tints");
        check(!product.equals(dark), "Dark background should be tinted");
        check(!product.equals(ModuleColors.forModule("Product", light, Color.BLACK)), "Tint must adapt to editor background");
        check(Math.abs(ModuleColors.contrast(Color.WHITE, Color.BLACK) - 21.0) < 0.0001, "Black and white contrast must be 21");
        check(Math.abs(ModuleColors.contrast(Color.BLACK, Color.WHITE) - 21.0) < 0.0001, "Contrast must be symmetric");

        for (String module : new String[]{"Product", "Order", "Integration", "ServiceAgreement", "Checkout", "Pricing", "Żółć", "polygenelubricants"}) {
            Color darkColor = ModuleColors.forModule(module, dark, foreground);
            Color lightColor = ModuleColors.forModule(module, light, Color.BLACK);
            check(ModuleColors.contrast(darkColor, foreground) >= 4.5, "Dark theme must retain readable contrast for " + module);
            check(ModuleColors.contrast(lightColor, Color.BLACK) >= 4.5, "Light theme must retain readable contrast for " + module);
            check(!lightColor.equals(light), "Light background should be tinted for " + module);
        }

        Color override = new Color(74, 144, 217);
        check(ModuleColors.backgroundForModule("Product", dark, foreground, override).equals(override), "Configured background must be used without tinting");
        check(ModuleColors.backgroundForModule("Product", dark, foreground, null).equals(product), "Absent override must keep automatic module color");
        check(ModuleColors.readableForeground(Color.WHITE, Color.WHITE).equals(Color.BLACK), "White override must have dark text");
        check(ModuleColors.readableForeground(Color.BLACK, Color.BLACK).equals(Color.WHITE), "Black override must have light text");
        check(ModuleColors.readableForeground(dark, foreground).equals(foreground), "Readable editor foreground must be preserved");
        for (Color background : new Color[]{Color.BLACK, Color.WHITE, Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW, override, new Color(118, 118, 118)}) {
            Color text = ModuleColors.readableForeground(background, foreground);
            check(ModuleColors.contrast(background, text) >= 4.5, "Custom background must have readable text");
        }

        Color borderlineBackground = new Color(118, 118, 118);
        check(ModuleColors.forModule("Order", borderlineBackground, Color.WHITE).equals(borderlineBackground), "Unreadable tint must fall back to editor background");
    }

    private static void check(boolean condition, String message) {
        Assertions.assertTrue(condition, message);
    }
}
