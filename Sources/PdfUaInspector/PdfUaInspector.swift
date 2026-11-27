import Foundation

public struct PdfUaReport: Sendable {
    public let hasHeader: Bool
    public let hasEof: Bool
    public let hasMarkedTrue: Bool
    public let hasStructTreeRoot: Bool
    public let hasLangTag: Bool
    public let hasDisplayDocTitle: Bool
    public let hasPdfUaId: Bool

    public var isPdfUaCandidate: Bool {
        hasHeader && hasEof && hasMarkedTrue && hasStructTreeRoot && hasLangTag && hasDisplayDocTitle && hasPdfUaId
    }
}

public enum PdfUaInspector {
    public static func inspect(_ data: Data) -> PdfUaReport {
        let raw = String(data: data, encoding: .isoLatin1) ?? ""
        return PdfUaReport(
            hasHeader: raw.hasPrefix("%PDF-"),
            hasEof: raw.contains("%%EOF"),
            hasMarkedTrue: raw.contains("/Marked true"),
            hasStructTreeRoot: raw.contains("/StructTreeRoot"),
            hasLangTag: raw.contains("/Lang (") || raw.contains("/Lang("),
            hasDisplayDocTitle: raw.contains("/DisplayDocTitle true"),
            hasPdfUaId: raw.contains("pdfuaid:part")
        )
    }
}
