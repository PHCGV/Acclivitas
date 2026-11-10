import base64
import hashlib
import json
import os
import subprocess
from pathlib import Path
import pytest
from acclivitas_bench.runner import BASELINE, ROOT, baseline_metadata
from acclivitas_bench.exports import report_html, report_csv
from acclivitas_bench.models import verify_import
from acclivitas_bench.store import Store
from test_store import example


def test_jvm_bridge_uses_current_core_for_contractions_negation_and_explicit_variants():
    assert baseline_metadata()["available"], "Run ./bench/setup.sh to build the JVM comparator"
    encode = lambda text: base64.b64encode(text.encode()).decode()
    def line(answer, accepted):
        return '\t'.join([encode('course:bench:test'), encode('I am fine, thank you.'), encode(answer), encode('TEXT'), ','.join(map(encode,accepted))])
    inputs=[line("I'm fine thank you",["I am fine, thank you."]),line("I'm not fine thank you",["I am fine, thank you."]),line("I'm fine thanks",["I am fine, thank you.","I'm fine, thanks."])]
    result=subprocess.run([str(BASELINE)],input='\n'.join(inputs)+'\n',text=True,capture_output=True,timeout=20,
        env=dict(os.environ,JAVA_HOME='/usr/lib/jvm/java-17-temurin-jdk'))
    assert result.returncode == 0
    assert result.stdout.splitlines()==['READY','true','false','true']


def test_seed_has_100_unique_drafts_and_published_evidence_for_20_external_references():
    cases=json.loads((ROOT/'bench/data/cases.json').read_text())
    assert len(cases)==len({c['id'] for c in cases})==100
    assert {t:sum(c['provenance']['type']==t for c in cases) for t in ['existing','authorial','tatoeba']}=={'existing':20,'authorial':40,'tatoeba':40}
    sources=json.loads((ROOT/'bench/data/tatoeba_sources.json').read_text())
    for s in sources:
        raw=s['source']['rawEvidence']
        canonical=json.dumps(raw,ensure_ascii=False,sort_keys=True,separators=(',',':')).encode()
        assert hashlib.sha256(canonical).hexdigest()==s['source']['evidenceSha256']
        assert raw['data']['license']=='CC BY 2.0 FR'
        assert raw['data']['text']==s['reference']
    assert len({s['source']['id'] for s in sources})==20


def test_import_rejects_wrong_hash_and_stores_verified_content_atomically(tmp_path,monkeypatch):
    from acclivitas_bench import models
    data=b'fixture-model';source=tmp_path/'source.litertlm';source.write_bytes(data)
    monkeypatch.setitem(models.LOCK,'size',len(data));monkeypatch.setitem(models.LOCK,'sha256',hashlib.sha256(data).hexdigest())
    result=verify_import(source,tmp_path/'data')
    assert Path(result['path']).read_bytes()==data
    source.write_bytes(b'x'*len(data))
    with pytest.raises(ValueError,match='SHA-256'):
        verify_import(source,tmp_path/'data')
    assert Path(result['path']).read_bytes()==data


def test_report_redacts_unreviewed_outputs_and_exports_escape_text(tmp_path):
    store=Store(tmp_path/'test.sqlite3');store.seed([example()])
    run=store.create_run(['AC-001'],['gemma'],{'model':{'sha256':'model-fingerprint'},'prompt_sha256':'prompt-fingerprint'})
    out={'parecer':'equivalente','explicacao_pt':'=1+1 <script>alert(1)</script>'}
    store.result(run['id'],'AC-001',1,'gemma','ok',out,1,raw='private prediction')
    public=store.run(run['id'],public=True)
    assert public['results'][0]['output'] is None and public['results'][0]['raw']==''
    first=store.create_report(run['id'])
    assert first['rows'][0]['predicted'] is None and first['rows'][0]['explanation'] is None
    store.review('AC-001',1,0,'equivalente','Mesma frase','Pessoa')
    second=store.create_report(run['id'])
    assert "<script>" not in report_html(second)
    assert "&lt;script&gt;" in report_html(second)
    assert "'=1+1" in report_csv(second)
    assert 'model-fingerprint' in report_csv(second) and 'comparable_count' in report_csv(second)
    assert store.report(first['id'])['rows'][0]['predicted'] is None
