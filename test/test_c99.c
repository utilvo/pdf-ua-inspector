/* SPDX-FileCopyrightText: 2026 Utilvo (https://utilvo.com) */
/* SPDX-License-Identifier: MIT */

#include "pdf_ua_inspector.h"
#include <assert.h>
#include <stdio.h>
#include <string.h>

int main(void) {
    const char *sample =
        "%PDF-1.7\n"
        "1 0 obj << /Type /Catalog /MarkInfo << /Marked true >> "
        "/StructTreeRoot 2 0 R /Lang (en-US) "
        "/ViewerPreferences << /DisplayDocTitle true >> >> endobj\n"
        "<x:xmpmeta><pdfuaid:part>1</pdfuaid:part></x:xmpmeta>\n"
        "%%EOF\n";

    pdf_ua_audit_t report;
    bool ok = pdf_ua_inspect_buffer((const uint8_t *)sample, strlen(sample), &report);
    assert(ok);
    assert(report.has_pdf_header);
    assert(report.has_eof);
    assert(report.has_marked_true);
    assert(report.has_struct_tree_root);
    assert(report.has_lang_tag);
    assert(report.has_display_doc_title);
    assert(report.has_pdfua_xmp);

    const char *bad = "NOT A PDF FILE AT ALL 1234567890";
    pdf_ua_audit_t bad_report;
    bool ok_bad = pdf_ua_inspect_buffer((const uint8_t *)bad, strlen(bad), &bad_report);
    assert(!ok_bad);
    assert(!bad_report.has_pdf_header);

    printf("pdf_ua_inspector C99 tests PASSED\n");
    return 0;
}
