"""Additive local endpoints. Human approval never follows from a proposed answer."""
from typing import Literal
from pydantic import BaseModel,ConfigDict,Field,model_validator
from .training_store import TrainingStore
from .training_environment import environment
from .training_report import build_report,save_report

class Input(BaseModel):model_config=ConfigDict(extra='forbid')
class Target(Input):
    version:int=Field(ge=1)
    review_revision:int=Field(ge=1)
    expected_revision:int=Field(ge=0)
    text:str=Field(min_length=1,max_length=600)
    reviewer:str=Field(min_length=1,max_length=120)
    approved:bool
    origin:Literal['human','assisted']
class Dataset(Input):role:Literal['development','test']='development'
class Spec(Input):
    snapshot_id:str|None=None
    candidate:Literal['A','B']|None=None
    artifact_id:str|None=None
    role:Literal['validation','test']|None=None
class Job(Input):
    kind:Literal['smoke','train','evaluate']
    spec:Spec=Field(default_factory=Spec)
    @model_validator(mode='after')
    def required(self):
        s=self.spec
        if self.kind=='train' and (not s.snapshot_id or not s.candidate or s.artifact_id or s.role):raise ValueError('Treinamento exige retrato e candidato A/B.')
        if self.kind=='evaluate' and (not s.snapshot_id or not s.artifact_id or not s.role or s.candidate):raise ValueError('Avaliação exige retrato, adaptador e partição.')
        if self.kind=='smoke' and any(s.model_dump().values()):raise ValueError('Teste técnico usa configuração fixa.')
        return self
class Grade(Input):
    case_id:str
    evaluator:Literal['base','finetuned']
    expected_revision:int=Field(ge=0)
    verdict:Literal['adequada','inadequada']
    reviewer:str=Field(min_length=1,max_length=120)
class Selection(Input):evaluation_id:str
class Batch(Input):
    role:Literal['train']='train'
    records:list[dict]=Field(min_length=1,max_length=60)


def register(app,store,runner):
    training=TrainingStore(store);app.state.training=training
    @app.get('/api/training/environment')
    def env():return environment()
    @app.get('/api/training/campaign')
    def campaign():return training.campaign()
    @app.post('/api/training/campaign')
    def create(body:Input):return training.create_campaign()
    @app.get('/api/training/cases')
    def cases(role:Literal['train','validation','test']):return training.campaign_cases(role)
    @app.post('/api/training/batches')
    def batch(body:Batch):return training.add_batch(body.role,body.records)
    @app.post('/api/cases/{id}/training-targets')
    def target(id:str,body:Target):return training.save_target(id,**body.model_dump())
    @app.post('/api/training/datasets')
    def dataset(body:Dataset):return training.freeze_dataset(body.role)
    @app.get('/api/training/jobs')
    def jobs():return training.jobs()
    @app.post('/api/training/jobs')
    def start(body:Job):return runner.start_training(body.kind,body.spec.model_dump(exclude_none=True))
    @app.get('/api/training/jobs/{id}')
    def job(id:str):
        result=training.job(id);result.update(results=training.results(id),artifacts=training.artifacts(id))
        if result['kind']=='evaluate':result['evaluation']=build_report(training,id,intervals=False)
        return result
    @app.post('/api/training/jobs/{id}/resume')
    def resume(id:str,body:Input):
        previous=training.job(id);return runner.start_training(previous['kind'],previous['spec'],resume_id=id)
    @app.post('/api/training/jobs/{id}/cancel')
    def cancel(id:str):
        training.job(id);runner.cancel(id);return dict(message='Cancelamento solicitado; revisão permanece disponível.')
    @app.post('/api/training/jobs/{id}/grades')
    def grade(id:str,body:Grade):return training.save_grade(id,**body.model_dump())
    @app.post('/api/training/jobs/{id}/reports')
    def report(id:str):return save_report(training,id)
    @app.post('/api/training/selection')
    def select(body:Selection):return training.select_artifact(body.evaluation_id)
    @app.get('/api/training/artifacts')
    def artifacts():return training.artifacts()
