package gilek.modularmonolith.ui;

import gilek.modularmonolith.config.ProjectConfig;
import gilek.modularmonolith.report.ImportScanner;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.intellij.openapi.project.Project;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ImportToolWindowAvailabilityTest {

    @Test
    void respectsProjectConfigurationOptIn() throws IOException {
        Path directory = Files.createTempDirectory("modular-monolith-panel-test-");
        Path configuration = directory.resolve(ProjectConfig.FILE_NAME);
        Project project = (Project) Proxy.newProxyInstance(Project.class.getClassLoader(), new Class<?>[]{Project.class}, (object, method, parameters) -> switch (method.getName()) {
            case "getBasePath" -> directory.toString();
            case "isDisposed" -> false;
            default -> throw new AssertionError("Unexpected project access: " + method.getName());
        });
        ImportToolWindowFactory factory = new ImportToolWindowFactory();
        try {
            check(!factory.shouldBeAvailable(project), "Panel is hidden without project configuration");
            check(ImportScanner.scan(project).notice() != null, "Missing configuration produces an inactive report without indexing");
            Files.writeString(configuration, "{\"root_dir\":\"src/Module\"}");
            check(factory.shouldBeAvailable(project), "Valid root configuration makes the panel available");
            check(ImportScanner.scan(project).notice().contains("contract_dir"), "Missing contract directory is explained rather than reported as zero errors");
            Files.writeString(configuration, "{}");
            check(!factory.shouldBeAvailable(project), "Empty configuration hides the panel");
            Files.writeString(configuration, "broken");
            check(!factory.shouldBeAvailable(project), "Invalid configuration hides the panel");
            Files.delete(configuration);
            check(!factory.shouldBeAvailable(project), "Deleting configuration hides the panel");
        } finally {
            Files.deleteIfExists(configuration);
            Files.deleteIfExists(directory);
        }
    }

    private static void check(boolean condition, String message) {
        Assertions.assertTrue(condition, message);
    }
}
