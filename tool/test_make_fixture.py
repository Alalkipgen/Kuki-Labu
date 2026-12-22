"""Fixture corpus checks ignore shared vectors without ignoring corpus changes."""
import contextlib
import io
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

import make_fixture


class FixtureScopeTest(unittest.TestCase):
    def test_vectors_survive_regeneration_and_corpus_changes_are_detected(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp) / "fixtures"
            make_fixture.build(root)
            vector = root / "test-vectors" / "synthetic.json"
            vector.parent.mkdir()
            vector.write_text("{}\n", encoding="utf-8")
            with patch.object(make_fixture, "OUT", root), patch.object(make_fixture, "ROOT", Path(temp)), contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(io.StringIO()):
                with patch("sys.argv", ["make_fixture.py", "--check"]):
                    self.assertEqual(0, make_fixture.main())
                (root / "data" / "manifest.json").write_text("{}\n", encoding="utf-8")
                with patch("sys.argv", ["make_fixture.py", "--check"]):
                    self.assertEqual(1, make_fixture.main())
                with patch("sys.argv", ["make_fixture.py"]):
                    self.assertEqual(0, make_fixture.main())
                self.assertEqual("{}\n", vector.read_text(encoding="utf-8"))
                with patch("sys.argv", ["make_fixture.py", "--check"]):
                    self.assertEqual(0, make_fixture.main())


if __name__ == "__main__":
    unittest.main()
