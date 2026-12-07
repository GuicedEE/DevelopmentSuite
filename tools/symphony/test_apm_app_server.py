import importlib.util
from pathlib import Path
import tempfile
import unittest


spec = importlib.util.spec_from_file_location("apm_app_server", Path(__file__).with_name("apm-app-server.py"))
app_server = importlib.util.module_from_spec(spec)
spec.loader.exec_module(app_server)


class WorkspaceSkillTest(unittest.TestCase):
    def test_uses_canonical_paths_when_apm_exposes_duplicate_names(self):
        with tempfile.TemporaryDirectory() as directory:
            workspace = Path(directory).resolve()
            discovered = []
            expected = []
            for name in app_server.SKILLS:
                canonical = workspace / ".agents" / "skills" / name / "SKILL.md"
                alias = canonical.parent.with_name("alias-" + name) / "SKILL.md"
                for path in (alias, canonical):
                    path.parent.mkdir(parents=True)
                    path.touch()
                    discovered.append({
                        "name": f"{name}:{name}", "enabled": True, "scope": "repo", "path": str(path),
                    })
                expected.append({"name": f"{name}:{name}", "path": str(canonical), "type": "skill"})

            reply = {"result": {"data": [{"cwd": str(workspace), "skills": discovered}]}}
            self.assertEqual(app_server.skill_inputs(workspace, reply), expected)

            discovered[1]["enabled"] = False
            with self.assertRaisesRegex(RuntimeError, "Expected one enabled repository skill"):
                app_server.skill_inputs(workspace, reply)
