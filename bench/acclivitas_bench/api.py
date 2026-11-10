import asyncio
import importlib.metadata
import json
import os
import platform
import shutil
import uuid
from contextlib import asynccontextmanager
from pathlib import Path
from urllib.parse import urlparse
from typing import Literal
from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse, Response, FileResponse
from fastapi.staticfiles import StaticFiles
from pydantic import BaseModel, ConfigDict, Field
from .domain import Verdict, now
from .store import Store, Conflict
from .runner import Runner, ROOT, baseline_metadata
from .models import LOCK, verify_import
from .exports import report_csv, report_html
from .prompts import get_prompt, RUBRIC


class Input(BaseModel):
    model_config = ConfigDict(extra="forbid")


class ReviewInput(Input):
    version: int = Field(ge=1)
    expected_revision: int = Field(ge=0)
    verdict: Verdict
    reason: str = Field(min_length=1, max_length=2000)
    reviewer: str = Field(min_length=1, max_length=120)


class EditInput(Input):
    version: int = Field(ge=1)
    changes: dict


class DiscardInput(Input):
    version: int = Field(ge=1)
    discarded: bool


class RunInput(Input):
    case_ids: list[str] = Field(min_length=1, max_length=1000)
    evaluators: list[str] = Field(min_length=1, max_length=2)
    prompt_version: str = "teacher-v6"


class ReportInput(Input):
    run_id: str


class SupervisedInput(Input):
    protocol: Literal['supervised-v1','weights-v2'] = 'supervised-v1'


class ComparisonInput(Input):
    baseline_id: str
    candidate_id: str


class ExplanationInput(Input):
    case_id: str
    evaluator: str
    verdict: str
    note: str = Field(max_length=2000)
    expected_revision: int = Field(ge=0)


