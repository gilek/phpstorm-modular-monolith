package gilek.modularmonolith.inspection;

import gilek.modularmonolith.config.ProjectConfig;

import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiFile;
import com.jetbrains.php.lang.psi.elements.PhpClass;
import com.jetbrains.php.lang.psi.elements.PhpUse;

public final class ImportValidator {
    private ImportValidator() {
    }

    public static Validation validate(ProjectConfig config, String projectPath, String sourcePath, PhpUse declaration) {
        PhpClass target = PhpImportTargetResolver.resolve(declaration);
        if (target == null) {
            return null;
        }
        PsiFile targetFile = target.getContainingFile();
        VirtualFile targetVirtualFile = targetFile == null ? null : targetFile.getVirtualFile();
        if (targetVirtualFile == null) {
            return null;
        }
        BoundaryPolicy.Violation violation = BoundaryPolicy.check(config, projectPath, sourcePath, targetVirtualFile.getPath());
        return violation == null ? null : new Validation(violation, target.getFQN());
    }

    public record Validation(BoundaryPolicy.Violation violation, String className) {
        public String message() {
            return violation.message(className);
        }
    }
}
