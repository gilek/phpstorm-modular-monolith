package gilek.modularmonolith.report;

public record ImportViolation(String filePath, String relativePath, int line, int offset,
                           String sourceModule, String targetModule, String className) {
    public String location() {
        return relativePath + ":" + line;
    }

    public String renderHtml() {
        return "<html>" + escape(location()) + "<br>" + escape(sourceModule) + " → "
                + escape(targetModule) + " - " + escape(className) + "</html>";
    }

    static int lineAtOffset(String text, int offset) {
        int limit = Math.max(0, Math.min(offset, text.length()));
        return 1 + (int) text.substring(0, limit).chars().filter(character -> character == '\n').count();
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
