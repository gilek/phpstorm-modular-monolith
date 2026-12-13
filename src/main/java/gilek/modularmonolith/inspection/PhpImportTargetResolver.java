package gilek.modularmonolith.inspection;

import com.intellij.psi.PsiElement;
import com.jetbrains.php.lang.psi.elements.PhpClass;
import com.jetbrains.php.lang.psi.elements.PhpReference;
import com.jetbrains.php.lang.psi.elements.PhpUse;

final class PhpImportTargetResolver {
    private PhpImportTargetResolver() {
    }

    static PhpClass resolve(PhpUse declaration) {
        if (declaration.isOfFunction() || declaration.isOfConst()) {
            return null;
        }
        PhpReference reference = declaration.getTargetReference();
        if (reference == null) {
            return null;
        }
        PsiElement resolved = reference.resolve();
        return resolved instanceof PhpClass phpClass ? phpClass : null;
    }
}
