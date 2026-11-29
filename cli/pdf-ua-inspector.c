/*
 * SPDX-FileCopyrightText: 2026 Utilvo (https://utilvo.com)
 * SPDX-License-Identifier: MIT
 *
 * pdf-ua-inspector: Native C99 command-line structural preflight inspector
 * for ISO 14289-1 (PDF/UA-1), EN 301 549, US Section 508, and WCAG 2.1.
 */

#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <ctype.h>

static int contains_token(const unsigned char *buf, size_t len, const char *needle) {
    size_t nlen = strlen(needle);
    if (nlen == 0 || len < nlen) return 0;
    for (size_t i = 0; i + nlen <= len; i++) {
        if (memcmp(buf + i, needle, nlen) == 0) {
            return 1;
        }
    }
    return 0;
}

static size_t count_pages(const unsigned char *buf, size_t len) {
    const char *pat = "/Type";
    size_t plen = 5, pages = 0;
    for (size_t i = 0; i + 16 < len; i++) {
        if (memcmp(buf + i, pat, plen) == 0) {
            size_t j = i + plen;
            while (j < len && (buf[j] == ' ' || buf[j] == '\t' || buf[j] == '\r' || buf[j] == '\n')) j++;
            if (j + 5 < len && memcmp(buf + j, "/Page", 5) == 0 && buf[j + 5] != 's' && buf[j + 5] != 'S') {
                pages++;
            }
        }
    }
    return pages == 0 ? 1 : pages;
}

static int inspect_file(const char *path, int json_mode) {
    FILE *fp = fopen(path, "rb");
    if (!fp) {
        fprintf(stderr, "pdf-ua-inspector: cannot open '%s'\n", path);
        return 2;
    }
    if (fseek(fp, 0, SEEK_END) != 0) { fclose(fp); return 2; }
    long fsize = ftell(fp);
    if (fsize < 8 || fsize > 256L * 1024L * 1024L) {
        fprintf(stderr, "pdf-ua-inspector: invalid or oversized file '%s'\n", path);
        fclose(fp);
        return 2;
    }
    rewind(fp);

    size_t len = (size_t)fsize;
    unsigned char *buf = (unsigned char *)malloc(len + 1);
    if (!buf) { fclose(fp); return 2; }
    if (fread(buf, 1, len, fp) != len) { free(buf); fclose(fp); return 2; }
    buf[len] = '\0';
    fclose(fp);

    if (memcmp(buf, "%PDF-", 5) != 0) {
        fprintf(stderr, "pdf-ua-inspector: '%s' is missing a %%PDF- header\n", path);
        free(buf);
        return 2;
    }

    char version[8] = "1.x";
    if (len >= 8 && isdigit(buf[5]) && buf[6] == '.' && isdigit(buf[7])) {
        version[0] = (char)buf[5];
        version[1] = '.';
        version[2] = (char)buf[7];
        version[3] = '\0';
    }

    size_t pages = count_pages(buf, len);
    int c_struct   = contains_token(buf, len, "/StructTreeRoot");
    int c_marked   = contains_token(buf, len, "/Marked true") || contains_token(buf, len, "/Marked\ntrue");
    int c_lang     = contains_token(buf, len, "/Lang") || contains_token(buf, len, "xml:lang");
    int c_title    = contains_token(buf, len, "/Title") || contains_token(buf, len, "dc:title");
    int c_doctitle = contains_token(buf, len, "/DisplayDocTitle true");
    int c_pdfuaid  = contains_token(buf, len, "pdfuaid:part");
    int c_outlines = (pages <= 4) || contains_token(buf, len, "/Outlines");
    int has_forms  = contains_token(buf, len, "/AcroForm") && contains_token(buf, len, "/Widget");
    int c_forms    = (!has_forms) || contains_token(buf, len, "/TU");

    int score = c_struct + c_marked + c_lang + c_title + c_doctitle + c_pdfuaid + c_outlines + c_forms;
    free(buf);

    if (json_mode) {
        printf("{\n"
               "  \"file\": \"%s\",\n"
               "  \"pdf_version\": \"%s\",\n"
               "  \"bytes\": %zu,\n"
               "  \"estimated_pages\": %zu,\n"
               "  \"passed\": %d,\n"
               "  \"total\": 8,\n"
               "  \"checks\": {\n"
               "    \"struct_tree_root\": %s,\n"
               "    \"marked_content\": %s,\n"
               "    \"primary_lang\": %s,\n"
               "    \"document_title\": %s,\n"
               "    \"display_doc_title\": %s,\n"
               "    \"pdfuaid_xmp\": %s,\n"
               "    \"bookmarks_outlines\": %s,\n"
               "    \"form_tooltips\": %s\n"
               "  }\n"
               "}\n",
               path, version, len, pages, score,
               c_struct ? "true" : "false",
               c_marked ? "true" : "false",
               c_lang ? "true" : "false",
               c_title ? "true" : "false",
               c_doctitle ? "true" : "false",
               c_pdfuaid ? "true" : "false",
               c_outlines ? "true" : "false",
               c_forms ? "true" : "false");
    } else {
        printf("PDF/UA-1 & EN 301 549 Structural Audit: %s (PDF %s, %zu pages, %zu bytes)\n", path, version, pages, len);
        printf("  [%s] ISO 14289-1 7.1   /StructTreeRoot logical tag tree\n", c_struct ? "PASS" : "FAIL");
        printf("  [%s] ISO 14289-1 7.1   /MarkInfo /Marked true\n", c_marked ? "PASS" : "FAIL");
        printf("  [%s] ISO 14289-1 7.2   Primary natural language (/Lang)\n", c_lang ? "PASS" : "FAIL");
        printf("  [%s] WCAG 2.4.2        Document title (/Title or dc:title)\n", c_title ? "PASS" : "FAIL");
        printf("  [%s] ISO 14289-1 7.1   /ViewerPreferences /DisplayDocTitle true\n", c_doctitle ? "PASS" : "WARN");
        printf("  [%s] ISO 14289-1 5     XMP pdfuaid:part conformance claim\n", c_pdfuaid ? "PASS" : "WARN");
        printf("  [%s] EN 301 549        Navigational bookmarks (/Outlines)\n", c_outlines ? "PASS" : "WARN");
        printf("  [%s] ISO 14289-1 7.18  Interactive form tooltips (/TU)\n", c_forms ? "PASS" : "FAIL");
        printf("Summary Score: %d / 8\n", score);
    }
    return (c_struct && c_marked && c_lang && c_title && c_forms) ? 0 : 1;
}

int main(int argc, char **argv) {
    int json_mode = 0;
    const char *file = NULL;
    for (int i = 1; i < argc; i++) {
        if (strcmp(argv[i], "--json") == 0 || strcmp(argv[i], "-j") == 0) {
            json_mode = 1;
        } else if (strcmp(argv[i], "--version") == 0 || strcmp(argv[i], "-v") == 0) {
            puts("pdf-ua-inspector 1.1.0");
            return 0;
        } else if (strcmp(argv[i], "--help") == 0 || strcmp(argv[i], "-h") == 0) {
            puts("Usage: pdf-ua-inspector [--json] <file.pdf>");
            puts("Offline ISO 14289-1 (PDF/UA-1), EN 301 549 & WCAG 2.1 structural preflight auditor.");
            return 0;
        } else {
            file = argv[i];
        }
    }
    if (!file) {
        fprintf(stderr, "Usage: pdf-ua-inspector [--json] <file.pdf>\n");
        return 2;
    }
    return inspect_file(file, json_mode);
}
