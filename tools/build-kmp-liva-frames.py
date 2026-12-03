"""Extract composed frames from approved clips using ImageMagick; never modifies source assets."""
from pathlib import Path
import hashlib
import json
import subprocess
import tempfile
import bisect

ROOT = Path(__file__).resolve().parents[1]
catalog_path = ROOT / 'design/acclivitas/motion/catalog.json'
catalog = json.loads(catalog_path.read_text())
resources = ROOT / 'kmp/shared/src/commonMain/composeResources'
output = {'version': catalog['version'], 'fps': catalog['fps'], 'size': catalog['size'],
          'sourceCatalogSha256': hashlib.sha256(catalog_path.read_bytes()).hexdigest(), 'clips': []}


def frame_ends(webp):
    data = webp.read_bytes()
    offset, total, ends = 12, 0, []
    while offset + 8 <= len(data):
        kind, length = data[offset:offset+4], int.from_bytes(data[offset+4:offset+8], 'little')
        if kind == b'ANMF':
            total += int.from_bytes(data[offset+20:offset+23], 'little')
            ends.append(total)
        offset += 8 + length + (length % 2)
    return ends


for variant in ('2d', '3d'):
    assets = ROOT / 'design/acclivitas/previews/tres-direcoes/assets'
    if variant == '2d':
        assets /= '2d'
    for pose, spec in catalog['poses'].items():
        source = assets / f'{pose}.webp'
        ends = frame_ends(source)
        expected_ms = spec['frames'] * 1000 // catalog['fps']
        if not ends or ends[-1] != expected_ms:
            raise ValueError(f'{variant}/{pose}: source duration {ends[-1:]}, expected {expected_ms} ms')
        target = resources / f'files/liva/{variant}/{pose}'
        target.mkdir(parents=True, exist_ok=True)
        # Extract in a temporary directory and publish only after checking the entire clip.
        with tempfile.TemporaryDirectory(prefix='acclivitas-liva-') as temporary:
            subprocess.run(['magick', str(source), '-coalesce', '-strip', str(Path(temporary) / '%03d.png')], check=True)
            frames = sorted(Path(temporary).glob('*.png'))
            if len(frames) != len(ends):
                raise ValueError(f'{variant}/{pose}: decoded frame count differs from source')
            # WebP merges repeated hold frames. Restore the catalog timeline at 20 fps.
            for index in range(spec['frames']):
                source_index = bisect.bisect_right(ends, index * 1000 // catalog['fps'])
                (target / f'{index:03d}.png').write_bytes(frames[source_index].read_bytes())
        still = assets / f'{pose}-still.webp'
        (resources / f'drawable/liva_{variant}_{pose}.webp').write_bytes(still.read_bytes())
        output['clips'].append({'id': pose, 'variant': variant, 'frames': spec['frames'], 'loop': spec['loop'],
                                'durationMs': expected_ms, 'encodedFrames': len(ends),
                                'sourceSha256': hashlib.sha256(source.read_bytes()).hexdigest()})
(resources / 'files/liva/manifest.json').write_text(json.dumps(output, indent=2) + '\n')
print(f'{len(output["clips"])} clipes, {sum(c["frames"] for c in output["clips"])} quadros extraídos das fontes aprovadas.')
