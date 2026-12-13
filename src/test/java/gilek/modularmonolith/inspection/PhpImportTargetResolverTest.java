package gilek.modularmonolith.inspection;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.intellij.psi.PsiElement;
import com.jetbrains.php.lang.psi.elements.PhpClass;
import com.jetbrains.php.lang.psi.elements.PhpReference;
import com.jetbrains.php.lang.psi.elements.PhpUse;

import java.lang.reflect.Proxy;

public final class PhpImportTargetResolverTest {

    @Test
    void resolvesClassImportsAndAliases() {
        PhpClass target = proxy(PhpClass.class);
        PhpReference resolved = reference(target);
        check(PhpImportTargetResolver.resolve(declaration(resolved, false, false, null)) == target, "Resolved class is returned");
        check(PhpImportTargetResolver.resolve(declaration(resolved, false, false, "Alias")) == target, "Aliases use the real target rather than their local name");
        check(PhpImportTargetResolver.resolve(declaration(null, false, false, null)) == null, "Incomplete imports are skipped");
        check(PhpImportTargetResolver.resolve(declaration(reference(null), false, false, null)) == null, "Unresolved imports are skipped");
        check(PhpImportTargetResolver.resolve(declaration(reference(proxy(PsiElement.class)), false, false, null)) == null, "Non-class targets are skipped");
        check(PhpImportTargetResolver.resolve(declaration(resolved, true, false, null)) == null, "Function imports are outside class inspection scope");
        check(PhpImportTargetResolver.resolve(declaration(resolved, false, true, null)) == null, "Constant imports are outside class inspection scope");
    }

    private static PhpUse declaration(PhpReference reference, boolean function, boolean constant, String alias) {
        return (PhpUse) Proxy.newProxyInstance(PhpUse.class.getClassLoader(), new Class<?>[]{PhpUse.class}, (object, method, arguments) -> switch (method.getName()) {
            case "getTargetReference" -> reference;
            case "isOfFunction" -> function;
            case "isOfConst" -> constant;
            case "getAliasName", "getName" -> alias;
            default -> throw new AssertionError("Unexpected import method: " + method.getName());
        });
    }

    private static PhpReference reference(PsiElement target) {
        return (PhpReference) Proxy.newProxyInstance(PhpReference.class.getClassLoader(), new Class<?>[]{PhpReference.class}, (object, method, arguments) -> {
            if (method.getName().equals("resolve")) {
                return target;
            }
            throw new AssertionError("Unexpected reference method: " + method.getName());
        });
    }

    private static <T> T proxy(Class<T> type) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (object, method, arguments) -> {
            throw new AssertionError("Unexpected target method: " + method.getName());
        }));
    }

    private static void check(boolean condition, String message) {
        Assertions.assertTrue(condition, message);
    }
}
