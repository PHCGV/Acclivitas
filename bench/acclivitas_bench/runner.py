import hashlib
import importlib.metadata
import json
import os
import queue
import signal
import subprocess
import sys
import threading
import time
from pathlib import Path
from .domain import dumps, digest, model_input
from .prompts import get_prompt
from .store import Conflict
from .worker import PREFIX

ROOT = Path(__file__).resolve().parents[2]
BASELINE = ROOT / "bench/baseline/build/install/acclivitas-baseline/bin/acclivitas-baseline"
DEFAULT_CONFIG = dict(threads=4, max_output_tokens=256, context_tokens=4096, temperature=0, top_k=1, top_p=1, seed=42)


def baseline_metadata():
    paths = [ROOT/"android/core/src/main/kotlin/br/com/pausa/core/StudyRules.kt",
             ROOT/"bench/baseline/src/main/kotlin/br/com/pausa/bench/Main.kt"]
    h = hashlib.sha256()
    for p in paths:
        h.update(p.read_bytes())
        h.update(b"\0")
    sha = h.hexdigest()
    stamp = BASELINE.parent.parent/"source.sha256"
    return dict(source_sha256=sha, built_sha256=stamp.read_text().strip() if stamp.is_file() else None,
                available=BASELINE.is_file() and stamp.is_file() and stamp.read_text().strip() == sha,
                mapping="true=equivalente; false=diferente", item_kind="TEXT", course_normalization=True)


