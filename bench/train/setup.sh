#!/usr/bin/env bash
set -euo pipefail
train_root="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$train_root"
train_python="${ACCLIVITAS_PYTHON:-$train_root/.tooling/bench-venv/bin/python}"
"$train_python" -c 'import sys; assert sys.version_info[:2] == (3,12), "Use Python 3.12"'
"$train_python" -m venv .tooling/llm-train-venv
.tooling/llm-train-venv/bin/python -m pip install -r bench/train/requirements.lock.txt
PYTHONPATH=bench .tooling/llm-train-venv/bin/python -m acclivitas_bench.training_worker --probe
