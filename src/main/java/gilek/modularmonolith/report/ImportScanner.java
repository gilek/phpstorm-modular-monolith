package gilek.modularmonolith.report;

import gilek.modularmonolith.config.ProjectConfig;
import gilek.modularmonolith.config.ModulePathResolver;
import gilek.modularmonolith.inspection.ImportValidator;

import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileTypes.FileTypeManager;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiManager;
import com.intellij.psi.search.FileTypeIndex;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.psi.util.PsiTreeUtil;
import com.jetbrains.php.lang.psi.elements.PhpUse;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class ImportScanner {
    private ImportScanner() {
    }

    public static ImportReport scan(Project project) {
        ProjectConfig config = ProjectConfig.load(project.getBasePath());
        if (!config.isEnabled()) {
            return new ImportReport(List.of(), 0, "Module validation is inactive: configure root_dir in modular-monolith.jsonc");
        }
        if (config.contractPath() == null) {
            return new ImportReport(List.of(), 0, "Configure contract_dir to validate module imports");
        }
        String basePath = project.getBasePath();
        if (basePath == null || project.isDisposed()) {
            return new ImportReport(List.of(), 0, "Project is unavailable");
        }

        List<ImportViolation> problems = new ArrayList<>();
        int scannedFiles = 0;
        for (VirtualFile file : FileTypeIndex.getFiles(FileTypeManager.getInstance().getFileTypeByExtension("php"), GlobalSearchScope.projectScope(project))) {
            ProgressManager.checkCanceled();
            if (!file.isValid() || ModulePathResolver.findModule(basePath, file.getPath(), config.moduleRoots()) == null) {
                continue;
            }
            PsiFile psiFile = PsiManager.getInstance(project).findFile(file);
            if (psiFile == null) {
                continue;
            }
            scannedFiles++;
            Document document = PsiDocumentManager.getInstance(project).getDocument(psiFile);
            for (PhpUse declaration : PsiTreeUtil.findChildrenOfType(psiFile, PhpUse.class)) {
                ProgressManager.checkCanceled();
                ImportValidator.Validation validation = ImportValidator.validate(config, basePath, file.getPath(), declaration);
                if (validation == null) {
                    continue;
                }
                int offset = declaration.getTextOffset();
                int line = document == null ? ImportViolation.lineAtOffset(psiFile.getText(), offset)
                        : document.getLineNumber(Math.min(offset, document.getTextLength())) + 1;
                String relativePath = Path.of(basePath).relativize(Path.of(file.getPath())).toString().replace('\\', '/');
                problems.add(new ImportViolation(file.getPath(), relativePath, line, offset,
                        validation.violation().sourceModule(), validation.violation().targetModule(), validation.className()));
            }
        }
        return new ImportReport(problems, scannedFiles, null);
    }
}
