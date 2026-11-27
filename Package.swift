// swift-tools-version: 5.9
import PackageDescription

let package = Package(
    name: "PdfUaInspector",
    products: [
        .library(name: "PdfUaInspector", targets: ["PdfUaInspector"]),
    ],
    targets: [
        .target(name: "PdfUaInspector"),
    ]
)
