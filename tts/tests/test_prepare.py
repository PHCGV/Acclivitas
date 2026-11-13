import importlib.util
import io
import pathlib
import tarfile
import tempfile
import unittest

script = pathlib.Path(__file__).resolve().parents[2] / 'tools/prepare-tts.py'
spec = importlib.util.spec_from_file_location('prepare_tts', script)
prepare = importlib.util.module_from_spec(spec)
spec.loader.exec_module(prepare)


class ArchiveTests(unittest.TestCase):
    def archive(self, root, name, link=None):
        path = root / 'fixture.tar.bz2'
        with tarfile.open(path, 'w:bz2') as bundle:
            member = tarfile.TarInfo(name)
            if link is not None:
                member.type = tarfile.SYMTYPE
                member.linkname = link
                bundle.addfile(member)
            else:
                member.size = 3
                bundle.addfile(member, io.BytesIO(b'tts'))
        return path

    def test_regular_asset_is_extracted(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = pathlib.Path(temporary)
            prepare.extract(self.archive(root, 'voice/tokens.txt'), root / 'output')
            self.assertEqual((root / 'output/voice/tokens.txt').read_bytes(), b'tts')

    def test_traversal_is_rejected(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = pathlib.Path(temporary)
            with self.assertRaises(ValueError):
                prepare.extract(self.archive(root, '../escape'), root / 'output')
            self.assertFalse((root / 'escape').exists())

    def test_external_symlink_is_rejected(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = pathlib.Path(temporary)
            with self.assertRaises(ValueError):
                prepare.extract(self.archive(root, 'voice/link', '../../../escape'), root / 'output')

    def test_internal_framework_symlink_is_supported(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = pathlib.Path(temporary)
            prepare.extract(self.archive(root, 'framework/current', 'versioned'), root / 'output')
            self.assertTrue((root / 'output/framework/current').is_symlink())


if __name__ == '__main__':
    unittest.main()
