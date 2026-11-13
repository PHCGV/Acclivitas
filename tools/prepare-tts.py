#!/usr/bin/env python3
"""Prepare pinned native runtimes and voices at build time; never runs in the app."""
import argparse
import hashlib
import json
import pathlib
import shutil
import tarfile
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parents[1]
WORK = ROOT / '.tooling/tts'


def download(item):
    path = WORK / 'downloads' / item.get('name', item['url'].rsplit('/', 1)[-1])
    path.parent.mkdir(parents=True, exist_ok=True)
    if not path.exists() or hashlib.sha256(path.read_bytes()).hexdigest() != item['sha256']:
        print('Downloading', path.name, flush=True)
        temp = path.with_suffix(path.suffix + '.partial')
        request = urllib.request.Request(item['url'], headers={'User-Agent': 'Acclivitas-TTS-build'})
        with urllib.request.urlopen(request, timeout=180) as source, temp.open('wb') as out:
            shutil.copyfileobj(source, out)
        if hashlib.sha256(temp.read_bytes()).hexdigest() != item['sha256']:
            temp.unlink()
            raise ValueError('Checksum mismatch: ' + path.name)
        temp.replace(path)
    return path


def extract(archive, target):
    target.mkdir(parents=True, exist_ok=True)
    with tarfile.open(archive) as bundle:
        # Reject traversal and external links; XCFrameworks use internal symlinks.
        for member in bundle.getmembers():
            destination = (target / member.name).resolve()
            if target.resolve() not in destination.parents and destination != target.resolve():
                raise ValueError('Unsafe archive path: ' + member.name)
            if member.issym() or member.islnk():
                link = (destination.parent / member.linkname if member.issym() else target / member.linkname).resolve()
                if target.resolve() not in link.parents:
                    raise ValueError('Unsafe archive link: ' + member.name)
            elif not member.isfile() and not member.isdir():
                raise ValueError('Unsupported archive entry: ' + member.name)
        bundle.extractall(target)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--platform', choices=['android', 'ios', 'macos', 'all'], default='all')
    args = parser.parse_args()
    lock = json.loads((ROOT / 'tts/models.lock.json').read_text())
    assets = WORK / 'assets'
    assets.mkdir(parents=True, exist_ok=True)
    catalog = []
    for voice in lock['voices']:
        archive = download(voice)
        target = assets / voice['directory']
        if not (target / voice['model']).is_file():
            extract(archive, assets)
        for required in [voice['model'], 'tokens.txt', 'espeak-ng-data/phontab']:
            if not (target / required).is_file():
                raise ValueError('Voice package incomplete: ' + str(target / required))
        catalog.append({k: voice[k] for k in ['language', 'locale', 'id', 'directory', 'model', 'speaker', 'sha256']})
    (assets / 'catalog.json').write_text(json.dumps(catalog, indent=2) + '\n')
    # Stage only selected voices. Stale downloads are never silently shipped.
    for staging in [WORK / 'android-assets/tts', ROOT / 'ios/LocalTTS/Sources/AcclivitasTTS/Resources/tts']:
        if staging.exists():
            shutil.rmtree(staging)
        staging.mkdir(parents=True)
        shutil.copy2(assets / 'catalog.json', staging / 'catalog.json')
        for voice in lock['voices']:
            shutil.copytree(assets / voice['directory'], staging / voice['directory'])
    platforms = lock['runtime'] if args.platform == 'all' else [args.platform]
    for platform in platforms:
        archive = download(lock['runtime'][platform])
        target = WORK / 'runtime' / platform
        target.mkdir(parents=True, exist_ok=True)
        if platform == 'android':
            shutil.copy2(archive, target / archive.name)
        else:
            extract(archive, target)
        if platform == 'ios':
            vendor = ROOT / 'ios/LocalTTS/Vendor'
            vendor.mkdir(parents=True, exist_ok=True)
            build = target / 'build-ios'
            for source in [build / 'sherpa-onnx.xcframework', build / 'ios-onnxruntime/onnxruntime.xcframework']:
                dest = vendor / source.name
                if dest.exists():
                    shutil.rmtree(dest)
                shutil.copytree(source, dest)
                module = 'SherpaOnnx' if source.name.startswith('sherpa') else 'OnnxRuntime'
                header = 'sherpa-onnx/c-api/c-api.h' if module == 'SherpaOnnx' else 'onnxruntime_c_api.h'
                # Static-library XCFrameworks need module maps for SwiftPM consumers.
                for headers in [dest / 'Headers', *dest.glob('*/Headers')]:
                    if not headers.is_dir():
                        continue
                    if not (headers / header).is_file():
                        raise ValueError('Native header missing: ' + str(headers / header))
                    (headers / 'module.modulemap').write_text('module ' + module + ' { header "' + header + '" export * }\n')
    print('TTS ready:', assets, flush=True)


if __name__ == '__main__':
    main()
