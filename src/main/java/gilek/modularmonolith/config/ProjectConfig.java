package gilek.modularmonolith.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.awt.Color;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record ProjectConfig(List<String> moduleRoots, Map<String, Color> moduleColors,
                             String contractPath, Set<String> sharedModules) {
    public static final String FILE_NAME = "modular-monolith.jsonc";
    private static final int MAX_CONFIG_SIZE = 16_384;
    private static final ProjectConfig DISABLED = new ProjectConfig(List.of(), Map.of(), null, Set.of());

    public ProjectConfig {
        moduleRoots = List.copyOf(moduleRoots);
        moduleColors = Map.copyOf(moduleColors);
        sharedModules = Set.copyOf(sharedModules);
    }

    public static ProjectConfig load(String projectPath) {
        if (projectPath == null || projectPath.isBlank()) {
            return DISABLED;
        }

        try {
            Path file = Path.of(projectPath).resolve(FILE_NAME);
            if (!Files.isRegularFile(file) || Files.size(file) > MAX_CONFIG_SIZE) {
                return DISABLED;
            }
            return fromText(Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException | IllegalArgumentException exception) {
            return DISABLED;
        }
    }

    public static ProjectConfig fromText(String text) {
        if (text == null || text.length() > MAX_CONFIG_SIZE) {
            return DISABLED;
        }

        JsonObject configuration;
        try (JsonReader reader = new JsonReader(new StringReader(text))) {
            reader.setStrictness(Strictness.LENIENT);
            JsonElement parsed = JsonParser.parseReader(reader);
            if (!parsed.isJsonObject() || reader.peek() != JsonToken.END_DOCUMENT) {
                return DISABLED;
            }
            configuration = parsed.getAsJsonObject();
        } catch (IOException | JsonParseException exception) {
            return DISABLED;
        }

        List<String> configuredRoots = readRoots(configuration.get("root_dir"));
        if (configuredRoots == null) {
            return DISABLED;
        }
        Set<String> roots = new LinkedHashSet<>();
        for (String value : configuredRoots) {
            String candidate = value.trim().replace('\\', '/');
            if (candidate.isEmpty()) {
                continue;
            }
            try {
                Path root = Path.of(candidate).normalize();
                if (root.isAbsolute() || root.toString().isBlank()
                        || root.startsWith("..") || candidate.matches("^[A-Za-z]:.*")) {
                    return DISABLED;
                }
                roots.add(root.toString().replace('\\', '/'));
            } catch (InvalidPathException exception) {
                return DISABLED;
            }
        }

        Map<String, Color> colors = new LinkedHashMap<>();
        JsonElement configuredColors = configuration.get("colors");
        if (configuredColors != null && !configuredColors.isJsonNull()) {
            if (!configuredColors.isJsonObject()) {
                return DISABLED;
            }
            for (Map.Entry<String, JsonElement> entry : configuredColors.getAsJsonObject().entrySet()) {
                if (entry.getKey().isBlank() || !isString(entry.getValue())) {
                    continue;
                }
                Color color = parseColor(entry.getValue().getAsString());
                if (color != null) {
                    colors.put(entry.getKey().trim(), color);
                }
            }
        }

        String contractPath = null;
        JsonElement configuredContract = configuration.get("contract_dir");
        if (configuredContract != null && !configuredContract.isJsonNull()) {
            if (!isString(configuredContract)) {
                return DISABLED;
            }
            String candidate = configuredContract.getAsString().trim().replace('\\', '/');
            if (!candidate.isEmpty()) {
                if (!isSafeRelativePath(candidate.replace("<module>", "module"))) {
                    return DISABLED;
                }
                contractPath = candidate;
            }
        }

        Set<String> sharedModules = new LinkedHashSet<>();
        JsonElement configuredSharedModules = configuration.get("shared_modules");
        if (configuredSharedModules != null && !configuredSharedModules.isJsonNull()) {
            if (!configuredSharedModules.isJsonArray()) {
                return DISABLED;
            }
            for (JsonElement module : configuredSharedModules.getAsJsonArray()) {
                if (!isString(module)) {
                    return DISABLED;
                }
                String name = module.getAsString().trim();
                if (!name.isEmpty()) {
                    sharedModules.add(name);
                }
            }
        }

        return new ProjectConfig(List.copyOf(roots), colors, contractPath, sharedModules);
    }

    private static boolean isSafeRelativePath(String value) {
        try {
            Path path = Path.of(value).normalize();
            return !path.isAbsolute() && !path.toString().isBlank()
                    && !path.startsWith("..") && !value.matches("^[A-Za-z]:.*");
        } catch (InvalidPathException exception) {
            return false;
        }
    }

    private static List<String> readRoots(JsonElement configuredRoots) {
        if (isString(configuredRoots)) {
            return List.of(configuredRoots.getAsString().split(","));
        }
        if (configuredRoots == null || !configuredRoots.isJsonArray()) {
            return null;
        }

        List<String> roots = new ArrayList<>();
        for (JsonElement root : configuredRoots.getAsJsonArray()) {
            if (!isString(root)) {
                return null;
            }
            roots.add(root.getAsString());
        }
        return roots;
    }

    private static boolean isString(JsonElement value) {
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString();
    }

    private static Color parseColor(String value) {
        String color = value.trim();
        if (!color.matches("#[0-9a-fA-F]{6}")) {
            return null;
        }
        return new Color(Integer.parseInt(color.substring(1), 16));
    }

    public Path resolveContractPath(String projectPath, String module) {
        if (contractPath == null || projectPath == null || projectPath.isBlank()
                || module == null || module.isBlank() || isSharedModule(module)
                || module.equals(".") || module.equals("..") || module.contains("/") || module.contains("\\")) {
            return null;
        }
        try {
            Path root = Path.of(projectPath).normalize();
            Path resolved = root.resolve(contractPath.replace("<module>", module)).normalize();
            return resolved.startsWith(root) ? resolved : null;
        } catch (InvalidPathException exception) {
            return null;
        }
    }

    public boolean isSharedModule(String module) {
        return sharedModules.contains(module);
    }

    public boolean isEnabled() {
        return !moduleRoots.isEmpty();
    }
}
