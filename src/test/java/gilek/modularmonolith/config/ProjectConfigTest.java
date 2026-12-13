package gilek.modularmonolith.config;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public final class ProjectConfigTest {

    @Test
    void parsesJsoncConfiguration() throws IOException {
        check(ProjectConfig.FILE_NAME.equals("modular-monolith.jsonc"), "Configuration uses the new project name");
        check(!ProjectConfig.fromText(null).isEnabled(), "Null configuration disables the plugin");
        check(!ProjectConfig.fromText("").isEnabled(), "Empty configuration disables the plugin");
        check(!ProjectConfig.fromText("root_dir=src/Module").isEnabled(), "The previous Properties format is no longer supported");
        check(!ProjectConfig.fromText("{}").isEnabled(), "Missing roots disable the plugin");
        check(!ProjectConfig.fromText(withRoot(" , , ")).isEnabled(), "Empty roots disable the plugin");
        check(ProjectConfig.fromText(withRoot("src/Module")).moduleRoots().equals(List.of("src/Module")), "One configured root is parsed");
        check(ProjectConfig.fromText(withRoot("src/Module, packages")).moduleRoots().equals(List.of("src/Module", "packages")), "Comma-separated roots remain supported");
        check(ProjectConfig.fromText("{\"root_dir\":[\"src/Module\",\"packages\"]}").moduleRoots().equals(List.of("src/Module", "packages")), "JSON arrays support multiple roots");
        check(ProjectConfig.fromText("{\"root_dir\":[\" src/Module \",\"src/./Module\"]}").moduleRoots().equals(List.of("src/Module")), "Equivalent roots are deduplicated");
        check(ProjectConfig.fromText(withRoot("backend/src/Modules")).isEnabled(), "Nested roots are supported");
        for (String invalidRoot : List.of("/outside", "../outside", "src/Module, ../outside", "C:/outside", ".", "")) {
            check(!ProjectConfig.fromText(withRoot(invalidRoot)).isEnabled(), "Invalid root must disable the plugin: " + invalidRoot);
        }
        for (String invalidRoots : List.of("null", "true", "123", "{}", "[]", "[\"src/Module\",false]", "[\"src/Module\",null]", "[\"src/Module\",\"../outside\"]")) {
            check(!ProjectConfig.fromText("{\"root_dir\":" + invalidRoots + "}").isEnabled(), "Invalid JSON roots must disable the plugin");
        }
        for (String invalid : List.of("null", "[]", "true", "123", "{", "{\"root_dir\":}", "{\"root_dir\":\"src/Module\"", withRoot("src/Module") + " {}", "/* unfinished", "// comment only\n")) {
            check(!ProjectConfig.fromText(invalid).isEnabled(), "Malformed or incomplete configuration disables the plugin");
        }
        check(!ProjectConfig.fromText(withRoot("x".repeat(16_385))).isEnabled(), "Oversized configuration is disabled");
        check(!ProjectConfig.load(null).isEnabled(), "Missing project path disables the plugin");

        ProjectConfig commented = ProjectConfig.fromText("""
                // Per-project module indicator
                {
                    "root_dir": "src/Module", // Module folders
                    /* Custom colors */
                    "colors": {
                        "Product": "#4A90D9",
                        "Order": "#7850A0"
                    }
                }
                // Final comment
                """);
        check(commented.isEnabled(), "Line, block, inline and trailing comments are supported");
        check(commented.moduleColors().get("Product").equals(new Color(74, 144, 217)), "Hex RGB colors are parsed");
        check(commented.moduleColors().get("Order").equals(new Color(120, 80, 160)), "Multiple colors are parsed");
        check(!commented.moduleColors().containsKey("Integration"), "Unspecified modules retain automatic colors");
        check(ProjectConfig.fromText(withColors("{\"Product\":\"#aBcDeF\"}")).moduleColors().get("Product").equals(new Color(171, 205, 239)), "Mixed-case hexadecimal is supported");
        check(ProjectConfig.fromText(withColors("{\"Żółć\":\"#abcdef\"}")).moduleColors().containsKey("Żółć"), "Unicode module names are preserved");
        check(ProjectConfig.fromText(withColors("{\"Product\":\"#111111\",\"Product\":\"#222222\"}")).moduleColors().get("Product").equals(new Color(34, 34, 34)), "The last duplicate color wins");
        check(!ProjectConfig.fromText("{\"colors\":{\"Product\":\"#4A90D9\"}}").isEnabled(), "Colors alone do not enable the plugin");
        check(ProjectConfig.fromText(withColors("{\"Service Agreement\":\"#4A90D9\"}")).moduleColors().containsKey("Service Agreement"), "Spaces within module names are preserved");
        check(ProjectConfig.fromText(withColors("{\"Service // Agreement\":\"#4A90D9\",\"Name /* text */\":\"#7850A0\"}")).moduleColors().size() == 2, "Comment markers inside JSON strings are preserved");
        check(ProjectConfig.fromText(withRoot("src//Module")).moduleRoots().equals(List.of("src/Module")), "Slashes in JSON strings are not treated as comments");
        check(ProjectConfig.fromText(withColors("{\"\":\"#123456\",\"Order\":\"#7850A0\"}")).moduleColors().equals(Map.of("Order", new Color(120, 80, 160))), "Blank module names are ignored");
        check(ProjectConfig.fromText(withColors("null")).isEnabled(), "Null optional colors keep automatic colors");
        for (String invalidColors : List.of("[]", "123", "true", "\"Product:#4A90D9\"")) {
            check(!ProjectConfig.fromText(withColors(invalidColors)).isEnabled(), "Colors must be a JSON object");
        }
        for (String invalidColor : List.of("#123", "#gggggg", "#12345678", "256,0,0", "-1,0,0", "1,2", "1,2,3,4", "", "red", "abcdef", "0xabcdef", "120,80,160")) {
            ProjectConfig invalid = ProjectConfig.fromText(withColors("{\"Product\":\"" + invalidColor + "\"}"));
            check(invalid.isEnabled(), "Invalid color must not disable module detection");
            check(!invalid.moduleColors().containsKey("Product"), "Invalid RGB must fall back to automatic module color");
        }
        for (String invalidColor : List.of("null", "true", "123456", "[]", "{}")) {
            check(ProjectConfig.fromText(withColors("{\"Product\":" + invalidColor + "}")).moduleColors().isEmpty(), "Non-string color values are ignored");
        }

        Path directory = Files.createTempDirectory("module-indicator-config-test-");
        Path file = directory.resolve(ProjectConfig.FILE_NAME);
        try {
            check(!ProjectConfig.load(directory.toString()).isEnabled(), "Missing file disables the plugin");
            Files.writeString(file, withRoot("src/Module"));
            check(ProjectConfig.load(directory.toString()).isEnabled(), "Creating configuration enables the plugin");
            Files.writeString(file, "{\"root_dir\":\"packages\",\"colors\":{\"Product\":\"#4A90D9\"}}");
            check(ProjectConfig.load(directory.toString()).moduleRoots().equals(List.of("packages")), "Saved changes are read");
            check(ProjectConfig.load(directory.toString()).moduleColors().get("Product").equals(new Color(74, 144, 217)), "Color overrides are loaded from disk");
            Files.writeString(file, commentedText());
            check(ProjectConfig.load(directory.toString()).isEnabled(), "UTF-8 JSONC is loaded from disk");
            Files.writeString(file, "");
            check(!ProjectConfig.load(directory.toString()).isEnabled(), "Clearing configuration disables the plugin");
            Files.delete(file);
            check(!ProjectConfig.load(directory.toString()).isEnabled(), "Deleting configuration disables the plugin");
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(directory);
        }
    }

    private static String withRoot(String root) {
        return "{\"root_dir\":\"" + root + "\"}";
    }

    private static String withColors(String colors) {
        return "{\"root_dir\":\"src/Module\",\"colors\":" + colors + "}";
    }

    private static String commentedText() {
        return "{/* Ustawienia */\"root_dir\":\"src/Module\",\"colors\":{\"Żółć\":\"#abcdef\"}}";
    }

    private static void check(boolean condition, String message) {
        Assertions.assertTrue(condition, message);
    }
}
