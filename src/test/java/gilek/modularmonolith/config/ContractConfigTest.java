package gilek.modularmonolith.config;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

public final class ContractConfigTest {

    @Test
    void validatesContractsAndSharedModules() {
        ProjectConfig config = ProjectConfig.fromText("""
                {
                    "root_dir": "src/Module",
                    "contract_dir": "src/Module/<module>/Public",
                    "shared_modules": ["Shared", "Common"]
                }
                """);
        check(config.isEnabled(), "Contract settings do not disable module detection");
        check(config.moduleRoots().equals(List.of("src/Module")), "Existing module roots stay unchanged");
        check(config.contractPath().equals("src/Module/<module>/Public"), "Contract template is preserved");
        check(config.sharedModules().equals(Set.of("Shared", "Common")), "Shared modules are parsed");
        check(config.resolveContractPath("/repo", "Product").equals(Path.of("/repo/src/Module/Product/Public")), "Module placeholder is substituted");
        check(config.resolveContractPath("/repo", "Service Agreement").equals(Path.of("/repo/src/Module/Service Agreement/Public")), "Module names containing spaces are supported");
        check(config.resolveContractPath("/repo", "Żółć").equals(Path.of("/repo/src/Module/Żółć/Public")), "Unicode module names are supported");
        check(config.resolveContractPath("/repo", "Shared") == null, "Shared module has no contract path");
        check(config.resolveContractPath("/repo", "Common") == null, "Every shared module suppresses API navigation");
        check(config.isSharedModule("Shared"), "Shared status is exposed");
        check(!config.isSharedModule("Product"), "Normal modules are not marked shared");
        check(config.resolveContractPath(null, "Product") == null, "Missing project path is safe");
        check(config.resolveContractPath("", "Product") == null, "Empty project path is safe");
        check(config.resolveContractPath("/repo", null) == null, "Missing module name is safe");
        check(config.resolveContractPath("/repo", "") == null, "Empty module name is safe");
        check(config.resolveContractPath("/repo", "../outside") == null, "Module name cannot inject a relative path");
        check(config.resolveContractPath("/repo", "..") == null, "Parent directory is not a module name");
        check(config.resolveContractPath("/repo", "..\\outside") == null, "Backslashes cannot inject a module path");

        ProjectConfig repeated = withContract("contracts/<module>/<module>");
        check(repeated.resolveContractPath("/repo", "Product").equals(Path.of("/repo/contracts/Product/Product")), "Every placeholder is replaced");
        check(withContract("contracts/Public").resolveContractPath("/repo", "Product").equals(Path.of("/repo/contracts/Public")), "A template without a placeholder is allowed");
        check(withContract(" contracts/<module>/Public ").resolveContractPath("/repo", "Product").equals(Path.of("/repo/contracts/Product/Public")), "Outer whitespace is ignored");
        check(withContract("").isEnabled(), "Empty optional contract path does not disable plugin");
        check(withContract("").resolveContractPath("/repo", "Product") == null, "Empty optional contract path has no navigation target");
        check(ProjectConfig.fromText("{\"root_dir\":\"src/Module\"}").resolveContractPath("/repo", "Product") == null, "Missing contract configuration has no target");
        check(ProjectConfig.fromText("{\"root_dir\":\"src/Module\",\"contract_dir\":null}").isEnabled(), "Null contract path is optional");
        check(ProjectConfig.fromText("{\"root_dir\":\"src/Module\",\"module_contract_path\":\"api/<module>\"}").contractPath() == null, "Old key does not configure contracts");
        check(ProjectConfig.fromText("{\"root_dir\":\"src/Module\",\"contract_path\":\"api/<module>\"}").contractPath() == null, "Replaced contract_path key does not configure a directory");
        for (String value : List.of("/outside/<module>", "../outside/<module>", "src/../../../<module>", "C:/outside/<module>", ".")) {
            check(!withContract(value).isEnabled(), "Unsafe contract path disables configuration");
        }
        for (String value : List.of("true", "123", "[]", "{}")) {
            check(!ProjectConfig.fromText("{\"root_dir\":\"src/Module\",\"contract_dir\":" + value + "}").isEnabled(), "Contract path must be a string");
        }
        for (String value : List.of("true", "123", "\"Shared\"", "{}", "[null]", "[\"Shared\",123]")) {
            check(!ProjectConfig.fromText("{\"root_dir\":\"src/Module\",\"shared_modules\":" + value + "}").isEnabled(), "Shared modules must be a string array");
        }
        check(ProjectConfig.fromText("{\"root_dir\":\"src/Module\",\"shared_modules\":null}").sharedModules().isEmpty(), "Null shared modules are optional");
        check(ProjectConfig.fromText("{\"root_dir\":\"src/Module\",\"shared_modules\":[\" Shared \",\"Shared\",\"\",\"Service Agreement\"]}").sharedModules().equals(Set.of("Shared", "Service Agreement")), "Shared names are trimmed and deduplicated");
        check(!ProjectConfig.fromText("{\"contract_dir\":\"api/<module>\",\"shared_modules\":[\"Shared\"]}").isEnabled(), "New options alone do not enable the plugin");
    }

    private static ProjectConfig withContract(String template) {
        return ProjectConfig.fromText("{\"root_dir\":\"src/Module\",\"contract_dir\":\"" + template + "\"}");
    }

    private static void check(boolean condition, String message) {
        Assertions.assertTrue(condition, message);
    }
}
