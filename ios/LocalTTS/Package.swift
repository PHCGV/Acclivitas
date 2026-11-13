// swift-tools-version: 5.9
import PackageDescription
let package = Package(
    name: "AcclivitasTTS",
    platforms: [.iOS(.v15)],
    products: [.library(name: "AcclivitasTTS", targets: ["AcclivitasTTS"])],
    targets: [
        .binaryTarget(name: "SherpaOnnx", path: "Vendor/sherpa-onnx.xcframework"),
        .binaryTarget(name: "OnnxRuntime", path: "Vendor/onnxruntime.xcframework"),
        .target(name: "CPiper", dependencies: ["SherpaOnnx", "OnnxRuntime"],
        linkerSettings: [
            .linkedLibrary("c++"),
            .linkedFramework("Accelerate")
        ]),
        .target(name: "AcclivitasTTS", dependencies: ["CPiper"], resources: [.copy("Resources/tts")]),
        .testTarget(name: "AcclivitasTTSTests", dependencies: ["AcclivitasTTS"])
    ]
)