def create_app(data_dir=None, seed=None):
    folder = Path(data_dir or os.environ.get("ACCLIVITAS_BENCH_DATA", ROOT/".tooling/llm-bench")).resolve()
    store = Store(folder/"bench.sqlite3")
    if seed is None:
        seed = json.loads((ROOT/"bench/data/cases.json").read_text())
        seed += json.loads((ROOT/"bench/data/weight_candidates.json").read_text())
    store.seed(seed)
    runner = Runner(store, folder)

    @asynccontextmanager
    async def lifespan(app):
        store.recover()
        yield
        runner.close()

    app = FastAPI(title="Acclivitas · bancada local", lifespan=lifespan, docs_url=None, redoc_url=None)
    app.state.store, app.state.runner = store, runner

    @app.middleware("http")
    async def local_only(request, call_next):
        host = request.headers.get("host", "")
        if host.split(":")[0] not in ("127.0.0.1", "localhost"):
            return JSONResponse({"detail": "A bancada aceita somente endereço local."}, status_code=403)
        if request.method not in ("GET", "HEAD"):
            origin = request.headers.get("origin")
            if origin and (urlparse(origin).netloc != host or urlparse(origin).scheme != "http"):
                return JSONResponse({"detail": "Origem da requisição recusada."}, status_code=403)
            if request.headers.get("sec-fetch-site") == "cross-site":
                return JSONResponse({"detail": "Origem externa recusada."}, status_code=403)
            if request.url.path != "/api/model/import":
                try:
                    length = int(request.headers.get("content-length", "0"))
                    if length < 0:
                        raise ValueError()
                except ValueError:
                    return JSONResponse({"detail": "Tamanho da requisição inválido."}, status_code=400)
                if length > 100_000:
                    return JSONResponse({"detail": "Requisição grande demais."}, status_code=413)
        response = await call_next(request)
        response.headers["X-Content-Type-Options"] = "nosniff"
        response.headers["Content-Security-Policy"] = "default-src 'self'; script-src 'self'; style-src 'self'; font-src 'self'; img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'"
        response.headers["Cache-Control"] = "no-store"
        return response

    @app.exception_handler(Conflict)
    async def conflict(request, exc):
        return JSONResponse({"detail": str(exc)}, status_code=409)

    @app.exception_handler(ValueError)
    async def invalid(request, exc):
        return JSONResponse({"detail": str(exc)}, status_code=400)

    @app.exception_handler(KeyError)
    async def missing(request, exc):
        return JSONResponse({"detail": str(exc).strip("'")}, status_code=404)

    @app.get("/api/health")
    def health():
        model = store.get_setting("model")
        return dict(python=platform.python_version(), runtime=importlib.metadata.version("litert-lm-api"), backend="CPU",
            model={k: v for k, v in model.items() if k != "path"} if model else None, target_model=LOCK,
            baseline=baseline_metadata(), storage="SQLite local", disk_free_bytes=shutil.disk_usage(folder).free,
            active_run=runner.active if runner.thread and runner.thread.is_alive() and getattr(runner, 'active_kind', None) != 'training' else None,
            active_processing=runner.active if runner.thread and runner.thread.is_alive() else None,
            processing_kind=getattr(runner, 'active_kind', None))

    @app.post("/api/model/import")
    async def import_model(request: Request):
        if request.headers.get("content-type") != "application/octet-stream":
            raise ValueError("Envie o arquivo como conteúdo binário.")
        uploads = folder/"uploads"
        uploads.mkdir(exist_ok=True)
        path = uploads/(uuid.uuid4().hex+".part")
        total = 0
        try:
            with path.open("wb") as out:
                async for chunk in request.stream():
                    total += len(chunk)
                    if total > LOCK["size"]:
                        raise ValueError("Arquivo maior que o modelo esperado.")
                    out.write(chunk)
            metadata = await asyncio.to_thread(verify_import, path, folder)
            store.set_setting("model", metadata)
            return {k: v for k, v in metadata.items() if k != "path"}
        finally:
            path.unlink(missing_ok=True)

    @app.get("/api/cases")
    def cases():
        return store.cases()

    @app.get("/api/criteria")
    def criteria():
        return dict(rubric=RUBRIC, confirmed="2026-11-05", prompts=[dict(version=v, sha256=get_prompt(v)["sha256"])
                    for v in ("teacher-v3", "teacher-v4", "teacher-v5", "teacher-v6")], default_prompt="teacher-v6")

    @app.get("/api/cases/{id}")
    def case(id: str, version: int | None = None):
        return store.case(id, version)

    @app.get("/api/cases/{id}/reviews")
    def reviews(id: str, version: int):
        return store.reviews(id, version)

    @app.post("/api/cases/{id}/reviews")
    def review(id: str, body: ReviewInput):
        return store.review(id, **body.model_dump())

    @app.patch("/api/cases/{id}")
    def edit(id: str, body: EditInput):
        return store.edit(id, body.version, body.changes)

    @app.post("/api/cases/{id}/discard")
    def discard(id: str, body: DiscardInput):
        return store.discard(id, body.version, body.discarded)

    @app.post("/api/runs")
    def start(body: RunInput):
        run = runner.start(body.case_ids, body.evaluators, prompt_version=body.prompt_version)
        return store.run(run["id"], public=True)

    @app.get("/api/runs")
    def runs():
        return store.runs()

    @app.get("/api/runs/{id}")
    def run(id: str):
        result = store.run(id, public=True)
        if result["manifest"].get("kind") == "supervised":
            snapshot = result["manifest"]["snapshot"]
            with store.db() as c:
                c.execute("BEGIN")
                changed = [case["id"] for case in result["cases"] if store.latest(c, case["id"])["version"] != case["version"]
                           or store.review_at(c, case["id"], case["version"]) != snapshot["reviews"][case["id"]]]
            result["snapshot_updates"] = dict(changed_case_ids=changed,
                note="Os resultados usam as revisões congeladas; crie outro experimento para considerar alterações.")
        return result

    @app.post("/api/supervised/experiments")
    def supervised_start(body: SupervisedInput = SupervisedInput()):
        created = runner.start_supervised(protocol=body.protocol)
        return run(created["id"])

    @app.get("/api/supervised/experiments/{id}")
    def supervised_get(id: str):
        result = run(id)
        if result["manifest"].get("kind") != "supervised":
            raise KeyError("Experimento supervisionado não encontrado.")
        return result

    @app.post("/api/supervised/experiments/{id}/cancel")
    def supervised_cancel(id: str):
        supervised_get(id)
        runner.cancel(id)
        return {"message": "Cancelamento solicitado. O retrato e os resultados concluídos serão preservados."}

    @app.post("/api/runs/{id}/cancel")
    def cancel(id: str):
        store.run(id)
        runner.cancel(id)
        return {"message": "Cancelamento solicitado."}

    @app.post("/api/runs/{id}/explanations")
    def explanation(id: str, body: ExplanationInput):
        return store.explanation_review(id, body.case_id, body.evaluator, body.verdict, body.note, body.expected_revision)

    @app.post("/api/reports")
    def create_report(body: ReportInput):
        return store.create_report(body.run_id)

    @app.post("/api/comparisons")
    def comparison(body: ComparisonInput):
        return store.create_comparison(body.baseline_id, body.candidate_id)

    @app.get("/api/reports")
    def reports():
        return store.reports()

    @app.get("/api/reports/{id}")
    def report(id: str):
        return store.report(id)

    @app.get("/api/reports/{id}/export/{format}")
    def export(id: str, format: str):
        report = store.report(id)
        if format == "json":
            return Response(json.dumps(report, ensure_ascii=False, indent=2), media_type="application/json", headers={"Content-Disposition": f'attachment; filename="relatorio-{id}.json"'})
        if format == "csv":
            return Response(report_csv(report), media_type="text/csv; charset=utf-8", headers={"Content-Disposition": f'attachment; filename="relatorio-{id}.csv"'})
        if format == "html":
            return Response(report_html(report), media_type="text/html; charset=utf-8", headers={"Content-Disposition": f'attachment; filename="relatorio-{id}.html"'})
        raise ValueError("Formato de exportação inválido.")

    from .training_api import register
    register(app, store, runner)

    app.mount("/static", StaticFiles(directory=ROOT/"bench/static"), name="static")

    @app.get("/")
    def index():
        return FileResponse(ROOT/"bench/static/index.html")

    return app