class Runner:
    def __init__(self, store, data_dir, timeout=120, worker_command=None):
        self.store = store
        self.data_dir = Path(data_dir)
        self.data_dir.mkdir(parents=True, exist_ok=True)
        self.timeout = timeout
        self.worker_command = worker_command or [sys.executable, "-m", "acclivitas_bench.worker"]
        self.test_worker = worker_command is not None
        self.stop_event = threading.Event()
        self.thread = None
        self.process = None
        self.lock = threading.Lock()
        self.active = None

    def start(self, ids, evaluators, prompt_version="teacher-v6"):
        with self.lock:
            prompt = get_prompt(prompt_version)
            if self.thread and self.thread.is_alive():
                raise Conflict("Já existe uma execução em andamento.")
            baseline = baseline_metadata()
            model = self.store.get_setting("model")
            if not self.test_worker:
                if "rules" in evaluators and not baseline["available"]:
                    raise ValueError("Prepare o comparador JVM antes de executar as regras.")
                if "gemma" in evaluators:
                    if not model or not Path(model["path"]).is_file():
                        raise ValueError("Importe primeiro o arquivo do Gemma na preparação.")
                    if Path(model["path"]).stat().st_size != model["size"]:
                        raise ValueError("O arquivo do modelo foi alterado. Importe novamente.")
                    with Path(model["path"]).open("rb") as stream:
                        if hashlib.file_digest(stream, "sha256").hexdigest() != model["sha256"]:
                            raise ValueError("O conteúdo do modelo mudou após a importação. Importe novamente.")
            manifest = dict(config=DEFAULT_CONFIG, timeout_s=self.timeout, backend="CPU", runtime="litert-lm-api",
                worker_sha256=hashlib.sha256((ROOT/"bench/acclivitas_bench/worker.py").read_bytes()).hexdigest(),
                runtime_version=importlib.metadata.version("litert-lm-api"), prompt=prompt["instruction"], format_examples=prompt["examples"],
                prompt_spec=prompt, prompt_sha256=prompt["sha256"], prompt_version=prompt["version"], baseline=baseline,
                model={k: v for k, v in (model or {}).items() if k != "path"},
                mode="software_test" if self.test_worker else "real", python=sys.version.split()[0],
                platform=os.uname().sysname+" "+os.uname().machine,
                machine=dict(cpu=next((line.split(':',1)[1].strip() for line in Path('/proc/cpuinfo').read_text().splitlines() if line.startswith('model name')), 'Não identificado'),
                             ram_total_mib=int(Path('/proc/meminfo').read_text().splitlines()[0].split()[1])/1024))
            run = self.store.create_run(ids, evaluators, manifest)
            self.active = run["id"]
            self.active_kind = "native"
            self.stop_event.clear()
            self.thread = threading.Thread(target=self._execute, args=(run, model), daemon=True)
            self.thread.start()
            return run

    def start_supervised(self, protocol='supervised-v1'):
        from .supervised import prepare_experiment
        with self.lock:
            if self.thread and self.thread.is_alive():
                raise Conflict("Já existe uma execução em andamento.")
            baseline = baseline_metadata()
            if not self.test_worker and not baseline["available"]:
                raise ValueError("Prepare o comparador JVM antes do experimento supervisionado.")
            run = prepare_experiment(self.store, baseline, test_worker=self.test_worker, protocol=protocol)
            self.active = run["id"]
            self.active_kind = "native"
            self.stop_event.clear()
            self.thread = threading.Thread(target=self._execute, args=(run, None), daemon=True)
            self.thread.start()
            return run

    def start_training(self, kind, spec, resume_id=None, campaign_id=None):
        from .training_runner import start
        return start(self, kind, spec, resume_id, campaign_id)

    def _execute(self, run, model):
        id = run["id"]
        folder = self.data_dir/"runs"/id
        folder.mkdir(parents=True, exist_ok=True)
        telemetry = {"load_s": {}, "rss_peak_mib": None, "phase": "starting"}
        events = queue.Queue()
        process = None
        final_status, message = "runtime_error", "O processo terminou sem confirmar o término."
        phase_started = time.monotonic()
        try:
            env = dict(os.environ, PYTHONPATH=str(ROOT/"bench"))
            supervised = run["manifest"].get("kind") == "supervised"
            command = self.worker_command
            if supervised:
                if not self.test_worker:
                    command = [sys.executable, "-m", "acclivitas_bench.supervised_worker"]
                env.update(OPENBLAS_NUM_THREADS="4", OMP_NUM_THREADS="4", MKL_NUM_THREADS="4")
            if not env.get("JAVA_HOME") and Path("/usr/lib/jvm/java-17-temurin-jdk").is_dir():
                env["JAVA_HOME"] = "/usr/lib/jvm/java-17-temurin-jdk"
            with (folder/"worker.log").open("w") as log:
                process = subprocess.Popen(command, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                    stderr=log, text=True, encoding="utf-8", bufsize=1, env=env, cwd=ROOT, start_new_session=True)
                self.process = process
                def read_events():
                    try:
                        for line in process.stdout:
                            if line.startswith(PREFIX):
                                events.put(json.loads(line[len(PREFIX):]))
                    except (ValueError, OSError):
                        events.put(dict(type="fatal", status="runtime_error", error="Protocolo do processo inválido."))
                    finally:
                        events.put(None)
                threading.Thread(target=read_events, daemon=True).start()
                job = dict(cases=[dict(model_input(c), id=c["id"], version=c["version"]) for c in run["cases"]],
                    evaluators=run["manifest"]["evaluators"], config=run["manifest"]["config"], prompt_spec=run["manifest"].get("prompt_spec"),
                    baseline_command=[str(BASELINE)], model_path=(model or {}).get("path"), cache=str(self.data_dir/"cache"), audit_path=str(folder/"inputs.jsonl"))
                if supervised:
                    job.update(snapshot=run["manifest"]["snapshot"], artifact_dir=str(folder/"artifacts"))
                (self.data_dir/"cache").mkdir(exist_ok=True)
                job_path = folder/"job.json"
                job_path.write_text(dumps(job))
                job_path.chmod(0o600)
                process.stdin.write(dumps(job)+"\n")
                process.stdin.close()
                while True:
                    if self.stop_event.is_set():
                        final_status, message = "cancelled", "Execução cancelada. Resultados concluídos foram preservados."
                        break
                    if time.monotonic()-phase_started > self.timeout:
                        final_status, message = "timeout", "Tempo limite atingido; não é erro linguístico do aluno."
                        break
                    try:
                        for line in Path(f"/proc/{process.pid}/status").read_text().splitlines():
                            if line.startswith("VmRSS:"):
                                rss = int(line.split()[1])/1024
                                telemetry["rss_peak_mib"] = max(telemetry["rss_peak_mib"] or 0, rss)
                    except (OSError, ValueError):
                        pass
                    if (telemetry["rss_peak_mib"] or 0) > 4096:
                        final_status, message = "memory_error", "O processo ultrapassou o limite de 4 GiB de RAM."
                        break
                    try:
                        event = events.get(timeout=.15)
                    except queue.Empty:
                        continue
                    if event is None:
                        break
                    kind = event["type"]
                    if kind in ("phase", "loaded", "result"):
                        phase_started = time.monotonic()
                    if kind == "phase":
                        telemetry["phase"] = event["phase"]
                        telemetry["evaluator"] = event["evaluator"]
                        telemetry["case_id"] = event.get("case_id")
                        if event.get("case_id"):
                            self.store.result(id, event["case_id"], event["version"], event["evaluator"], "running", None, None)
                    elif kind == "loaded":
                        telemetry["load_s"][event["evaluator"]] = event["elapsed_s"]
                    elif kind == "telemetry":
                        telemetry.update(event["values"])
                    elif kind == "result":
                        self.store.result(id, event["case_id"], event["version"], event["evaluator"], event["status"],
                            event.get("output"), event["elapsed_s"], event.get("raw", ""), event.get("error", ""))
                    elif kind == "fatal":
                        final_status, message = event["status"], event.get("error", "Falha no processo.")
                        break
                    elif kind == "done":
                        final_status, message = "completed", "Execução concluída; consulte os estados individuais."
                        break
                    self.store.telemetry(id, telemetry)
        except Exception as error:
            message = f"Não foi possível executar o processo: {error}"
        finally:
            if process:
                self._kill(process)
            if final_status == "completed" and any(r["status"] in ("pending", "running") for r in self.store.run(id)["results"]):
                final_status, message = "interrupted", "O processo terminou antes de registrar todos os casos."
            telemetry["phase"] = final_status
            self.store.telemetry(id, telemetry)
            self.store.finish(id, final_status, message)
            self.process = None

    @staticmethod
    def _kill(process):
        try:
            os.killpg(process.pid, signal.SIGTERM)
        except ProcessLookupError:
            pass
        try:
            process.wait(timeout=2)
        except subprocess.TimeoutExpired:
            try:
                os.killpg(process.pid, signal.SIGKILL)
            except ProcessLookupError:
                pass
            process.wait(timeout=2)

    def cancel(self, id):
        if self.active == id and self.thread and self.thread.is_alive():
            self.stop_event.set()

    def close(self):
        self.stop_event.set()
        if self.thread:
            self.thread.join(timeout=4)
        if self.process:
            self._kill(self.process)
