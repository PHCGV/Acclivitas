"""Additive training records and logical isolation of reserved families."""
import json
import uuid
from pathlib import Path
from collections import Counter,defaultdict
from .domain import Case,dumps,digest,model_input,now
from .store import Conflict
from .criteria import check_for
from .training_contract import POLICY,CONFIG,PROMPT_SPEC,campaign_families

CAMPAIGN='gemma-qlora-v1'


def init_schema(c):
    c.executescript('''
    CREATE TABLE IF NOT EXISTS training_campaigns(id TEXT PRIMARY KEY,payload TEXT NOT NULL);
    CREATE TABLE IF NOT EXISTS training_members(campaign_id TEXT,case_id TEXT,role TEXT NOT NULL,PRIMARY KEY(campaign_id,case_id));
    CREATE TABLE IF NOT EXISTS training_targets(case_id TEXT,version INTEGER,revision INTEGER,review_revision INTEGER,payload TEXT NOT NULL,PRIMARY KEY(case_id,version,revision));
    CREATE TABLE IF NOT EXISTS training_snapshots(id TEXT PRIMARY KEY,campaign_id TEXT,role TEXT,payload TEXT NOT NULL);
    CREATE TABLE IF NOT EXISTS training_jobs(id TEXT PRIMARY KEY,campaign_id TEXT,kind TEXT,status TEXT,created TEXT,payload TEXT NOT NULL,telemetry TEXT DEFAULT '{}',message TEXT DEFAULT '');
    CREATE TABLE IF NOT EXISTS training_artifacts(id TEXT PRIMARY KEY,job_id TEXT,payload TEXT NOT NULL);
    CREATE TABLE IF NOT EXISTS training_results(job_id TEXT,stage TEXT,case_id TEXT,evaluator TEXT,payload TEXT NOT NULL,PRIMARY KEY(job_id,stage,case_id,evaluator));
    CREATE TABLE IF NOT EXISTS training_grades(job_id TEXT,case_id TEXT,evaluator TEXT,revision INTEGER,payload TEXT NOT NULL,PRIMARY KEY(job_id,case_id,evaluator,revision));
    ''')


def reserved(c,id):
    return c.execute("SELECT 1 FROM training_members WHERE case_id=? AND role='test'",(id,)).fetchone() is not None


def guard_test_edit(c,id):
    for row in c.execute("SELECT payload FROM training_campaigns WHERE id IN (SELECT campaign_id FROM training_members WHERE case_id=? AND role='test')",(id,)):
        if json.loads(row[0]).get('test_opened'):
            raise Conflict('O teste reservado já foi aberto. Seu gabarito e alvo não podem ser alterados nesta campanha.')


def target_at(c,case,review):
    row=c.execute('SELECT payload FROM training_targets WHERE case_id=? ORDER BY version DESC,revision DESC LIMIT 1',(case['id'],)).fetchone()
    if not row:return None
    t=json.loads(row[0]);t['current']=bool(review and t['version']==case['version'] and t['review_revision']==review['revision'])
    return t


