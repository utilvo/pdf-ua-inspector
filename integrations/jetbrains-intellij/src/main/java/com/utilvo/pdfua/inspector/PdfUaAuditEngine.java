package com.utilvo.pdfua.inspector;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.Inflater;

/**
 * Deterministic, 100% offline ISO 14289-1 (PDF/UA-1), EN 301 549, Section 508 & WCAG 2.1
 * structural preflight analyzer for PDF documents, including FlateDecode object stream decompression.
 */
public final class PdfUaAuditEngine {
    private static final Pattern HEADER_PATTERN = Pattern.compile("%PDF-(\\d+\\.\\d+)");
    private static final Pattern PAGE_OBJECT_PATTERN = Pattern.compile("/Type\\s*/Page\\b(?![sS])");
    private static final Pattern STRUCT_TREE_PATTERN = Pattern.compile("/StructTreeRoot\\b");
    private static final Pattern MARKED_TRUE_PATTERN = Pattern.compile("/Marked\\s+true\\b");
    private static final Pattern PDFUA_XMP_PATTERN = Pattern.compile("pdfuaid:part[^>]*>\\s*1\\s*<|pdfuaid:part\\s*=\\s*[\"']1[\"']");
    private static final Pattern LANG_PATTERN = Pattern.compile("/Lang\\s*\\(([^)]{2,32})\\)|xml:lang\\s*=\\s*[\"']([a-zA-Z]{2,8}(?:-[a-zA-Z0-9]{1,8})*)[\"']");
    private static final Pattern TITLE_DICT_PATTERN = Pattern.compile("/Title\\s*(?:\\(([^)]{1,250})\\)|<([0-9A-Fa-f]{4,500})>)|<dc:title>[\\s\\S]{0,400}?<rdf:li[^>]*>([^<]{1,250})</rdf:li>");
    private static final Pattern DISPLAY_DOC_TITLE_PATTERN = Pattern.compile("/DisplayDocTitle\\s+true\\b");
    private static final Pattern OUTLINES_PATTERN = Pattern.compile("/Outlines\\b");
    private static final Pattern ACROFORM_PATTERN = Pattern.compile("/AcroForm\\b");
    private static final Pattern WIDGET_PATTERN = Pattern.compile("/Subtype\\s*/Widget\\b");
    private static final Pattern TOOLTIP_TU_PATTERN = Pattern.compile("/TU\\s*(?:\\(|<)");
    private static final Pattern ENCRYPT_PATTERN = Pattern.compile("/Encrypt\\b");
    private static final Pattern PERMISSIONS_P_PATTERN = Pattern.compile("/P\\s+(-?\\d+)");
    private static final Pattern STREAM_KEYWORD_PATTERN = Pattern.compile("stream(?:\\r\\n|\\n)");

    private PdfUaAuditEngine() {
    }

