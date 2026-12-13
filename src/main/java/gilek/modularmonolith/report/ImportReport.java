package gilek.modularmonolith.report;

import java.util.Comparator;
import java.util.List;

public record ImportReport(List<ImportViolation> problems, int scannedFiles, String notice) {
    public ImportReport {
        problems = problems.stream().sorted(Comparator.comparing(ImportViolation::relativePath)
                .thenComparingInt(ImportViolation::line).thenComparing(ImportViolation::className)).toList();
    }

    long filesWithErrors() {
        return problems.stream().map(ImportViolation::filePath).distinct().count();
    }

    public String toText() {
        StringBuilder text = new StringBuilder("Modular Monolith - module import errors\n");
        text.append(summary()).append("\n\n");
        if (problems.isEmpty() && notice == null) {
            text.append("No forbidden module imports found.\n");
        }
        for (ImportViolation problem : problems) {
            text.append(problem.location()).append('\n');
            text.append("Modules: ").append(problem.sourceModule()).append(" -> ").append(problem.targetModule()).append('\n');
            text.append("Import: ").append(problem.className()).append("\n\n");
        }
        return text.toString();
    }

    public String summary() {
        if (notice != null) {
            return notice;
        }
        long files = filesWithErrors();
        return problems.size() + (problems.size() == 1 ? " error in " : " errors in ")
                + files + (files == 1 ? " file • " : " files • ")
                + scannedFiles + (scannedFiles == 1 ? " PHP file scanned" : " PHP files scanned");
    }
}
