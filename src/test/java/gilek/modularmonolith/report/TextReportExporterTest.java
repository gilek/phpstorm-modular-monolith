package gilek.modularmonolith.report;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class TextReportExporterTest {

    @Test
    void exportsUtf8ReportsWithOverwriteProtection() throws IOException {
        ImportViolation problem = new ImportViolation("/repo/src/Module/Żółć/Test.php", "src/Module/Żółć/Test.php",
                12, 20, "Żółć", "Order", "\\App\\Order\\Internal");
        ImportReport report = new ImportReport(List.of(problem), 5, null);
        Path directory = Files.createTempDirectory("modular-monolith-export-test-");
        Path destination = directory.resolve("report.txt");
        Path emptyReport = directory.resolve("empty.txt");
        try {
            TextReportExporter.write(report, destination, false);
            check(Files.isRegularFile(destination), "Export creates the selected file");
            check(Files.readString(destination, StandardCharsets.UTF_8).equals(report.toText()), "Export writes the entire report as UTF-8");
            check(Files.readString(destination).contains("Żółć"), "Unicode module names are preserved");
            check(Files.readString(destination).contains("Test.php:12"), "Export includes the import line");
            check(Files.readString(destination).contains("\\App\\Order\\Internal"), "Export includes the resolved class");
            Files.writeString(destination, "existing report");
            Assertions.assertThrows(FileAlreadyExistsException.class, () -> TextReportExporter.write(report, destination, false));
            check(Files.readString(destination).equals("existing report"), "Existing file is untouched without overwrite confirmation");
            Files.writeString(destination, "old content".repeat(100));
            TextReportExporter.write(report, destination, true);
            check(Files.readString(destination).equals(report.toText()), "Confirmed overwrite truncates the previous content");
            TextReportExporter.write(new ImportReport(List.of(), 5, null), emptyReport, false);
            check(Files.readString(emptyReport).contains("No forbidden module imports found."), "A valid empty report can be exported");
            Assertions.assertThrows(IOException.class, () -> TextReportExporter.write(report, directory.resolve("missing/report.txt"), false));
            check(!Files.exists(directory.resolve("missing")), "Destination parent directories are not created");
            Assertions.assertThrows(IOException.class, () -> TextReportExporter.write(report, directory, true));
            check(Files.isDirectory(directory), "Directory target is never replaced");
        } finally {
            Files.deleteIfExists(destination);
            Files.deleteIfExists(emptyReport);
            Files.deleteIfExists(directory);
        }
    }

    private static void check(boolean condition, String message) {
        Assertions.assertTrue(condition, message);
    }
}
