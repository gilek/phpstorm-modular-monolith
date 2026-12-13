package gilek.modularmonolith.inspection;

import gilek.modularmonolith.config.ProjectConfig;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public final class BoundaryPolicyTest {
    private static final ProjectConfig CONFIG = ProjectConfig.fromText("""
            {
                "root_dir": "src/Module",
                "contract_dir": "src/Module/<module>/Public",
                "shared_modules": ["Shared", "Common"]
            }
            """);

    @Test
    void validatesModuleImportBoundaries() {
        String source = "/repo/src/Module/Product/Service/Creator.php";
        allowed(CONFIG, source, "/repo/src/Module/Product/Repository/InternalRepository.php");
        allowed(CONFIG, source, "/repo/src/Module/Order/Public/OrderProviderInterface.php");
        allowed(CONFIG, source, "/repo/src/Module/Order/Public/DTO/OrderDTO.php");
        allowed(CONFIG, source, "/repo/src/Module/Shared/Internal/Utility.php");
        allowed(CONFIG, source, "/repo/src/Module/Common/Anything.php");
        allowed(CONFIG, source, "/repo/vendor/vendor/package/ExternalClass.php");
        allowed(CONFIG, source, "/repo/src/Service/LegacyService.php");
        allowed(CONFIG, "/repo/tests/Module/Product/Test.php", "/repo/src/Module/Order/Internal.php");
        allowed(CONFIG, source, "/another-project/src/Module/Order/Internal.php");
        allowed(CONFIG, source, null);
        forbidden(CONFIG, source, "/repo/src/Module/Order/Repository/OrderRepository.php", "Product", "Order");
        forbidden(CONFIG, source, "/repo/src/Module/Order/Publicity/NotPublic.php", "Product", "Order");
        forbidden(CONFIG, source, "/repo/src/Module/Order/Public/../Internal/NotPublic.php", "Product", "Order");
        forbidden(CONFIG, "/repo/src/Module/Shared/Utility.php", "/repo/src/Module/Order/Internal.php", "Shared", "Order");
        forbidden(CONFIG, "/repo/src/Module/Product/Public/Provider.php", "/repo/src/Module/Order/Internal.php", "Product", "Order");
        forbidden(CONFIG, source, "/repo/src/Module/Service Agreement/Internal.php", "Product", "Service Agreement");
        allowed(CONFIG, source, "/repo/src/Module/Service Agreement/Public/Interface.php");

        ProjectConfig noContract = ProjectConfig.fromText("{\"root_dir\":\"src/Module\"}");
        allowed(noContract, source, "/repo/src/Module/Order/Internal.php");
        allowed(ProjectConfig.fromText(null), source, "/repo/src/Module/Order/Internal.php");
        allowed(ProjectConfig.fromText("{}"), source, "/repo/src/Module/Order/Internal.php");
        allowed(CONFIG, null, "/repo/src/Module/Order/Internal.php");

        ProjectConfig custom = ProjectConfig.fromText("""
                {
                    "root_dir": "packages",
                    "contract_dir": "packages/<module>/API",
                    "shared_modules": ["Platform Core"]
                }
                """);
        allowed(custom, "/repo/packages/Product/Private.php", "/repo/packages/Order/API/Provider.php");
        allowed(custom, "/repo/packages/Product/Private.php", "/repo/packages/Platform Core/Private.php");
        forbidden(custom, "/repo/packages/Product/Private.php", "/repo/packages/Order/Internal.php", "Product", "Order");
        forbidden(custom, "/repo/packages/Product/Private.php", "/repo/packages/Order/APIs/Private.php", "Product", "Order");

        BoundaryPolicy.Violation violation = BoundaryPolicy.check(CONFIG, "/repo", source, "/repo/src/Module/Order/Internal.php");
        check(violation.message("\\App\\Order\\Internal").contains("Product"), "Error identifies source module");
        check(violation.message("\\App\\Order\\Internal").contains("Order"), "Error identifies target module");
        check(violation.message("\\App\\Order\\Internal").contains("\\App\\Order\\Internal"), "Error identifies resolved class");
        check(violation.message("\\App\\Order\\Internal").equals("Module 'Product' cannot import internal class '\\App\\Order\\Internal' from module 'Order'."), "Error message contains only the violation");
    }

    private static void allowed(ProjectConfig config, String source, String target) {
        check(BoundaryPolicy.check(config, "/repo", source, target) == null, "Import should be allowed: " + target);
    }

    private static void forbidden(ProjectConfig config, String source, String target, String sourceModule, String targetModule) {
        BoundaryPolicy.Violation violation = BoundaryPolicy.check(config, "/repo", source, target);
        check(violation != null, "Import should be forbidden: " + target);
        check(violation.sourceModule().equals(sourceModule), "Source module is identified correctly");
        check(violation.targetModule().equals(targetModule), "Target module is identified correctly");
    }

    private static void check(boolean condition, String message) {
        Assertions.assertTrue(condition, message);
    }
}
