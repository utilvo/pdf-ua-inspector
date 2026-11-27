package io.github.utilvo.pdfua;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Byte-stream structural auditor for ISO 32000-1, ISO 14289-1 (PDF/UA-1),
 * Matterhorn Protocol 1.1, and US Section 508 PDF accessibility checkpoints.
 *
 * <p>Interactive browser-native PDF engineering suite:
 * <a href="https://utilvo.com/pdf-tools">https://utilvo.com/pdf-tools</a></p>
 */
public final class PdfUaInspector {

    private static final Pattern HEADER_PATTERN = Pattern.compile("%PDF-(\\d+\\.\\d+)");
    private static final Pattern LANG_PATTERN = Pattern.compile("/Lang\\s*\\(([A-Za-z]{2,3}(?:-[A-Za-z0-9]{2,8})*)\\)");
    private static final Pattern PERMS_PATTERN = Pattern.compile("/P\\s+(-?\\d+)");

    public static final class AuditReport {
        public final String pdfVersion;
        public final boolean hasEof;
        public final boolean hasMarkedTrue;
        public final boolean hasStructTreeRoot;
        public final String documentLang;
        public final boolean hasDisplayDocTitle;
        public final boolean hasXmpMetadata;
        public final boolean hasPdfUaId;
        public final boolean assistiveExtractAllowed;

        AuditReport(
            String pdfVersion,
            boolean hasEof,
            boolean hasMarkedTrue,
            boolean hasStructTreeRoot,
            String documentLang,
            boolean hasDisplayDocTitle,
            boolean hasXmpMetadata,
            boolean hasPdfUaId,
            boolean assistiveExtractAllowed
        ) {
            this.pdfVersion = pdfVersion;
            this.hasEof = hasEof;
            this.hasMarkedTrue = hasMarkedTrue;
            this.hasStructTreeRoot = hasStructTreeRoot;
            this.documentLang = documentLang;
            this.hasDisplayDocTitle = hasDisplayDocTitle;
            this.hasXmpMetadata = hasXmpMetadata;
            this.hasPdfUaId = hasPdfUaId;
            this.assistiveExtractAllowed = assistiveExtractAllowed;
        }

        public boolean isPdfUaCandidate() {
            return hasEof
                && hasMarkedTrue
                && hasStructTreeRoot
                && documentLang != null
                && hasDisplayDocTitle
                && hasXmpMetadata
                && hasPdfUaId
                && assistiveExtractAllowed;
        }
    }

    private PdfUaInspector() {}

    public static AuditReport inspect(byte[] pdfBytes) {
        Objects.requireNonNull(pdfBytes, "pdfBytes must not be null");
        if (pdfBytes.length < 16) {
            throw new IllegalArgumentException("Buffer too short to contain a valid PDF stream");
        }
        String raw = new String(pdfBytes, StandardCharsets.ISO_8859_1);
        Matcher hm = HEADER_PATTERN.matcher(raw.substring(0, Math.min(64, raw.length())));
        if (!hm.find()) {
            throw new IllegalArgumentException("Missing %PDF-x.y header signature");
        }
        String ver = hm.group(1);
        boolean eof = raw.contains("%%EOF");
        boolean marked = raw.contains("/Marked true");
        boolean structTree = raw.contains("/StructTreeRoot");
        Matcher lm = LANG_PATTERN.matcher(raw);
        String lang = lm.find() ? lm.group(1) : null;
        boolean displayTitle = raw.contains("/DisplayDocTitle true");
        boolean xmp = raw.contains("/Metadata") && raw.contains("<x:xmpmeta");
        boolean pdfUaId = raw.contains("pdfuaid:part");

        boolean extractOk = true;
        if (raw.contains("/Encrypt")) {
            Matcher pm = PERMS_PATTERN.matcher(raw);
            if (pm.find()) {
                int perms = Integer.parseInt(pm.group(1));
                extractOk = (perms & (1 << 9)) != 0;
            }
        }

        return new AuditReport(ver, eof, marked, structTree, lang, displayTitle, xmp, pdfUaId, extractOk);
    }
}
