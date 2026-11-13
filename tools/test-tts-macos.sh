#!/bin/zsh
set -euo pipefail
cd "$(dirname "$0")/.."
task_root="$PWD"
native="$task_root/.tooling/tts/runtime/macos/sherpa-onnx-v1.12.32-osx-arm64-shared"
test_dir="$task_root/.tooling/tts/smoke"
sdk_path="${ACCLIVITAS_SWIFT_SDK:-$(xcrun --show-sdk-path)}"
mkdir -p "$test_dir/CPiper"
cat > "$test_dir/CPiper/module.modulemap" <<EOF
module CPiper { header "$task_root/ios/LocalTTS/Sources/CPiper/include/CPiper.h" export * }
EOF
# SwiftPM normally generates Bundle.module. This harness also works with CLT-only Swift installs.
cat > "$test_dir/Resources.swift" <<'EOF'
import Foundation
extension Bundle { static let module = Bundle.main }
EOF
clang -std=c11 -mmacosx-version-min=12.0 -isysroot "$sdk_path" -I "$native/include" -I ios/LocalTTS/Sources/CPiper/include \
    -c ios/LocalTTS/Sources/CPiper/CPiper.c -o "$test_dir/CPiper.o"
swiftc -sdk "$sdk_path" -target arm64-apple-macosx12.0 -swift-version 5 -parse-as-library -I "$test_dir/CPiper" \
    ios/LocalTTS/Sources/AcclivitasTTS/PiperSynthesizer.swift \
    ios/LocalTTS/Sources/AcclivitasTTS/ActivityAudioButton.swift \
    "$test_dir/Resources.swift" tts/tests/smoke.swift "$test_dir/CPiper.o" \
    -L "$native/lib" -lsherpa-onnx-c-api -Xlinker -rpath -Xlinker "$native/lib" \
    -o "$test_dir/smoke"
"$test_dir/smoke" "$task_root/.tooling/tts/assets"
