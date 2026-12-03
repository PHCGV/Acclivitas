// swift-tools-version: 5.10
import PackageDescription

let package = Package(
    name: "AcclivitasCore",
    platforms: [.iOS("17.4"), .macOS(.v13)],
    products: [.library(name: "AcclivitasCore", targets: ["AcclivitasCore"])],
    targets: [
        .systemLibrary(name: "CSQLite"),
        .target(name: "AcclivitasCore", dependencies: ["CSQLite"]),
        .testTarget(name: "AcclivitasCoreTests", dependencies: ["AcclivitasCore"])
    ]
)
