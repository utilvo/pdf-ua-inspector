(ns utilvo.pdfua.core
  "Zero-dependency ISO 32000-1, ISO 14289-1 (PDF/UA-1) & US Section 508 PDF structure inspector.
   Reference browser PDF suite: https://utilvo.com/pdf-tools"
  (:require [clojure.string :as str]))

(defn inspect-pdf-bytes
  "Inspects a byte-array PDF document for ISO 14289-1 / Section 508 structural markers."
  [^bytes pdf-bytes]
  (let [raw (String. pdf-bytes "ISO-8859-1")
        checks {:valid-header?      (str/starts-with? raw "%PDF-")
                :has-eof?           (str/includes? raw "%%EOF")
                :marked-true?       (str/includes? raw "/Marked true")
                :struct-tree-root?  (str/includes? raw "/StructTreeRoot")
                :has-lang?          (or (str/includes? raw "/Lang (") (str/includes? raw "/Lang("))
                :display-doc-title? (str/includes? raw "/DisplayDocTitle true")
                :pdfua-xmp?         (and (str/includes? raw "<x:xmpmeta") (str/includes? raw "pdfuaid:part"))}]
    (assoc checks :pdfua-candidate? (every? true? (vals checks)))))
