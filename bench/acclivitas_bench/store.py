import json
import sqlite3
import uuid
from contextlib import contextmanager, nullcontext
from pathlib import Path
from .domain import Case, VERDICTS, dumps, now, digest, model_input
from .metrics import summarize
from .criteria import check_for


class Conflict(ValueError):
    pass


class Store:
    def __init__(self, path):
        self.path = Path(path)
        self.path.parent.mkdir(parents=True, exist_ok=True)
        with self.db() as c:
            c.executescript("""
            PRAGMA journal_mode=WAL;
            CREATE TABLE IF NOT EXISTS cases(id TEXT,version INTEGER,payload TEXT NOT NULL,discarded INTEGER DEFAULT 0,
              created TEXT NOT NULL,PRIMARY KEY(id,version));
            CREATE TABLE IF NOT EXISTS reviews(case_id TEXT,version INTEGER,revision INTEGER,payload TEXT NOT NULL,
              PRIMARY KEY(case_id,version,revision));
            CREATE TABLE IF NOT EXISTS runs(id TEXT PRIMARY KEY,created TEXT,status TEXT,manifest TEXT,cases TEXT,
              telemetry TEXT DEFAULT '{}',message TEXT DEFAULT '');
            CREATE TABLE IF NOT EXISTS results(run_id TEXT,case_id TEXT,version INTEGER,evaluator TEXT,status TEXT,
              output TEXT,raw TEXT DEFAULT '',elapsed_s REAL,error TEXT DEFAULT '',
              PRIMARY KEY(run_id,case_id,evaluator));
            CREATE TABLE IF NOT EXISTS reports(id TEXT PRIMARY KEY,created TEXT,payload TEXT);
            CREATE TABLE IF NOT EXISTS explanation_reviews(run_id TEXT,case_id TEXT,evaluator TEXT,revision INTEGER,payload TEXT,
              PRIMARY KEY(run_id,case_id,evaluator,revision));
            CREATE TABLE IF NOT EXISTS settings(key TEXT PRIMARY KEY,value TEXT);
            """)
            from .training_store import init_schema
            init_schema(c)
        self.path.chmod(0o600)

    @contextmanager
    def db(self):
        c = sqlite3.connect(self.path, timeout=15)
        c.row_factory = sqlite3.Row
        try:
            yield c
            c.commit()
        except Exception:
            c.rollback()
            raise
        finally:
            c.close()

    def seed(self, cases):
        validated = [Case.model_validate(v).model_dump() for v in cases]
        if len({v["id"] for v in validated}) != len(validated):
            raise ValueError("IDs duplicados.")
        with self.db() as c:
            for value in validated:
                c.execute("INSERT OR IGNORE INTO cases VALUES (?,1,?,0,?)", (value["id"], dumps(value), now()))

    @staticmethod
    def latest(c, id, version=None):
        row = c.execute("SELECT * FROM cases WHERE id=? AND (? IS NULL OR version=?) ORDER BY version DESC LIMIT 1", (id, version, version)).fetchone()
        if not row:
            raise KeyError("Caso não encontrado.")
        return dict(json.loads(row["payload"]), version=row["version"], discarded=bool(row["discarded"]))

    @staticmethod
    def review_at(c, id, version):
        row = c.execute("SELECT payload FROM reviews WHERE case_id=? AND version=? ORDER BY revision DESC LIMIT 1", (id, version)).fetchone()
        return json.loads(row[0]) if row else None

    def public_case(self, c, value):
        result = dict(value)
        review = self.review_at(c, value["id"], value["version"])
        result["review"] = review
        if review is None:
            for key in ("proposed_verdict", "proposed_reason"):
                result.pop(key, None)
            result["provenance"] = {k: v for k, v in value["provenance"].items() if k not in ("modifications", "derived_answer", "raw", "omitted_information")}
        result["criteria_check"] = check_for(result)
        from .training_store import target_at
        result['training_target'] = target_at(c,value,review) if review else None
        return result

    def case(self, id, version=None):
        with self.db() as c:
            return self.public_case(c, self.latest(c, id, version))

    def cases(self, include_reserved=False):
        with self.db() as c:
            from .training_store import reserved
            ids = c.execute("SELECT DISTINCT id FROM cases ORDER BY id").fetchall()
            return [self.public_case(c, self.latest(c, row[0])) for row in ids if include_reserved or not reserved(c,row[0])]

    def reviews(self, id, version):
        with self.db() as c:
            return [json.loads(row[0]) for row in c.execute("SELECT payload FROM reviews WHERE case_id=? AND version=? ORDER BY revision", (id, version))]

    def review(self, id, version, expected_revision, verdict, reason, reviewer, *, assisted=False):
        if verdict not in VERDICTS or not reason.strip() or not reviewer.strip():
            raise ValueError("Preencha parecer, justificativa e revisor.")
        with self.db() as c:
            c.execute("BEGIN IMMEDIATE")
            from .training_store import guard_test_edit
            guard_test_edit(c,id)
            value = self.latest(c, id)
            previous = self.review_at(c, id, version)
            current_revision = previous["revision"] if previous else 0
            if value["version"] != version or current_revision != expected_revision:
                raise Conflict("O caso ou a revisão mudou em outra aba. Atualize antes de salvar.")
            review = dict(revision=current_revision+1, verdict=verdict, reason=reason.strip(), reviewer=reviewer.strip(),
                          mode="assisted" if previous or assisted else "hidden", created=now())
            c.execute("INSERT INTO reviews VALUES (?,?,?,?)", (id, version, review["revision"], dumps(review)))
            return review

    def edit(self, id, expected_version, changes):
        allowed = {"objective", "reference", "accepted", "answer", "category", "group"}
        if not changes or set(changes)-allowed:
            raise ValueError("Campos de edição inválidos.")
        with self.db() as c:
            c.execute("BEGIN IMMEDIATE")
            from .training_store import guard_test_edit
            guard_test_edit(c,id)
            value = self.latest(c, id)
            if value["version"] != expected_version:
                raise Conflict("Este caso foi alterado em outra aba. Atualize a página.")
            payload = {k: v for k, v in value.items() if k not in ("version", "discarded")}
            payload.update(changes)
            payload["proposed_reason"] = "Proposta da versão original; conferir após a edição. " + payload["proposed_reason"]
            payload = Case.model_validate(payload).model_dump()
            c.execute("INSERT INTO cases VALUES (?,?,?,?,?)", (id, expected_version+1, dumps(payload), int(value["discarded"]), now()))
        return self.case(id)

    def discard(self, id, expected_version, discarded):
        with self.db() as c:
            c.execute("BEGIN IMMEDIATE")
            from .training_store import guard_test_edit
            guard_test_edit(c,id)
            value = self.latest(c, id)
            if value["version"] != expected_version:
                raise Conflict("O caso mudou. Atualize a página.")
            payload = {k: v for k, v in value.items() if k not in ("version", "discarded")}
            c.execute("INSERT INTO cases VALUES (?,?,?,?,?)", (id, expected_version+1, dumps(payload), int(discarded), now()))
        return self.case(id)

    def get_setting(self, key):
        with self.db() as c:
            row = c.execute("SELECT value FROM settings WHERE key=?", (key,)).fetchone()
            return json.loads(row[0]) if row else None

    def set_setting(self, key, value):
        with self.db() as c:
            c.execute("INSERT OR REPLACE INTO settings VALUES (?,?)", (key, dumps(value)))

    def create_run(self, ids, evaluators, manifest, connection=None):
        allowed = {"rules", "gemma"}
        if manifest.get("kind") == "supervised":
            from .supervised import EVALUATORS
            allowed = set(EVALUATORS)
            if manifest.get('prompt_version') == 'weights-v2':
                from .weighted import EXTRA_NAMES
                allowed.update(EXTRA_NAMES)
        if not ids or len(ids) != len(set(ids)) or not evaluators or len(evaluators) != len(set(evaluators)) or set(evaluators)-allowed:
            raise ValueError("Escolha casos únicos e avaliadores válidos.")
        with (self.db() if connection is None else nullcontext(connection)) as c:
            if connection is None:
                c.execute("BEGIN IMMEDIATE")
            if c.execute("SELECT 1 FROM runs WHERE status='running'").fetchone() or c.execute("SELECT 1 FROM training_jobs WHERE status='running'").fetchone():
                raise Conflict("Já existe uma execução em andamento.")
            from .training_store import reserved
            if any(reserved(c,id) for id in ids):raise ValueError('Casos reservados só podem ser executados pela avaliação final da campanha.')
            cases = [self.latest(c, id) for id in ids]
            if any(case["discarded"] for case in cases):
                raise ValueError("Um dos casos foi descartado. Atualize a seleção.")
            id = uuid.uuid4().hex
            manifest = dict(manifest, evaluators=evaluators, input_sha256=digest(cases))
            c.execute("INSERT INTO runs(id,created,status,manifest,cases) VALUES (?,?,'running',?,?)", (id, now(), dumps(manifest), dumps(cases)))
            c.executemany("INSERT INTO results(run_id,case_id,version,evaluator,status) VALUES (?,?,?,?,'pending')",
                          [(id, v["id"], v["version"], e) for v in cases for e in evaluators])
            return self.run(id, connection=c)

    def run(self, id, public=False, connection=None):
        with (self.db() if connection is None else nullcontext(connection)) as c:
            row = c.execute("SELECT * FROM runs WHERE id=?", (id,)).fetchone()
            if not row:
                raise KeyError("Execução não encontrada.")
            result = dict(row)
            for key in ("manifest", "cases", "telemetry"):
                result[key] = json.loads(result[key])
            results = [dict(r) for r in c.execute("SELECT * FROM results WHERE run_id=? ORDER BY case_id,evaluator", (id,))]
            for r in results:
                r["output"] = json.loads(r["output"]) if r["output"] else None
                r["reviewed"] = self.review_at(c, r["case_id"], r["version"]) is not None
                r["version_mismatch"] = self.latest(c, r["case_id"])["version"] != r["version"]
                if public and not r["reviewed"]:
                    r["output"] = None
                    r["raw"] = ""
                    r["error"] = ""  # A native error can quote the prompt or response.
                review = c.execute("SELECT payload FROM explanation_reviews WHERE run_id=? AND case_id=? AND evaluator=? ORDER BY revision DESC LIMIT 1", (id, r["case_id"], r["evaluator"])).fetchone()
                r["explanation_review"] = json.loads(review[0]) if review else None
            result["results"] = results
            if public:
                result["cases"] = [self.public_case(c, v) for v in result["cases"]]
            return result

    def runs(self):
        with self.db() as c:
            return [dict(id=row["id"],created=row["created"],status=row["status"],message=row["message"],
                         kind=json.loads(row["manifest"]).get("kind", "native"),
                         prompt_version=json.loads(row["manifest"]).get("prompt_version", "sem versão"))
                    for row in c.execute("SELECT id,created,status,message,manifest FROM runs ORDER BY created DESC")]

    def result(self, run, case, version, evaluator, status, output, elapsed, raw="", error=""):
        with self.db() as c:
            c.execute("UPDATE results SET status=?,output=?,raw=?,elapsed_s=?,error=? WHERE run_id=? AND case_id=? AND version=? AND evaluator=? AND status IN ('pending','running') AND EXISTS(SELECT 1 FROM runs WHERE id=? AND status='running')",
                      (status, dumps(output) if output else None, raw[:16000], elapsed, error[:2000], run, case, version, evaluator, run))

    def telemetry(self, id, values):
        with self.db() as c:
            c.execute("UPDATE runs SET telemetry=? WHERE id=?", (dumps(values), id))

    def finish(self, id, status, message=""):
        with self.db() as c:
            c.execute("UPDATE runs SET status=?,message=? WHERE id=? AND status='running'", (status, message, id))
            c.execute("UPDATE results SET status=?,error=? WHERE run_id=? AND status IN ('pending','running')", ("interrupted" if status == "completed" else status, message, id))

    def recover(self):
        with self.db() as c:
            ids = [r[0] for r in c.execute("SELECT id FROM runs WHERE status='running'")]
        for id in ids:
            self.finish(id, "interrupted", "A bancada foi reiniciada antes do término. Resultados concluídos foram preservados.")
        with self.db() as c:
            c.execute("UPDATE training_jobs SET status='interrupted',message='Processo interrompido pelo reinício; checkpoints preservados.' WHERE status='running'")

    def explanation_review(self, run, case, evaluator, verdict, note, expected_revision):
        if evaluator.startswith(('logistic','vote')) or evaluator == 'rules_first':
            raise ValueError("Esse avaliador fornece dados técnicos, não explicação pedagógica para avaliar.")
        if verdict not in ("adequada", "inadequada", "a revisar"):
            raise ValueError("Parecer da explicação inválido.")
        with self.db() as c:
            c.execute("BEGIN IMMEDIATE")
            r = c.execute("SELECT * FROM results WHERE run_id=? AND case_id=? AND evaluator=?", (run, case, evaluator)).fetchone()
            if not r or r["status"] != "ok" or not self.review_at(c, case, r["version"]):
                raise ValueError("Revise primeiro o caso e aguarde um resultado válido.")
            seq = c.execute("SELECT COALESCE(MAX(revision),0) FROM explanation_reviews WHERE run_id=? AND case_id=? AND evaluator=?", (run, case, evaluator)).fetchone()[0]
            if seq != expected_revision:
                raise Conflict("A avaliação da explicação mudou em outra aba.")
            value = dict(verdict=verdict, note=note, revision=seq+1, created=now())
            c.execute("INSERT INTO explanation_reviews VALUES (?,?,?,?,?)", (run, case, evaluator, seq+1, dumps(value)))
            return value

    def create_report(self, id, connection=None):
        rows = []
        with (self.db() if connection is None else nullcontext(connection)) as c:
            if connection is None:
                c.execute("BEGIN")
            run = self.run(id, connection=c)
            if run["manifest"].get("kind") == "supervised":
                from .supervised_report import create_report
                return create_report(self, run, c)
            for result in run["results"]:
                review = self.review_at(c, result["case_id"], result["version"])
                case = next(v for v in run["cases"] if v["id"] == result["case_id"])
                output = result["output"] if review else None
                rows.append(dict(case_id=case["id"], version=case["version"], category=case["category"],
                    evaluator=result["evaluator"], status=result["status"], elapsed_s=result["elapsed_s"],
                    expected=review["verdict"] if review else None, predicted=output["parecer"] if output else None,
                    explanation=output["explicacao_pt"] if output else None, review=review,
                    explanation_review=result["explanation_review"] or {}, input_sha256=digest(model_input(case)),
                    criteria_check=check_for(dict(case,review=review)),
                    version_mismatch=result["version_mismatch"],
                    comparable=bool(review and result["status"] == "ok" and not result["version_mismatch"])))
        categories = sorted({r["category"] for r in rows})
        report = dict(id=uuid.uuid4().hex, created=now(), run_id=id, run_status=run["status"],
            manifest=run["manifest"], telemetry=run["telemetry"], rows=rows,
            summary=summarize(rows, run["manifest"]["evaluators"]),
            by_category={cat: summarize([r for r in rows if r["category"] == cat], run["manifest"]["evaluators"]) for cat in categories},
            review_sha256=digest([r["review"] for r in rows]),
            note="Desenvolvimento; gabarito parcial. Não é teste reservado nem validação para conceder bônus.")
        with (self.db() if connection is None else nullcontext(connection)) as c:
            c.execute("INSERT INTO reports VALUES (?,?,?)", (report["id"], report["created"], dumps(report)))
        return report

    def create_comparison(self, baseline_id, candidate_id):
        from .comparison import compare_reports
        if baseline_id == candidate_id:
            raise ValueError("Escolha duas rodadas diferentes.")
        with self.db() as c:
            c.execute("BEGIN IMMEDIATE")
            # Both reports read the same transaction, even if a review is saved in another tab.
            before = self.create_report(baseline_id, connection=c)
            after = self.create_report(candidate_id, connection=c)
            report = compare_reports(before, after)
            c.execute("INSERT INTO reports VALUES (?,?,?)", (report["id"], report["created"], dumps(report)))
            return report

    def report(self, id):
        with self.db() as c:
            row = c.execute("SELECT payload FROM reports WHERE id=?", (id,)).fetchone()
            if not row:
                raise KeyError("Relatório não encontrado.")
            return json.loads(row[0])

    def reports(self):
        with self.db() as c:
            return [dict(id=r[0], created=r[1], kind=json.loads(r[2]).get("kind", "report"))
                    for r in c.execute("SELECT id,created,payload FROM reports ORDER BY created DESC")]
