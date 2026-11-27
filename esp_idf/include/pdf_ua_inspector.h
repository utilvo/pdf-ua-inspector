#pragma once
#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef struct {
    bool has_pdf_header;
    bool has_eof;
    bool has_marked_true;
    bool has_struct_tree_root;
    bool has_lang_tag;
    bool has_display_doc_title;
    bool has_pdfua_xmp;
} pdf_ua_audit_t;

bool pdf_ua_inspect_buffer(const uint8_t *buf, size_t len, pdf_ua_audit_t *out_report);

#ifdef __cplusplus
}
#endif
