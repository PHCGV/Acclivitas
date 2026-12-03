"""Build local Noto CJK subsets for the entire packaged curriculum, including guided writing."""
from pathlib import Path
import argparse
import hashlib
import json
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
resources = ROOT / 'kmp/shared/src/commonMain/composeResources'
parser = argparse.ArgumentParser()
parser.add_argument('--font-source', type=Path, required=True)
args = parser.parse_args()
manifest = json.loads((resources / 'files/curriculum/manifest.json').read_text())
records = []
with tempfile.TemporaryDirectory(prefix='acclivitas-kmp-fonts-') as temporary:
    for language, face in [('ja', 0), ('ko', 1)]:
        course = next(c for c in manifest['courses'] if c['language'] == language)
        inputs = [resources / 'files/curriculum' / course['foundationResource']]
        inputs += [resources / 'files/curriculum' / u['resource'] for u in course['units']]
        text = ''.join(p.read_text() for p in inputs)
        glyphs = ''.join(sorted(set(text)))
        chars = Path(temporary) / f'{language}.txt'
        chars.write_text(glyphs)
        target = resources / f'font/curriculum_{language}.otf'
        subprocess.run(['hb-subset', str(args.font_source), f'--face-index={face}', f'--text-file={chars}',
                        f'--output-file={target}'], check=True)
        records.append({'language': language, 'characters': len(glyphs), 'faceIndex': face,
                        'sourceSha256': hashlib.sha256(args.font_source.read_bytes()).hexdigest(),
                        'sha256': hashlib.sha256(target.read_bytes()).hexdigest()})
(resources / 'files/curriculum-fonts.json').write_text(json.dumps(records, indent=2) + '\n')
(resources / 'files/curriculum-fonts-OFL.txt').write_bytes(
    (ROOT / 'design/acclivitas/previews/tres-direcoes/assets/writing-fonts-OFL.txt').read_bytes())
print(json.dumps(records, indent=2))
