package gilek.modularmonolith.config;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;

public final class ModulePathResolverTest {

    @Test
    void resolvesConfiguredModulePaths() {
        check("Product", "/repo", "/repo/src/Module/Product/Service/Factory.php");
        check("Order", "/repo", "/repo/src/Module/Order/Order.php");
        check("ServiceAgreement", "/repo", "/repo/src/Module/ServiceAgreement/Resources/config/services.yaml");
        check("Service Agreement", "/repo", "/repo/src/Module/Service Agreement/Service.php");
        check("Product", "/repo/", "/repo/src/Module/Product/Product.php");
        check("Product", "/repo", "/repo/src/module/Product/Product.php");
        check("Order", "/repo", "/repo/src/Module/Product/../Order/Order.php");
        check("Order", "/repo with spaces", "/repo with spaces/src/Module/Order/Order.php");
        check("Product", "C:\\repo", "C:\\repo\\src\\Module\\Product\\Product.php");
        check(null, "/repo", "/repo/tests/Module/Product/ProductTest.php");
        check(null, "/repo", "/repo/vendor/library/src/Module/Product/Product.php");
        check(null, "/repo", "/repo/src/Service/Product.php");
        check(null, "/repo", "/repo/src/Module/Product");
        check(null, "/repo", "/repo/src/Module");
        check(null, "/repo", "/repo/src/Module/Product/../../../Product.php");
        check(null, "/repo", "/repo-other/src/Module/Product/Product.php");
        check(null, "/repo", "/elsewhere/src/Module/Product/Product.php");
        check(null, "/repo", "/repo/README.md");
        check(null, null, "/repo/src/Module/Product/Product.php");
        check(null, "", "/repo/src/Module/Product/Product.php");
        check(null, "/repo", null);
        check(null, "/repo", "");
        check(null, "/repo", "/repo/src/Module/Product/\u0000.php");
        checkConfigured("Product", "/repo", "/repo/modules/Product/Product.php", List.of("modules"));
        checkConfigured("Order", "/repo", "/repo/backend/src/Modules/Order/Order.php", List.of("backend/src/Modules"));
        checkConfigured("Order", "/repo", "/repo/packages/Order/Order.php", List.of("src/Module", "packages"));
        checkConfigured(null, "/repo", "/repo/src/Module/Product/Product.php", List.of());
        checkConfigured(null, "/repo", "/repo/src/Module/Product/Product.php", List.of("modules"));
        checkConfigured(null, "/repo", "/elsewhere/Product/Product.php", List.of("../elsewhere"));
        checkConfigured(null, "/repo", "/repo/modules-extra/Product/Product.php", List.of("modules"));
    }

    private static void check(String expected, String root, String file) {
        checkConfigured(expected, root, file, List.of("src/Module", "src/module"));
    }

    private static void checkConfigured(String expected, String root, String file, List<String> modules) {
        String actual = ModulePathResolver.findModule(root, file, modules);
        Assertions.assertEquals(expected, actual, "Module resolution for " + file);
    }
}
