package gilek.modularmonolith.report;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public final class TextReportExporter {
    private TextReportExporter() {
    }

    public static void write(ImportReport report, Path target, boolean overwrite) throws IOException {
        if (overwrite) {
            Files.writeString(target, report.toText(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
        } else {
            Files.writeString(target, report.toText(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        }
    }
}
