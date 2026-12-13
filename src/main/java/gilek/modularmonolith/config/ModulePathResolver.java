package gilek.modularmonolith.config;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;

public final class ModulePathResolver {
    private ModulePathResolver() {
    }

    public static String findModule(String rootPath, String filePath, List<String> moduleRoots) {
        if (rootPath == null || rootPath.isBlank() || filePath == null || filePath.isBlank()) {
            return null;
        }

        try {
            Path root = Path.of(rootPath.replace('\\', '/')).normalize();
            Path file = Path.of(filePath.replace('\\', '/')).normalize();
            if (!file.startsWith(root)) {
                return null;
            }

            for (String configuredRoot : moduleRoots) {
                Path modules = root.resolve(configuredRoot.replace('\\', '/')).normalize();
                if (!modules.startsWith(root) || !file.startsWith(modules)) {
                    continue;
                }

                Path relative = modules.relativize(file);
                if (relative.getNameCount() >= 2) {
                    return relative.getName(0).toString();
                }
            }
        } catch (InvalidPathException exception) {
            return null;
        }
        return null;
    }
}
