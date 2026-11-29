package com.utilvo.pdfua.inspector;

/**
 * Immutable result of a single ISO 14289-1 (PDF/UA-1) / EN 301 549 / WCAG 2.1 preflight check.
 */
public final class PdfUaCheckResult {
    public enum Status {
        PASS,
        WARN,
        FAIL
    }

    private final String clause;
    private final String checkName;
    private final Status status;
    private final String finding;
    private final String remediation;

    public PdfUaCheckResult(
            String clause,
            String checkName,
            Status status,
            String finding,
            String remediation) {
        this.clause = clause;
        this.checkName = checkName;
        this.status = status;
        this.finding = finding;
        this.remediation = remediation;
    }

    public String getClause() {
        return clause;
    }

    public String getCheckName() {
        return checkName;
    }

    public Status getStatus() {
        return status;
    }

    public String getFinding() {
        return finding;
    }

    public String getRemediation() {
        return remediation;
    }
}
