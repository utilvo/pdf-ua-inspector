#include "pdf_ua_inspector.h"
#include <string.h>

static bool buf_contains(const uint8_t *haystack, size_t hlen, const char *needle) {
    size_t nlen = strlen(needle);
    if (nlen == 0 || hlen < nlen) return false;
    for (size_t i = 0; i <= hlen - nlen; ++i) {
        if (memcmp(haystack + i, needle, nlen) == 0) return true;
    }
    return false;
}

bool pdf_ua_inspect_buffer(const uint8_t *buf, size_t len, pdf_ua_audit_t *out_report) {
    if (!buf || len < 16 || !out_report) return false;
    out_report->has_pdf_header = (memcmp(buf, "%PDF-", 5) == 0);
    out_report->has_eof = buf_contains(buf, len, "%%EOF");
    out_report->has_marked_true = buf_contains(buf, len, "/Marked true");
    out_report->has_struct_tree_root = buf_contains(buf, len, "/StructTreeRoot");
    out_report->has_lang_tag = buf_contains(buf, len, "/Lang (") || buf_contains(buf, len, "/Lang(");
    out_report->has_display_doc_title = buf_contains(buf, len, "/DisplayDocTitle true");
    out_report->has_pdfua_xmp = buf_contains(buf, len, "<x:xmpmeta") && buf_contains(buf, len, "pdfuaid:part");
    return out_report->has_pdf_header;
}
