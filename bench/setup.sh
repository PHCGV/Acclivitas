#!/usr/bin/env bash
set -euo pipefail
bench_root="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$bench_root"
bench_python="${ACCLIVITAS_PYTHON:-}"
if [[ -z "$bench_python" ]]; then
  if command -v python3.12 >/dev/null; then bench_python="$(command -v python3.12)"
  else bench_python="/home/city/.cache/codex-runtimes/codex-primary-runtime/dependencies/python/bin/python3"
  fi
fi
"$bench_python" -c 'import sys; assert sys.version_info[:2] == (3,12), "Use Python 3.12"'
mkdir -p .tooling
"$bench_python" -m venv .tooling/bench-venv
.tooling/bench-venv/bin/python -m pip install -r bench/requirements.txt
export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-17-temurin-jdk}"
export GRADLE_USER_HOME="${ACCLIVITAS_GRADLE_HOME:-$bench_root/.tooling/bench-gradle}"
./legacy/android/gradlew -p bench/baseline installDist :core:test --console=plain
PYTHONPATH=bench .tooling/bench-venv/bin/python -m pytest bench/tests -q
echo "Preparação concluída. Inicie com ./bench/run.sh"
