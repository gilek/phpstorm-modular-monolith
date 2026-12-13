package gilek.modularmonolith.report;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

public final class ImportReportTest {

    @Test
    void formatsAndSortsImportReports() {
        ImportViolation secondFile = problem("Product/Service/B.php", 12, "ZClass");
        ImportViolation laterLine = problem("Order/Service/A.php", 20, "AClass");
        ImportViolation earlierLine = problem("Order/Service/A.php", 4, "BClass");
        List<ImportViolation> input = new ArrayList<>(List.of(secondFile, laterLine, earlierLine));
        ImportReport report = new ImportReport(input, 7, null);
        check(report.problems().equals(List.of(earlierLine, laterLine, secondFile)), "Results are sorted by file and line");
        check(report.filesWithErrors() == 2, "Multiple imports in one file count as one file");
        check(report.summary().equals("3 errors in 2 files • 7 PHP files scanned"), "Summary includes errors, files and scan scope");
        input.clear();
        check(report.problems().size() == 3, "Report is independent of mutable input");
        Assertions.assertThrows(UnsupportedOperationException.class, () -> report.problems().clear());
        check(earlierLine.location().equals("src/Module/Order/Service/A.php:4"), "Location includes line number");
        check(earlierLine.offset() == 30, "Editor navigation preserves import offset");
        check(earlierLine.renderHtml().contains("Product → Order"), "Rendered row includes source and target modules");
        check(earlierLine.renderHtml().contains("BClass"), "Rendered row includes imported class");
        ImportViolation escaped = new ImportViolation("/repo/x.php", "src/Module/A&B/<bad>.php", 8, 20,
                "<source>", "\"target\"", "<img src=bad>");
        String html = escaped.renderHtml();
        check(html.contains("A&amp;B/&lt;bad&gt;.php"), "File names are escaped in HTML");
        check(html.contains("&lt;source&gt;"), "Module names are escaped in HTML");
        check(html.contains("&quot;target&quot;"), "Quoted module names are escaped in HTML");
        check(!html.contains("<img src=bad>"), "Imported names cannot inject HTML");
        ImportReport empty = new ImportReport(List.of(), 5, null);
        check(empty.filesWithErrors() == 0, "Empty report has zero files with errors");
        check(empty.summary().contains("0 errors"), "Empty successful report is visible");
        check(new ImportReport(List.of(earlierLine), 1, null).summary().equals("1 error in 1 file • 1 PHP file scanned"), "Single-file summary uses singular forms");
        ImportReport inactive = new ImportReport(List.of(), 0, "Configure contract_dir");
        check(inactive.summary().equals("Configure contract_dir"), "Configuration notice replaces misleading zero-error result");
        ImportViolation sameLineA = problem("Order/A.php", 8, "AClass");
        ImportViolation sameLineZ = problem("Order/A.php", 8, "ZClass");
        check(new ImportReport(List.of(sameLineZ, sameLineA), 1, null).problems().equals(List.of(sameLineA, sameLineZ)), "Same-line results have stable class-name ordering");
        check(ImportViolation.lineAtOffset("first\nsecond\nthird", 0) == 1, "First line is one-based");
        check(ImportViolation.lineAtOffset("first\nsecond\nthird", 6) == 2, "Second line uses the import offset");
        check(ImportViolation.lineAtOffset("first\nsecond\nthird", 13) == 3, "Third line uses the import offset");
        check(ImportViolation.lineAtOffset("first\r\nsecond", 7) == 2, "CRLF line endings are counted once");
        check(ImportViolation.lineAtOffset("first", -1) == 1, "Negative offset is safe");
        check(ImportViolation.lineAtOffset("first\nsecond", 999) == 2, "Offset after end of file is clamped");
        String exported = report.toText();
        check(exported.startsWith("Modular Monolith - module import errors\n"), "TXT report has a readable header");
        check(exported.contains(report.summary()), "TXT report includes scan summary");
        check(exported.contains("src/Module/Order/Service/A.php:4\nModules: Product -> Order\nImport: BClass"), "TXT report includes file, line, modules and import");
        check(exported.indexOf("A.php:4") < exported.indexOf("A.php:20"), "TXT report preserves sorted results");
        check(!exported.contains("/repo/"), "TXT report does not leak absolute project paths");
        check(empty.toText().contains("No forbidden module imports found."), "Empty TXT report states that no violations were found");
        check(inactive.toText().contains("Configure contract_dir"), "Inactive TXT report includes its notice");
        check(!inactive.toText().contains("No forbidden module imports found."), "Inactive TXT report does not claim successful validation");
        check(escaped.renderHtml().contains("&lt;"), "UI text remains escaped independently of TXT export");
    }

    private static ImportViolation problem(String file, int line, String className) {
        return new ImportViolation("/repo/src/Module/" + file, "src/Module/" + file, line, 30, "Product", "Order", className);
    }

    private static void check(boolean condition, String message) {
        Assertions.assertTrue(condition, message);
    }
}
