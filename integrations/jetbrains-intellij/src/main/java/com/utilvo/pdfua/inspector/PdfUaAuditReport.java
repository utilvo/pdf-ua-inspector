package com.utilvo.pdfua.inspector;

import java.util.Collections;
import java.util.List;

/**
 * Aggregated accessibility audit report for a PDF document.
 */
public final class PdfUaAuditReport {
    private final String fileName;
    private final long fileSizeBytes;
    private final String pdfVersion;
    private final int estimatedPages;
    private final int passedCount;
    private final int totalChecks;
    private final List<PdfUaCheckResult> results;

    public PdfUaAuditReport(
            String fileName,
            long fileSizeBytes,
            String pdfVersion,
            int estimatedPages,
            int passedCount,
            int totalChecks,
            List<PdfUaCheckResult> results) {
        this.fileName = fileName;
        this.fileSizeBytes = fileSizeBytes;
        this.pdfVersion = pdfVersion;
        this.estimatedPages = estimatedPages;
        this.passedCount = passedCount;
        this.totalChecks = totalChecks;
        this.results = Collections.unmodifiableList(results);
    }

    public String getFileName() {
        return fileName;
    }

    public long getFileSizeBytes() {
        return fileSizeBytes;
    }

    public String getPdfVersion() {
        return pdfVersion;
    }

    public int getEstimatedPages() {
        return estimatedPages;
    }

    public int getPassedCount() {
        return passedCount;
    }

    public int getTotalChecks() {
        return totalChecks;
    }

    public List<PdfUaCheckResult> getResults() {
        return results;
    }

    public String getSummaryGrade() {
        if (passedCount == totalChecks) {
            return "PASS (PDF/UA-1 Structural Preflight Clean)";
        }
        if (passedCount >= 6) {
            return "PARTIAL (Minor Accessibility Remediation Needed)";
        }
        return "NON-COMPLIANT (Missing Critical PDF/UA-1 Structural Tags)";
    }

    public String toMarkdown() {
        StringBuilder sb = new StringBuilder();
        sb.append("## PDF/UA-1 & EN 301 549 Accessibility Audit — `").append(fileName).append("`\n\n");
        sb.append("- **PDF Header:** PDF ").append(pdfVersion)
                .append(" | **Pages:** ").append(estimatedPages)
                .append(" | **Size:** ").append(fileSizeBytes).append(" bytes\n");
        sb.append("- **Compliance Score:** **").append(passedCount).append(" / ").append(totalChecks)
                .append("** — ").append(getSummaryGrade()).append("\n\n");
        sb.append("| Standard Clause | Check | Status | Finding | Remediation |\n");
        sb.append("|---|---|---|---|---|\n");
        for (PdfUaCheckResult r : results) {
            sb.append("| ").append(escapeMd(r.getClause()))
                    .append(" | ").append(escapeMd(r.getCheckName()))
                    .append(" | **").append(r.getStatus().name()).append("**")
                    .append(" | ").append(escapeMd(r.getFinding()))
                    .append(" | ").append(escapeMd(r.getRemediation()))
                    .append(" |\n");
        }
        sb.append("\n_Generated offline by PDF/UA Accessibility Inspector (Utilvo — https://utilvo.com/pdf-tools/pdf-accessibility-checker)_\n");
        return sb.toString();
    }

    public String toJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"fileName\": \"").append(escapeJson(fileName)).append("\",\n");
        sb.append("  \"fileSizeBytes\": ").append(fileSizeBytes).append(",\n");
        sb.append("  \"pdfVersion\": \"").append(escapeJson(pdfVersion)).append("\",\n");
        sb.append("  \"estimatedPages\": ").append(estimatedPages).append(",\n");
        sb.append("  \"passedChecks\": ").append(passedCount).append(",\n");
        sb.append("  \"totalChecks\": ").append(totalChecks).append(",\n");
        sb.append("  \"summary\": \"").append(escapeJson(getSummaryGrade())).append("\",\n");
        sb.append("  \"checks\": [\n");
        for (int i = 0; i < results.size(); i++) {
            PdfUaCheckResult r = results.get(i);
            sb.append("    {\n");
            sb.append("      \"clause\": \"").append(escapeJson(r.getClause())).append("\",\n");
            sb.append("      \"check\": \"").append(escapeJson(r.getCheckName())).append("\",\n");
            sb.append("      \"status\": \"").append(r.getStatus().name()).append("\",\n");
            sb.append("      \"finding\": \"").append(escapeJson(r.getFinding())).append("\",\n");
            sb.append("      \"remediation\": \"").append(escapeJson(r.getRemediation())).append("\"\n");
            sb.append("    }").append(i + 1 < results.size() ? "," : "").append("\n");
        }
        sb.append("  ]\n");
        sb.append("}\n");
        return sb.toString();
    }

    private static String escapeMd(String s) {
        return s == null ? "" : s.replace("|", "\\|").replace("\n", " ");
    }

    private static String escapeJson(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
    }
}
