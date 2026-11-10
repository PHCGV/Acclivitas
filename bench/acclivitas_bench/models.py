import hashlib
import json
import os
import shutil
import uuid
from pathlib import Path
from .domain import now

LOCK = json.loads((Path(__file__).resolve().parents[1]/"model.lock.json").read_text())


def verify_import(path, data_dir):
    path = Path(path)
    if path.stat().st_size != LOCK["size"]:
        raise ValueError("Tamanho diferente do arquivo Gemma definido para esta entrega.")
    h = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024*1024), b""):
            h.update(chunk)
    if h.hexdigest() != LOCK["sha256"]:
        raise ValueError("O SHA-256 não corresponde ao arquivo publicado. Confira o download.")
    dest = Path(data_dir)/"models"/(LOCK["sha256"]+".litertlm")
    dest.parent.mkdir(parents=True, exist_ok=True)
    if path.resolve() != dest.resolve():
        temporary = dest.with_suffix("."+uuid.uuid4().hex+".part")
        try:
            shutil.copyfile(path, temporary)
            os.replace(temporary, dest)
        finally:
            temporary.unlink(missing_ok=True)
    return dict(LOCK, path=str(dest.resolve()), imported_at=now(), provenance="hash matches published LFS metadata")
