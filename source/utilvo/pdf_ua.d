module utilvo.pdf_ua;

import std.algorithm.searching : canFind, startsWith;
import std.exception : enforce;

struct PdfUaAuditResult {
    bool hasValidHeader;
    bool hasEof;
    bool hasMarkedTrue;
    bool hasStructTreeRoot;
    bool hasLangTag;
    bool hasDisplayDocTitle;
    bool hasPdfUaMetadata;

    bool isPdfUaCandidate() const @safe pure nothrow @nogc {
        return hasValidHeader && hasEof && hasMarkedTrue && hasStructTreeRoot
            && hasLangTag && hasDisplayDocTitle && hasPdfUaMetadata;
    }
}

PdfUaAuditResult inspectPdfUaBytes(const(ubyte)[] pdfBytes) @safe pure {
    enforce(pdfBytes.length >= 16, "PDF buffer too short");
    const raw = cast(const(char)[]) pdfBytes;
    PdfUaAuditResult r;
    r.hasValidHeader = raw.startsWith("%PDF-");
    r.hasEof = raw.canFind("%%EOF");
    r.hasMarkedTrue = raw.canFind("/Marked true");
    r.hasStructTreeRoot = raw.canFind("/StructTreeRoot");
    r.hasLangTag = raw.canFind("/Lang (") || raw.canFind("/Lang(");
    r.hasDisplayDocTitle = raw.canFind("/DisplayDocTitle true");
    r.hasPdfUaMetadata = raw.canFind("<x:xmpmeta") && raw.canFind("pdfuaid:part");
    return r;
}
