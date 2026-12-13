package gilek.modularmonolith.inspection;

import gilek.modularmonolith.config.ProjectConfig;
import gilek.modularmonolith.config.ModulePathResolver;

import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.codeInspection.ProblemHighlightType;
import com.intellij.codeInspection.ProblemsHolder;
import com.intellij.openapi.project.DumbService;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import com.jetbrains.php.lang.psi.elements.PhpUse;
import org.jetbrains.annotations.NotNull;

public final class ImportBoundaryInspection extends LocalInspectionTool {
    @Override
    public @NotNull PsiElementVisitor buildVisitor(@NotNull ProblemsHolder holder, boolean isOnTheFly) {
        Project project = holder.getFile().getProject();
        VirtualFile sourceFile = holder.getFile().getVirtualFile();
        ProjectConfig config = ProjectConfig.load(project.getBasePath());
        if (sourceFile == null || !config.isEnabled() || config.contractPath() == null
                || DumbService.getInstance(project).isDumb()
                || ModulePathResolver.findModule(project.getBasePath(), sourceFile.getPath(), config.moduleRoots()) == null) {
            return PsiElementVisitor.EMPTY_VISITOR;
        }

        return new PsiElementVisitor() {
            @Override
            public void visitElement(@NotNull PsiElement element) {
                if (!(element instanceof PhpUse declaration) || DumbService.getInstance(project).isDumb()) {
                    return;
                }
                ImportValidator.Validation validation = ImportValidator.validate(config, project.getBasePath(), sourceFile.getPath(), declaration);
                if (validation != null) {
                    holder.registerProblem(declaration, validation.message(), ProblemHighlightType.GENERIC_ERROR);
                }
            }
        };
    }
}
