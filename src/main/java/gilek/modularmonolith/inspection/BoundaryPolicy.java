package gilek.modularmonolith.inspection;

import gilek.modularmonolith.config.ProjectConfig;
import gilek.modularmonolith.config.ModulePathResolver;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;

public final class BoundaryPolicy {
    private BoundaryPolicy() {
    }

    public static Violation check(ProjectConfig config, String projectPath, String sourcePath, String targetPath) {
        if (!config.isEnabled()) {
            return null;
        }
        String sourceModule = ModulePathResolver.findModule(projectPath, sourcePath, config.moduleRoots());
        String targetModule = ModulePathResolver.findModule(projectPath, targetPath, config.moduleRoots());
        if (sourceModule == null || targetModule == null || sourceModule.equals(targetModule) || config.isSharedModule(targetModule)) {
            return null;
        }

        Path apiDirectory = config.resolveContractPath(projectPath, targetModule);
        if (apiDirectory == null) {
            return null;
        }
        try {
            Path target = Path.of(targetPath.replace('\\', '/')).normalize();
            if (target.startsWith(apiDirectory) && !target.equals(apiDirectory)) {
                return null;
            }
        } catch (InvalidPathException exception) {
            return null;
        }
        return new Violation(sourceModule, targetModule);
    }

    public record Violation(String sourceModule, String targetModule) {
        public String message(String className) {
            return "Module '" + sourceModule + "' cannot import internal class '" + className
                    + "' from module '" + targetModule + "'.";
        }
    }
}
