# Acclivitas local evaluation workbench

[Português (Brasil)](README.md) · [Acclivitas](../README.en.md)

The workbench runs on your computer and supports human review, evaluator runs, comparisons, and exports. From the repository root, start with `./bench/setup.sh` if the environment has not been prepared, then run `./bench/run.sh` and open [the local workbench](http://127.0.0.1:8765).

Use the **Main language** selector in the header to choose English or Brazilian Portuguese. The default follows the browser when it is set to one of those languages, with Portuguese as the fallback. The choice is saved in that browser. Case text, review notes, model output, and exported data keep their original language.

1. In **Setup**, check evaluator availability and import the verified model if needed.
2. In **Cases**, read the prompt, target response, and candidate response. Save a verdict before viewing evaluator results.
3. In **Runs**, select the cases and evaluators and start a run. The workbench records technical failures separately.
4. In **Reports**, compare a run with human reviews or select two runs for comparison. Export CSV, JSON, or HTML.
5. In **Training**, use the controls for the available local training campaigns and review their status and metrics.

To run the Python tests after setup:

```sh
PYTHONPATH=bench .tooling/bench-venv/bin/python -m pytest bench/tests -q
```

See the [Portuguese technical guide](README.md) for model preparation, dataset provenance, training protocols, and storage.