    public static PdfUaAuditReport inspect(String fileName, byte[] pdfBytes) {
        if (pdfBytes == null || pdfBytes.length < 8) {
            throw new IllegalArgumentException("Selected file is empty or too short to be a valid PDF.");
        }

        String rawText = new String(pdfBytes, StandardCharsets.ISO_8859_1);
        Matcher headerMatcher = HEADER_PATTERN.matcher(rawText.substring(0, Math.min(rawText.length(), 1024)));
        if (!headerMatcher.find()) {
            throw new IllegalArgumentException("Selected file does not contain a valid %PDF-x.y header.");
        }
        String pdfVersion = headerMatcher.group(1);

        String combinedCorpus = rawText + "\n" + inflateObjectStreams(pdfBytes, rawText);

        int pageCount = 0;
        Matcher pageMatcher = PAGE_OBJECT_PATTERN.matcher(combinedCorpus);
        while (pageMatcher.find()) {
            pageCount++;
        }
        if (pageCount == 0) {
            pageCount = 1;
        }

        List<PdfUaCheckResult> results = new ArrayList<>(8);

        // 1. Logical Structure Tree (/StructTreeRoot) — ISO 14289-1 Clause 7.1
        boolean hasStructTree = STRUCT_TREE_PATTERN.matcher(combinedCorpus).find();
        results.add(new PdfUaCheckResult(
                "ISO 14289-1 §7.1",
                "Logical Structure Tree (/StructTreeRoot)",
                hasStructTree ? PdfUaCheckResult.Status.PASS : PdfUaCheckResult.Status.FAIL,
                hasStructTree
                        ? "Catalog defines /StructTreeRoot semantic tag hierarchy."
                        : "Missing /StructTreeRoot; assistive screen readers cannot traverse semantic headings, lists, or tables.",
                hasStructTree
                        ? "Keep semantic tags (H1-H6, P, L, Table, Figure) synchronized with reading order."
                        : "Export as Tagged PDF from the authoring tool (Word, LibreOffice, InDesign, LaTeX tagpdf, or Typst)."
        ));

        // 2. Tagged Content Flag (/MarkInfo /Marked true) — ISO 14289-1 Clause 7.1
        boolean isMarkedTrue = MARKED_TRUE_PATTERN.matcher(combinedCorpus).find();
        results.add(new PdfUaCheckResult(
                "ISO 14289-1 §7.1",
                "Marked Content Dictionary (/Marked true)",
                isMarkedTrue ? PdfUaCheckResult.Status.PASS : PdfUaCheckResult.Status.FAIL,
                isMarkedTrue
                        ? "Catalog /MarkInfo declares /Marked true (decorative elements separated as Artifacts)."
                        : "Document does not set /MarkInfo << /Marked true >>.",
                isMarkedTrue
                        ? "Ensure headers, footers, and decorative rules are marked as /Artifact."
                        : "Enable Tagged PDF generation and mark purely decorative page furniture as Artifacts."
        ));

        // 3. Natural Language Specification (/Lang) — ISO 14289-1 Clause 7.2 & WCAG 3.1.1
        Matcher langMatcher = LANG_PATTERN.matcher(combinedCorpus);
        boolean hasLang = langMatcher.find();
        String detectedLang = "";
        if (hasLang) {
            detectedLang = langMatcher.group(1) != null ? langMatcher.group(1).trim() : langMatcher.group(2).trim();
        }
        results.add(new PdfUaCheckResult(
                "ISO 14289-1 §7.2 / WCAG 3.1.1",
                "Primary Document Language (/Lang)",
                hasLang ? PdfUaCheckResult.Status.PASS : PdfUaCheckResult.Status.FAIL,
                hasLang
                        ? "BCP-47 language tag detected: \"" + detectedLang + "\"."
                        : "Missing /Lang entry in document catalog; TTS voices cannot select proper pronunciation rules.",
                hasLang
                        ? "Verify inline foreign-language phrases carry span-level /Lang overrides."
                        : "Set a valid BCP-47 primary language tag (e.g., en-US, de-DE, fr-FR, ar-EG) in the PDF Catalog."
        ));

        // 4. Document Title Metadata (dc:title / /Title) — ISO 14289-1 Clause 7.1 & WCAG 2.4.2
        Matcher titleMatcher = TITLE_DICT_PATTERN.matcher(combinedCorpus);
        boolean hasTitle = titleMatcher.find();
        results.add(new PdfUaCheckResult(
                "ISO 14289-1 §7.1 / WCAG 2.4.2",
                "Descriptive Document Title (/Title & XMP dc:title)",
                hasTitle ? PdfUaCheckResult.Status.PASS : PdfUaCheckResult.Status.FAIL,
                hasTitle
                        ? "Non-empty document title metadata detected."
                        : "Missing document title in XMP dc:title and Info dictionary.",
                hasTitle
                        ? "Ensure the title describes document purpose rather than raw filename."
                        : "Populate XMP dc:title and Info /Title with a human-readable document title."
        ));

        // 5. Viewer Preferences (/DisplayDocTitle true) — ISO 14289-1 Clause 7.1
        boolean displayDocTitle = DISPLAY_DOC_TITLE_PATTERN.matcher(combinedCorpus).find();
        results.add(new PdfUaCheckResult(
                "ISO 14289-1 §7.1",
                "Window Title Preference (/DisplayDocTitle true)",
                displayDocTitle ? PdfUaCheckResult.Status.PASS : PdfUaCheckResult.Status.WARN,
                displayDocTitle
                        ? "/ViewerPreferences sets /DisplayDocTitle true so assistive tech announces document title."
                        : "/DisplayDocTitle true not found; PDF viewers default to announcing the raw file name.",
                displayDocTitle
                        ? "No change needed."
                        : "Add /ViewerPreferences << /DisplayDocTitle true >> to the Catalog dictionary."
        ));

        // 6. PDF/UA-1 XMP Identification (pdfuaid:part=1) — ISO 14289-1 Clause 5
        boolean hasPdfUaXmp = PDFUA_XMP_PATTERN.matcher(combinedCorpus).find();
        results.add(new PdfUaCheckResult(
                "ISO 14289-1 §5",
                "XMP PDF/UA-1 Conformance Identifier (pdfuaid:part)",
                hasPdfUaXmp ? PdfUaCheckResult.Status.PASS : PdfUaCheckResult.Status.WARN,
                hasPdfUaXmp
                        ? "XMP metadata explicitly declares pdfuaid:part = 1."
                        : "XMP metadata stream does not declare pdfuaid:part = 1.",
                hasPdfUaXmp
                        ? "No change needed."
                        : "Embed XMP namespace http://www.aiim.org/pdfua/ns/id/ with <pdfuaid:part>1</pdfuaid:part>."
        ));

        // 7. Bookmarks / Outlines for Multi-Page Documents — WCAG 2.4.5 & EN 301 549
        boolean hasOutlines = OUTLINES_PATTERN.matcher(combinedCorpus).find();
        boolean bookmarkPass = pageCount <= 4 || hasOutlines;
        results.add(new PdfUaCheckResult(
                "EN 301 549 §10.2.4.5",
                "Navigational Bookmarks (/Outlines)",
                bookmarkPass ? PdfUaCheckResult.Status.PASS : PdfUaCheckResult.Status.WARN,
                pageCount <= 4
                        ? "Short document (" + pageCount + " page(s)); outline bookmarks optional."
                        : (hasOutlines
                        ? "Multi-page document (" + pageCount + " pages) includes /Outlines navigational bookmarks."
                        : "Multi-page document (" + pageCount + " pages) lacks /Outlines bookmark hierarchy."),
                bookmarkPass
                        ? "No change needed."
                        : "Generate PDF bookmarks (/Outlines) from document headings (H1-H3) for keyboard navigation."
        ));

        // 8. Interactive Forms & Assistive Security Permissions — ISO 14289-1 §7.16 & §7.18
        boolean hasForms = ACROFORM_PATTERN.matcher(combinedCorpus).find() && WIDGET_PATTERN.matcher(combinedCorpus).find();
        boolean hasTooltips = TOOLTIP_TU_PATTERN.matcher(combinedCorpus).find();
        boolean isEncrypted = ENCRYPT_PATTERN.matcher(combinedCorpus).find();
        boolean assistiveBlocked = false;
        if (isEncrypted) {
            Matcher permMatcher = PERMISSIONS_P_PATTERN.matcher(combinedCorpus);
            if (permMatcher.find()) {
                try {
                    long pVal = Long.parseLong(permMatcher.group(1));
                    // Bit 10 (value 512, 1-indexed bit 10 = 1 << 9) controls accessibility text extraction in PDF spec
                    if ((pVal & (1L << 9)) == 0) {
                        assistiveBlocked = true;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }

        PdfUaCheckResult.Status secFormsStatus = PdfUaCheckResult.Status.PASS;
        String secFormsFinding = "Assistive text extraction permitted; no unlabeled interactive form widgets detected.";
        String secFormsRemediation = "No change needed.";
        if (assistiveBlocked) {
            secFormsStatus = PdfUaCheckResult.Status.FAIL;
            secFormsFinding = "Encryption /P bit 10 blocks screen-reader accessibility extraction.";
            secFormsRemediation = "Enable 'Content Copying for Accessibility' (bit 10) in PDF security permissions.";
        } else if (hasForms && !hasTooltips) {
            secFormsStatus = PdfUaCheckResult.Status.FAIL;
            secFormsFinding = "Interactive AcroForm widget fields detected without accessible /TU tooltip descriptions.";
            secFormsRemediation = "Assign descriptive /TU (Alternate Field Name / Tooltip) strings to every interactive form widget.";
        }

        results.add(new PdfUaCheckResult(
                "ISO 14289-1 §7.16 / §7.18",
                "Assistive Permissions & Form Tooltips (/P & /TU)",
                secFormsStatus,
                secFormsFinding,
                secFormsRemediation
        ));

        int passed = 0;
        for (PdfUaCheckResult r : results) {
            if (r.getStatus() == PdfUaCheckResult.Status.PASS) {
                passed++;
            }
        }

        return new PdfUaAuditReport(
                fileName,
                pdfBytes.length,
                pdfVersion,
                pageCount,
                passed,
                results.size(),
                results
        );
    }

    /**
     * Inflates up to 64 FlateDecode object/metadata streams (bounded to 4 MB total) so PDF 1.5+
     * compressed Catalog, StructTreeRoot, and XMP streams are accurately inspected.
     */
    private static String inflateObjectStreams(byte[] pdfBytes, String rawText) {
        StringBuilder unpacked = new StringBuilder();
        Matcher m = STREAM_KEYWORD_PATTERN.matcher(rawText);
        int streamsDecoded = 0;
        int totalDecodedBytes = 0;
        final int maxStreams = 64;
        final int maxDecodedBytes = 4 * 1024 * 1024;

        while (m.find() && streamsDecoded < maxStreams && totalDecodedBytes < maxDecodedBytes) {
            int dictLookbackStart = Math.max(0, m.start() - 320);
            String dictHeader = rawText.substring(dictLookbackStart, m.start());
            if (!dictHeader.contains("/FlateDecode")) {
                continue;
            }
            // Skip raw raster images to stay fast and memory-light
            if (dictHeader.contains("/Subtype /Image") || dictHeader.contains("/Subtype/Image")) {
                continue;
            }

            int dataStart = m.end();
            int endStreamPos = rawText.indexOf("endstream", dataStart);
            if (endStreamPos <= dataStart || (endStreamPos - dataStart) > 1024 * 1024) {
                continue;
            }

            byte[] inflated = tryInflate(pdfBytes, dataStart, endStreamPos - dataStart);
            if (inflated != null && inflated.length > 0) {
                streamsDecoded++;
                totalDecodedBytes += inflated.length;
                unpacked.append(new String(inflated, StandardCharsets.ISO_8859_1)).append('\n');
            }
        }
        return unpacked.toString();
    }

    private static byte[] tryInflate(byte[] src, int offset, int length) {
        for (boolean nowrap : new boolean[]{false, true}) {
            Inflater inflater = new Inflater(nowrap);
            try {
                inflater.setInput(src, offset, length);
                ByteArrayOutputStream bos = new ByteArrayOutputStream(Math.min(length * 2, 65536));
                byte[] buf = new byte[4096];
                while (!inflater.finished() && bos.size() < 262144) {
                    int count = inflater.inflate(buf);
                    if (count == 0) {
                        break;
                    }
                    bos.write(buf, 0, count);
                }
                if (bos.size() > 0) {
                    return bos.toByteArray();
                }
            } catch (Exception ignored) {
            } finally {
                inflater.end();
            }
        }
        return null;
    }

    /**
     * CLI self-test entry point used during build verification.
     */
    public static void main(String[] args) throws Exception {
        if (args.length > 0) {
            java.nio.file.Path p = java.nio.file.Paths.get(args[0]);
            PdfUaAuditReport report = inspect(p.getFileName().toString(), java.nio.file.Files.readAllBytes(p));
            System.out.println(report.toMarkdown());
        }
    }
}