class TrainingStore:
    def __init__(self, store, campaign_id=CAMPAIGN):
        from .multilingual import CAMPAIGN_ID, CONFIG_V2, PROMPT_V2
        if campaign_id not in (CAMPAIGN, CAMPAIGN_ID):
            raise KeyError('Campanha desconhecida.')
        self.store = store
        self.campaign_id = campaign_id
        self.multilingual = campaign_id == CAMPAIGN_ID
        self.config = CONFIG_V2 if self.multilingual else CONFIG
        self.prompt = PROMPT_V2 if self.multilingual else PROMPT_SPEC

    def _campaign(self,c):
        row=c.execute('SELECT payload FROM training_campaigns WHERE id=?',(self.campaign_id,)).fetchone()
        if not row:raise ValueError('Crie primeiro a campanha QLoRA.')
        return json.loads(row[0])

    def _update_campaign(self,c,value):
        c.execute('UPDATE training_campaigns SET payload=? WHERE id=?',(dumps(value),self.campaign_id))

    def create_campaign(self,records=None):
        if records is None:
            records=json.loads(Path(__file__).resolve().parents[1].joinpath('data/spanish_qlora_candidates.json' if self.multilingual else 'data/qlora_candidates.json').read_text())
            if self.multilingual:
                records += json.loads(Path(__file__).resolve().parents[1].joinpath('data/paws_x_es_candidates.json').read_text())
        with self.store.db() as c:
            c.execute('BEGIN IMMEDIATE')
            if c.execute('SELECT 1 FROM training_campaigns WHERE id=?',(self.campaign_id,)).fetchone():return self._public_campaign(c)
            c.execute('INSERT INTO training_campaigns VALUES (?,?)',(self.campaign_id,dumps(dict(id=self.campaign_id,created=now(),test_opened=False,selected_artifact=None,policy=POLICY,config=self.config))))
            if self.multilingual:
                previous = c.execute('SELECT payload FROM training_campaigns WHERE id=?', (CAMPAIGN,)).fetchone()
                if not previous:
                    raise ValueError('Inicialize primeiro a campanha de inglês.')
                opened = json.loads(previous[0])['test_opened']
                for member in c.execute('SELECT case_id,role FROM training_members WHERE campaign_id=?', (CAMPAIGN,)).fetchall():
                    if not opened or member[1] != 'test':
                        c.execute('INSERT INTO training_members VALUES (?,?,?)', (self.campaign_id, *member))
            else:
                for row in c.execute('SELECT DISTINCT id FROM cases WHERE id<=?', ('AC-124',)).fetchall():
                    c.execute('INSERT INTO training_members VALUES (?,?,?)', (self.campaign_id,row[0],'train'))
            self._insert_cases(c,records)
            return self._public_campaign(c)

    def _insert_cases(self,c,records,role=None):
        ids=set()
        for data in records:
            value=Case.model_validate(data).model_dump();id=value['id'];p=value['provenance'];r=role or p.get('training_role')
            if id in ids or c.execute('SELECT 1 FROM cases WHERE id=?',(id,)).fetchone():raise Conflict('ID de candidato já existe: '+id)
            if p.get('evaluation_only') or p.get('dataset') == 'openlanguagedata/flores_plus':
                raise ValueError('FLORES+ pertence à avaliação externa e fica fora da campanha.')
            if r not in ('train','validation','test','calibration','ambiguity') or not p.get('template_id') or not p.get('source_base_id'):
                raise ValueError('Novo candidato precisa de partição, template_id e source_base_id.')
            ids.add(id)
            c.execute('INSERT INTO cases VALUES (?,1,?,0,?)',(id,dumps(value),now()))
            c.execute('INSERT INTO training_members VALUES (?,?,?)',(self.campaign_id,id,r))

    def add_batch(self,role,records):
        if self.multilingual and any(r.get("provenance",{}).get("language","en") not in ("en","es") for r in records):
            raise ValueError("Use en ou es nesta campanha.")
        if not 1<=len(records)<=60:raise ValueError('Envie de 1 a 60 candidatos por lote.')
        with self.store.db() as c:
            c.execute('BEGIN IMMEDIATE');campaign=self._campaign(c)
            if campaign['test_opened']:raise Conflict('Teste já aberto; esta campanha não pode receber novos dados.')
            if not self.multilingual and role=='train' and c.execute("SELECT COUNT(*) FROM training_members WHERE campaign_id=? AND role='train'",(self.campaign_id,)).fetchone()[0]+len(records)>304:raise ValueError('Limite de duas ampliações de 60 casos de treinamento atingido.')
            if self.multilingual:
                records = [dict(record, provenance=dict(record.get('provenance', {}), training_role=role))
                           for record in records]
            self._insert_cases(c,records,role)
        return self.campaign()

    def campaign_cases(self,role):
        with self.store.db() as c:
            self._campaign(c)
            return [self.store.public_case(c,self.store.latest(c,row[0])) for row in c.execute('SELECT case_id FROM training_members WHERE campaign_id=? AND role=? ORDER BY case_id',(self.campaign_id,role)).fetchall()]

    def save_target(self,id,version,review_revision,expected_revision,text,reviewer,approved,origin):
        if not text.strip() or len(text)>600 or len(text.split())>40 or not reviewer.strip() or origin not in ('human','assisted'):
            raise ValueError('Informe uma explicação específica de até 40 palavras, revisor e origem.')
        with self.store.db() as c:
            c.execute('BEGIN IMMEDIATE');guard_test_edit(c,id)
            case=self.store.latest(c,id);review=self.store.review_at(c,id,version)
            if not review:raise ValueError('Salve primeiro seu parecer humano para esta versão.')
            if case['version']!=version or review['revision']!=review_revision:raise Conflict('O caso ou parecer mudou; atualize o alvo.')
            seq=c.execute('SELECT COALESCE(MAX(revision),0) FROM training_targets WHERE case_id=? AND version=?',(id,version)).fetchone()[0]
            if seq!=expected_revision:raise Conflict('O alvo foi alterado em outra aba.')
            target=dict(case_id=id,version=version,review_revision=review_revision,revision=seq+1,
                        explicacao_pt=text.strip(),reviewer=reviewer.strip(),approved=approved,origin=origin,created=now())
            c.execute('INSERT INTO training_targets VALUES (?,?,?,?,?)',(id,version,seq+1,review_revision,dumps(target)))
            return dict(target,current=True)

    def _inventory(self,c):
        members=c.execute('SELECT case_id,role FROM training_members WHERE campaign_id=? ORDER BY case_id',(self.campaign_id,)).fetchall()
        cases=[self.store.latest(c,row[0]) for row in members];groups=campaign_families([v for v in cases if not v['discarded']])
        role_map={r[0]:r[1] for r in members};family_roles=defaultdict(set);rows=[]
        for case in cases:
            id=case['id'];role=role_map[id];family=groups.get(id,id)
            if not case['discarded']:family_roles[family].add(role)
            review=self.store.review_at(c,id,case['version']);target=target_at(c,case,review)
            reason=('discarded' if case['discarded'] else 'unreviewed' if not review else 'criteria_pending' if check_for(dict(case,review=review))
                    else 'unsupported_label' if review['verdict'] not in ('equivalente','parcial','diferente') else 'target_missing' if not target
                    else 'target_stale' if not target['current'] else 'target_unapproved' if not target['approved'] else None)
            rows.append(dict(case=case,role=role,family_id=family,review=review,target=target,reason=reason))
        conflicts=[dict(family_id=k,roles=sorted(v)) for k,v in family_roles.items() if len(v)>1]
        return rows,conflicts

    def _public_campaign(self,c):
        campaign=self._campaign(c);rows,conflicts=self._inventory(c);roles={}
        if self.multilingual:
            from .multilingual import OFFICIAL_CORRECTION_STRATEGY
            campaign['correction_strategy'] = OFFICIAL_CORRECTION_STRATEGY
        for role in ('train','validation','test'):
            selected=[r for r in rows if r['role']==role];eligible=[r for r in selected if not r['reason']]
            roles[role]=dict(count=len(selected),reviewed=sum(bool(r['review']) for r in selected),eligible=len(eligible),
                families=len({r['family_id'] for r in eligible}),labels=dict(Counter(r['review']['verdict'] for r in eligible)),
                exclusions=dict(Counter(r['reason'] for r in selected if r['reason'])))
        campaign.update(roles=roles,family_conflicts=conflicts)
        campaign['snapshots']=[dict(id=r[0],role=r[1],created=json.loads(r[2])['created']) for r in c.execute('SELECT id,role,payload FROM training_snapshots WHERE campaign_id=?',(self.campaign_id,))]
        return campaign

    def campaign(self):
        with self.store.db() as c:
            if not c.execute('SELECT 1 FROM training_campaigns WHERE id=?',(self.campaign_id,)).fetchone():return None
            return self._public_campaign(c)

    def freeze_dataset(self,role='development'):
        if role not in ('development','test'):raise ValueError('Partição inválida.')
        with self.store.db() as c:
            c.execute('BEGIN IMMEDIATE');campaign=self._campaign(c)
            if campaign['test_opened']:raise Conflict('O teste já foi aberto; não crie outro retrato nesta campanha.')
            rows,conflicts=self._inventory(c)
            if conflicts:raise ValueError('Uma família cruza partições: '+dumps(conflicts))
            selected={}
            for partition in (('train','validation') if role=='development' else ('test',)):
                candidates=[r for r in rows if r['role']==partition and not r['reason']]
                labels=Counter(r['review']['verdict'] for r in candidates);families={r['family_id'] for r in candidates}
                expected=POLICY['test_cases'] if partition=='test' else POLICY['validation_cases']
                expected_families=POLICY['test_families'] if partition=='test' else POLICY['validation_families']
                if partition=='train':
                    ready=len(candidates)>=POLICY['minimum_train'] and len(labels)==3
                else:ready=len(candidates)==expected and len(families)>=expected_families and all(labels[l]==expected//3 for l in ('equivalente','parcial','diferente'))
                if not ready and not self.multilingual:raise ValueError(f'Base insuficiente em {partition}: {len(candidates)} elegíveis, {len(families)} famílias; parecer e explicação aprovada são obrigatórios.')
                selected[partition]=[dict(model_input(r['case']),id=r['case']['id'],version=r['case']['version'],family_id=r['family_id'],category=r['case']['category'],
                    target=dict(parecer=r['review']['verdict'],explicacao_pt=r['target']['explicacao_pt']),review=r['review'],training_target=r['target']) for r in candidates]
            if self.multilingual:
                from .multilingual import input_v2, language
                for partition in selected:
                    pool = [r for r in rows if r['role'] == partition and not r['reason']]
                    selected[partition] = []
                    for lang in ('en', 'es'):
                        candidates = [r for r in pool if language(r['case']) == lang]
                        if partition != 'train':
                            quota = 60 if partition == 'test' else 20
                            chosen = []
                            covered = set()
                            for label in ('equivalente', 'parcial', 'diferente'):
                                options = [v for v in candidates if v['review']['verdict'] == label]
                                options.sort(key=lambda v: v['family_id'] in covered)
                                chosen.extend(options[:quota])
                                covered.update(v['family_id'] for v in options[:quota])
                            candidates = chosen
                            ready = len(candidates) == 3 * quota and len({r['family_id'] for r in candidates}) >= quota
                        else:
                            ready = len(candidates) >= POLICY['minimum_train'] and len({r['review']['verdict'] for r in candidates}) == 3
                        if not ready:
                            raise ValueError(f'Base insuficiente em {lang}/{partition}: {len(candidates)} elegíveis.')
                        for r in candidates:
                            case = r['case']
                            selected[partition].append(dict(input_v2(case), id=case['id'], version=case['version'],
                                family_id=r['family_id'], category=case['category'], review=r['review'], training_target=r['target'],
                                target=dict(parecer=r['review']['verdict'], explicacao_pt=r['target']['explicacao_pt'])))
            content=dict(role=role,cases=selected,policy=POLICY,config=self.config,prompt=self.prompt,
                         exclusions=[dict(case_id=r['case']['id'],version=r['case']['version'],reason=r['reason']) for r in rows if r['reason'] and (r['role']=='test')==(role=='test')])
            sha=digest(content)
            for row in c.execute('SELECT id,payload FROM training_snapshots WHERE campaign_id=? AND role=?',(self.campaign_id,role)):
                if json.loads(row[1])['sha256']==sha:return self.public_snapshot(json.loads(row[1]))
            snapshot=dict(content,id=uuid.uuid4().hex,campaign_id=self.campaign_id,created=now(),sha256=sha)
            c.execute('INSERT INTO training_snapshots VALUES (?,?,?,?)',(snapshot['id'],self.campaign_id,role,dumps(snapshot)))
            if role=='test':campaign['sealed_test_id']=snapshot['id'];self._update_campaign(c,campaign)
            return self.public_snapshot(snapshot)

    @staticmethod
    def public_snapshot(snapshot):
        return {k:v for k,v in dict(snapshot,counts={k:len(v) for k,v in snapshot['cases'].items()}).items() if k!='cases'}

    def snapshot(self,id,allow_test=False,connection=None):
        if connection is None:
            with self.store.db() as c:return self.snapshot(id,allow_test,connection=c)
        row=connection.execute('SELECT payload FROM training_snapshots WHERE id=?',(id,)).fetchone()
        if not row:raise KeyError('Retrato de treinamento não encontrado.')
        value=json.loads(row[0])
        if value['campaign_id'] != self.campaign_id:raise ValueError('Retrato de outra campanha.')
        if value['role']=='test' and not allow_test:raise ValueError('Retrato reservado não pode entrar no treinamento.')
        return value

    def create_job(self,kind,spec):
        if kind not in ('smoke','train','evaluate'):raise ValueError('Tipo de processamento inválido.')
        with self.store.db() as c:
            c.execute('BEGIN IMMEDIATE');campaign=self._campaign(c)
            if c.execute("SELECT 1 FROM runs WHERE status='running'").fetchone() or c.execute("SELECT 1 FROM training_jobs WHERE status='running'").fetchone():raise Conflict('Já existe um processamento em andamento.')
            if kind=='train':
                if campaign['test_opened']:raise Conflict('Teste aberto; novos ajustes nesta campanha estão bloqueados.')
                dataset=self.snapshot(spec['snapshot_id'],connection=c)
                if dataset['role']!='development' or spec['candidate'] not in self.config['candidates']:raise ValueError('Configuração de treinamento inválida.')
                previous=[json.loads(r[0]) for r in c.execute("SELECT payload FROM training_jobs WHERE kind='train' AND campaign_id=?", (self.campaign_id,))]
                cycles={r['spec']['snapshot_id'] for r in previous}
                if spec['snapshot_id'] not in cycles and len(cycles)>=POLICY['max_cycles']:raise ValueError('Limite de três ciclos atingido; não haverá busca indefinida.')
                if any(r['spec']['snapshot_id']==spec['snapshot_id'] and r['spec']['candidate']==spec['candidate'] for r in previous):raise Conflict('Esta configuração já foi iniciada para o retrato; consulte seu registro e os checkpoints preservados.')
            if kind=='evaluate':
                if campaign['test_opened'] and (not self.multilingual or spec['role']!='test'):
                    raise Conflict('O teste já foi aberto; somente os artefatos previamente fixados podem executar o teste.')
                artifact_row=c.execute('SELECT job_id,payload FROM training_artifacts WHERE id=?',(spec['artifact_id'],)).fetchone()
                if not artifact_row:raise ValueError('Adaptador não registrado.')
                if c.execute('SELECT status FROM training_jobs WHERE id=?',(artifact_row[0],)).fetchone()[0]!='completed':raise ValueError('Aguarde o término do treinamento.')
                artifact=json.loads(artifact_row[1]);dataset=self.snapshot(spec['snapshot_id'],allow_test=spec['role']=='test',connection=c)
                expected_role='test' if spec['role']=='test' else 'development'
                if dataset['role']!=expected_role:raise ValueError('Retrato não corresponde à partição solicitada.')
                if spec['role']=='validation' and artifact['snapshot_id']!=dataset['id']:raise ValueError('A validação deve usar o retrato do treinamento desse adaptador.')
                if spec['role']=='test':
                    if artifact['id'] not in campaign.get('selected_artifacts',[campaign.get('selected_artifact')]) or campaign.get('sealed_test_id')!=dataset['id']:raise ValueError('Congele primeiro o artefato aprovado na validação e o teste reservado.')
                    proof=c.execute('SELECT payload FROM reports WHERE id=?',(campaign.get('selection_report_id'),)).fetchone()
                    if not proof or digest(json.loads(proof[0]))!=campaign.get('selection_report_sha256') or not json.loads(proof[0]).get('gate',{}).get('approved'):raise ValueError('Seleção precisa de relatório imutável aprovado na validação.')
                    if self.multilingual:
                        approved_exports = campaign.get('android_validation_exports', {})
                        if any(id not in approved_exports for id in campaign['selected_artifacts']):
                            raise ValueError('Registre a validação Android de todos os pacotes selecionados antes de abrir o teste.')
                        previous_tests=[json.loads(r[0])['spec'] for r in c.execute(
                            "SELECT payload FROM training_jobs WHERE campaign_id=? AND kind='evaluate'", (self.campaign_id,))]
                        if any(v['role']=='test' and v['artifact_id']==artifact['id'] for v in previous_tests):
                            raise Conflict('Este artefato já abriu o teste. Retome a execução existente.')
                    if self.multilingual:
                        old = c.execute('SELECT payload FROM training_campaigns WHERE id=?',(CAMPAIGN,)).fetchone()
                        if old and json.loads(old[0])['test_opened'] and any(
                            language_case['id'] < 'AC-425' for language_case in dataset['cases']['test']):
                            raise Conflict('O teste inglês anterior foi aberto. Prepare uma nova coorte em outra campanha.')
                    test_ids = {v['id'] for v in dataset['cases']['test']}
                    for other in c.execute('SELECT id,payload FROM training_campaigns WHERE id<>?',(self.campaign_id,)):
                        other_data = json.loads(other[1])
                        if not other_data['test_opened']:
                            continue
                        other_snapshot = c.execute('SELECT payload FROM training_snapshots WHERE id=?',(other_data.get('sealed_test_id'),)).fetchone()
                        if other_snapshot and test_ids.intersection(v['id'] for v in json.loads(other_snapshot[0])['cases']['test']):
                            raise Conflict('Uma campanha anterior já utilizou parte deste teste reservado.')
                    inventory={r['case']['id']:r for r in self._inventory(c)[0]}
                    for case in dataset['cases']['test']:
                        current=inventory[case['id']]
                        if current['reason'] or current['case']['version']!=case['version'] or current['review']!=case['review'] or current['target']['revision']!=case['training_target']['revision']:
                            raise Conflict('O teste mudou após o selo; gere um retrato atualizado antes de abri-lo.')
                    campaign.update(test_opened=True,test_opened_at=now());self._update_campaign(c,campaign)
            id=uuid.uuid4().hex;value=dict(id=id,campaign_id=self.campaign_id,kind=kind,created=now(),spec=spec,config=self.config,prompt=self.prompt)
            c.execute('INSERT INTO training_jobs(id,campaign_id,kind,status,created,payload) VALUES (?,?,?,\'running\',?,?)',(id,self.campaign_id,kind,value['created'],dumps(value)))
            return dict(value,status='running',telemetry={},message='')

    def job(self,id):
        with self.store.db() as c:
            row=c.execute('SELECT * FROM training_jobs WHERE id=?',(id,)).fetchone()
            if not row or row['campaign_id'] != self.campaign_id:raise KeyError('Execução de treinamento não encontrada.')
            return dict(json.loads(row['payload']),status=row['status'],telemetry=json.loads(row['telemetry']),message=row['message'])

    def resume_job(self,id):
        with self.store.db() as c:
            c.execute('BEGIN IMMEDIATE')
            if c.execute("SELECT 1 FROM runs WHERE status='running'").fetchone() or c.execute("SELECT 1 FROM training_jobs WHERE status='running'").fetchone():raise Conflict('Já existe um processamento em andamento.')
            row=c.execute('SELECT status,telemetry,message FROM training_jobs WHERE id=?',(id,)).fetchone()
            if not row or not c.execute('SELECT 1 FROM training_jobs WHERE id=? AND campaign_id=?',(id,self.campaign_id)).fetchone():raise KeyError('Execução não encontrada.')
            if row[0] not in ('interrupted','cancelled','timeout','memory_error','runtime_error'):raise ValueError('Somente uma execução interrompida ou com falha técnica pode ser retomada.')
            telemetry=json.loads(row[1]);telemetry.setdefault('attempts',[]).append(dict(resumed=now(),previous_status=row[0],previous_message=row[2],resources={k:telemetry.get(k) for k in ('rss_peak_mib','vram_peak_mib','gpu_process_peak_mib','elapsed_s')}))
            c.execute("UPDATE training_jobs SET status='running',message='',telemetry=? WHERE id=?",(dumps(telemetry),id))
        return self.job(id)

    def jobs(self):
        with self.store.db() as c:return [dict(id=r[0],kind=r[1],status=r[2],created=r[3],message=r[4]) for r in c.execute('SELECT id,kind,status,created,message FROM training_jobs WHERE campaign_id=? ORDER BY created DESC',(self.campaign_id,))]

    def finish_job(self,id,status,message=''):
        with self.store.db() as c:c.execute("UPDATE training_jobs SET status=?,message=? WHERE id=? AND status='running'",(status,message,id))

    def telemetry(self,id,value):
        with self.store.db() as c:c.execute('UPDATE training_jobs SET telemetry=? WHERE id=?',(dumps(value),id))

    def result(self,id,stage,case_id,evaluator,value):
        with self.store.db() as c:
            if not c.execute("SELECT 1 FROM training_jobs WHERE id=? AND status='running'",(id,)).fetchone():return
            c.execute('INSERT OR IGNORE INTO training_results VALUES (?,?,?,?,?)',(id,stage,case_id,evaluator,dumps(value)))

    def results(self,id,stage=None):
        with self.store.db() as c:return [dict(json.loads(r[3]),stage=r[0],case_id=r[1],evaluator=r[2]) for r in c.execute('SELECT stage,case_id,evaluator,payload FROM training_results WHERE job_id=? AND (? IS NULL OR stage=?) ORDER BY case_id,evaluator',(id,stage,stage))]

    def artifact(self,id):
        with self.store.db() as c:
            row=c.execute('SELECT payload FROM training_artifacts WHERE id=?',(id,)).fetchone()
            if not row:raise KeyError('Adaptador não encontrado.')
            return json.loads(row[0])

    def artifacts(self,job_id=None):
        with self.store.db() as c:return [json.loads(r[0]) for r in c.execute('SELECT payload FROM training_artifacts WHERE (? IS NULL OR job_id=?)',(job_id,job_id))]

    def save_artifact(self,job_id,value):
        with self.store.db() as c:c.execute('INSERT OR IGNORE INTO training_artifacts VALUES (?,?,?)',(value['id'],job_id,dumps(value)))

    def save_grade(self,id,case_id,evaluator,expected_revision,verdict,reviewer):
        if evaluator not in ('base','finetuned') or verdict not in ('adequada','inadequada') or not reviewer.strip():raise ValueError('Informe a avaliação humana da explicação da LLM e o revisor.')
        with self.store.db() as c:
            c.execute('BEGIN IMMEDIATE')
            row=c.execute('SELECT payload FROM training_results WHERE job_id=? AND case_id=? AND evaluator=?',(id,case_id,evaluator)).fetchone()
            if not row or json.loads(row[0])['status']!='ok':raise ValueError('Aguarde uma saída válida para avaliar sua explicação.')
            seq=c.execute('SELECT COALESCE(MAX(revision),0) FROM training_grades WHERE job_id=? AND case_id=? AND evaluator=?',(id,case_id,evaluator)).fetchone()[0]
            if seq!=expected_revision:raise Conflict('A explicação foi avaliada em outra aba.')
            value=dict(verdict=verdict,reviewer=reviewer.strip(),revision=seq+1,created=now())
            c.execute('INSERT INTO training_grades VALUES (?,?,?,?,?)',(id,case_id,evaluator,seq+1,dumps(value)));return value

    def grades(self,id):
        with self.store.db() as c:
            rows=c.execute('SELECT case_id,evaluator,payload FROM training_grades WHERE job_id=? ORDER BY revision',(id,)).fetchall()
            return {(r[0],r[1]):json.loads(r[2]) for r in rows}

    def select_artifact(self,evaluation_id):
        if self.multilingual:
            return self.select_multilingual(evaluation_id)
        from .training_report import build_report
        report=build_report(self,evaluation_id,intervals=False)
        job=self.job(evaluation_id)
        if job['kind']!='evaluate' or job['spec']['role']!='validation' or job['status']!='completed':raise ValueError('Selecione uma avaliação de validação concluída.')
        if not report['gate']['approved']:raise ValueError('A classificação e as explicações da validação ainda não atendem aos critérios.')
        dataset_id=job['spec']['snapshot_id'];artifact=self.artifact(job['spec']['artifact_id'])
        with self.store.db() as c:
            c.execute('BEGIN IMMEDIATE');campaign=self._campaign(c)
            if campaign['test_opened']:raise Conflict('Artefato não pode mudar depois de abrir o teste.')
            completed=[json.loads(r[0]) for r in c.execute("SELECT payload FROM training_jobs WHERE kind='train' AND status='completed'")]
            if {v['spec']['candidate'] for v in completed if v['spec']['snapshot_id']==dataset_id}!=set(self.config['candidates']):raise ValueError('Conclua a comparação das configurações A e B no mesmo retrato.')
            options=[json.loads(r[0]) for r in c.execute('SELECT payload FROM training_artifacts')]
            completed_ids={v['id'] for v in completed}
            artifact_jobs={r[0]:r[1] for r in c.execute('SELECT id,job_id FROM training_artifacts')}
            options=[a for a in options if artifact_jobs[a['id']] in completed_ids and a['snapshot_id']==dataset_id and a['validation_gate']['classification_passed']]
            if not options:raise ValueError('Nenhum checkpoint atende às proteções da validação.')
            options.sort(key=lambda a:(-a['validation_gate']['accuracy'],-a['macro_f1'],a['epoch'],a['candidate']))
            if options[0]['id']!=artifact['id']:raise ValueError('O checkpoint mais bem classificado na validação é '+options[0]['id']+'.')
            c.execute('INSERT INTO reports VALUES (?,?,?)',(report['id'],report['created'],dumps(report)))
            campaign.update(selection_report_id=report['id'],selection_report_sha256=digest(report),selected_artifact=artifact['id'],selection_evaluation=evaluation_id,selected_at=now(),selected_snapshot=dataset_id)
            self._update_campaign(c,campaign)
        return self.campaign()

    def select_multilingual(self, evaluation_id):
        from .training_report import build_report
        requested = self.job(evaluation_id)
        if requested['kind'] != 'evaluate' or requested['spec']['role'] != 'validation':
            raise ValueError('Escolha uma avaliação de validação.')
        snapshot_id = requested['spec']['snapshot_id']
        finished = [self.job(row['id']) for row in self.jobs() if row['status'] == 'completed']
        trained = {j['spec']['candidate'] for j in finished if j['kind'] == 'train' and j['spec']['snapshot_id'] == snapshot_id}
        if trained != set(self.config['candidates']):
            raise ValueError('Conclua os três ajustes no mesmo retrato.')
        best = {}
        for job in finished:
            if job['kind'] != 'evaluate' or job['spec']['role'] != 'validation' or job['spec']['snapshot_id'] != snapshot_id:
                continue
            report = build_report(self, job['id'], intervals=False)
            if not report['gate']['approved']:
                continue
            artifact = report['manifest']['artifact']
            score = (report['gate']['accuracy'], report['summary']['finetuned']['macro_f1'], -artifact['epoch'])
            candidate = artifact['candidate']
            if candidate not in best or score > best[candidate][0]:
                best[candidate] = (score, report)
        strategies = []
        if 'joint' in best:
            strategies.append([best['joint'][1]])
        if {'en', 'es'} <= best.keys():
            strategies.append([best['en'][1], best['es'][1]])
        if not strategies:
            raise ValueError('Nenhuma estratégia aprovada nos dois idiomas.')
        def rank(reports):
            metrics = [v['summary']['finetuned'] for report in reports for v in report['by_language'].values()]
            return (min(m['cohort_accuracy'] for m in metrics),
                    sum(m['macro_f1'] for m in metrics) / len(metrics), len(reports) == 1)
        chosen = max(strategies, key=rank)
        ids = [r['manifest']['artifact']['id'] for r in chosen]
        with self.store.db() as c:
            c.execute('BEGIN IMMEDIATE')
            campaign = self._campaign(c)
            if campaign['test_opened']:
                raise Conflict('A seleção está fixada desde a abertura do teste.')
            for report in chosen:
                c.execute('INSERT INTO reports VALUES (?,?,?)', (report['id'], report['created'], dumps(report)))
            proof = chosen[0]
            campaign.update(android_validation_exports={}, selected_artifacts=ids, selected_artifact=ids[0], selected_snapshot=snapshot_id,
                            selection_report_id=proof['id'], selection_report_sha256=digest(proof),
                            selection_reports=[r['id'] for r in chosen], selected_at=now())
            self._update_campaign(c, campaign)
        return self.campaign()
