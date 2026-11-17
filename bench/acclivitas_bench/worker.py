"""Isolated native inference process. Stdout has a prefixed, bounded event protocol."""
import base64
import json
import os
import subprocess
import sys
import time
from pathlib import Path
from .domain import VERDICTS, dumps, digest, parse_judgment
from .prompts import conversation_input

PREFIX = "BENCH_EVENT "


def emit(type, **values):
    print(PREFIX + dumps(dict(type=type, **values)), flush=True)


def parse_output(raw, output_kind):
    if output_kind != "verdict_only":
        return parse_judgment(raw)
    if len(raw) > 16000:
        raise ValueError("Saída grande demais.")
    label = json.loads(raw)
    if label not in VERDICTS:
        raise ValueError("Parecer fora dos quatro rótulos.")
    return {"parecer": label}


def rules(cases, command):
    results = {}
    emit("phase", phase="loading", evaluator="rules")
    start = time.perf_counter()
    with subprocess.Popen(command, stdin=subprocess.PIPE, stdout=subprocess.PIPE, text=True, encoding="utf-8", bufsize=1) as process:
        if process.stdout.readline().strip() != "READY":
            raise RuntimeError("O comparador JVM não iniciou corretamente. Execute a preparação.")
        emit("loaded", evaluator="rules", elapsed_s=time.perf_counter()-start)
        for case in cases:
            emit("phase", phase="evaluating", evaluator="rules", case_id=case["id"], version=case["version"])
            encode = lambda value: base64.b64encode(value.encode()).decode()
            line = "\t".join([encode("course:bench:"+case["id"]), encode(case["reference"]), encode(case["answer"]),
                              encode("TEXT"), ",".join(encode(v) for v in case["accepted"])]+([encode(case["language"])] if "language" in case else []))
            start = time.perf_counter()
            process.stdin.write(line+"\n")
            process.stdin.flush()
            raw = process.stdout.readline().strip()
            elapsed = time.perf_counter()-start
            if raw not in ("true", "false"):
                result = dict(status="runtime_error", output=None, raw=raw, elapsed_s=elapsed, error="Resposta inesperada do comparador JVM.")
            else:
                result = dict(status="ok", raw=raw, error="",
                     elapsed_s=elapsed, output=dict(parecer="equivalente" if raw == "true" else "diferente",
                         explicacao_pt="Comparação binária de StudyRules; não avalia equivalência semântica nem produz explicação pedagógica."))
            results[case["id"]] = result
            emit("result", case_id=case["id"], version=case["version"], evaluator="rules", **result)
        process.stdin.close()
        process.wait(timeout=10)
    return results


def gemma(cases, path, config, cache, prompt_spec, audit_path):
    emit("phase", phase="loading", evaluator="gemma")
    import litert_lm
    litert_lm.set_min_log_severity(litert_lm.LogSeverity.ERROR)
    start = time.perf_counter()
    with litert_lm.Engine(path, backend=litert_lm.Backend.CPU(thread_count=config["threads"]),
                         max_num_tokens=config["context_tokens"], cache_dir=cache) as engine:
        emit("loaded", evaluator="gemma", elapsed_s=time.perf_counter()-start)
        for case in cases:
            emit("phase", phase="evaluating", evaluator="gemma", case_id=case["id"], version=case["version"])
            start = time.perf_counter()
            raw = ""
            try:
                request = conversation_input(case, prompt_spec)
                schema = prompt_spec.get("response_schema")
                messages = [litert_lm.Message.user(litert_lm.Contents.of(text)) if role == "user" else litert_lm.Message.model(litert_lm.Contents.of(text)) for role, text in request["messages"]]
                with engine.create_conversation(system_message=request["system_message"], messages=messages, max_output_tokens=config["max_output_tokens"],
                    constrained_decoding_config=litert_lm.ConstrainedDecodingConfig(enable=True,
                        provider=litert_lm.LiteRtLmConstraintProviderType.LL_GUIDANCE if prompt_spec.get("constraint_provider")=="ll_guidance" else None) if schema else None,
                    sampler_config=litert_lm.SamplerConfig(top_k=config["top_k"], top_p=config["top_p"], temperature=config["temperature"], seed=config["seed"])) as conversation:
                    rendered = conversation.render_message_to_string(request["message"])
                    with Path(audit_path).open("a") as audit:
                        audit.write(dumps(dict(case_id=case["id"], version=case["version"], prompt_sha256=prompt_spec["sha256"],
                                               rendered=rendered, rendered_sha256=digest(rendered)))+"\n")
                    response = conversation.send_message(request["message"], response_format=litert_lm.ResponseFormat.json(schema) if schema else None)
                    raw = "".join(p.get("text", "") for p in response.get("content", []) if p.get("type") == "text")
                try:
                    output = parse_output(raw, prompt_spec.get("output_kind"))
                except ValueError as error:
                    emit("result", case_id=case["id"], version=case["version"], evaluator="gemma", status="invalid_output",
                         output=None, raw=raw[:16000], elapsed_s=time.perf_counter()-start, error=str(error))
                else:
                    emit("result", case_id=case["id"], version=case["version"], evaluator="gemma", status="ok",
                         output=output, raw=raw, elapsed_s=time.perf_counter()-start)
            except MemoryError:
                raise
            except Exception as error:
                emit("result", case_id=case["id"], version=case["version"], evaluator="gemma", status="runtime_error",
                     output=None, raw=raw[:16000], elapsed_s=time.perf_counter()-start, error=str(error))


def main():
    job = json.loads(sys.stdin.readline())
    try:
        if "rules" in job["evaluators"]:
            rules(job["cases"], job["baseline_command"])
        if "gemma" in job["evaluators"]:
            gemma(job["cases"], job["model_path"], job["config"], job["cache"], job["prompt_spec"], job["audit_path"])
        emit("done")
    except Exception as error:
        emit("fatal", status="memory_error" if isinstance(error, MemoryError) else "runtime_error", error=str(error))
        sys.exit(1)


if __name__ == "__main__":
    main()
