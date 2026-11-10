#!/usr/bin/env bash
set -euo pipefail
bench_root="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
bench_python="$bench_root/.tooling/bench-venv/bin/python"
if [[ ! -x "$bench_python" ]]; then
  echo "Prepare a bancada primeiro: ./bench/setup.sh" >&2
  exit 1
fi
cd "$bench_root"
export PYTHONPATH="$bench_root/bench"
exec "$bench_python" -m acclivitas_bench "$@"
