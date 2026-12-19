import importlib.util
import json
from pathlib import Path
import unittest
from unittest.mock import patch

script = Path(__file__).resolve().parents[1] / 'tools/guiced-website-release.py'
spec = importlib.util.spec_from_file_location('release', script)
release = importlib.util.module_from_spec(spec)
spec.loader.exec_module(release)


class ReleaseChecks(unittest.TestCase):
    @patch.object(release, 'urlopen')
    @patch.object(release, 'run')
    def test_missing_metadata_requires_matching_directory(self, run, urlopen):
        def save_report(*args, **kwargs):
            artifact = dict(error='HTTP Error 404: Not Found', currentArtifactVersion='2.0',
                            url='https://repo.maven.apache.org/maven2/example/maven-metadata.xml')
            report = dict(coordinateCount=1, rows=[dict(artifacts=[artifact])],
                          unresolvedUsages=[], scanErrors=[])
            (args[-1] / 'audit.json').write_text(json.dumps(report))

        run.side_effect = save_report
        response = urlopen.return_value.__enter__.return_value
        with release.tempfile.TemporaryDirectory() as root, patch.object(release, 'ROOT', Path(root)):
            response.read.return_value = b'<a href="2.0/">'
            release.audit()
            for listing in (b'', b'<a href="2.1/">', b'<a href="2.0/"><a href="2.1/">'):
                response.read.return_value = listing
                with self.assertRaises(SystemExit):
                    release.audit()

    @patch('sys.argv', ['release', '--tag', 'candidate'])
    @patch.object(release, 'run')
    @patch.object(release, 'verify')
    @patch.object(release, 'build')
    @patch.object(release, 'audit')
    def test_failures_prevent_tagging(self, audit, build, verify, run):
        for stage in (audit, build, verify):
            stage.side_effect = RuntimeError('blocked')
            with self.assertRaises(RuntimeError):
                release.main()
            stage.side_effect = None
            self.assertFalse(any(c.args[:2] == ('docker', 'tag') for c in run.call_args_list))
        release.main()
        run.assert_any_call('docker', 'tag', build.call_args.args[0], 'candidate')

    @patch.object(release, 'urlopen')
    @patch.object(release, 'run', return_value='localhost:1234')
    def test_all_website_checks_are_invoked(self, run, urlopen):
        release.verify('test-image', release.SITE)
        invoked = [c.args[1] for c in run.call_args_list if isinstance(c.args[1], Path)]
        expected = [p for p in (release.SITE / 'tools').glob('verify-*') if p.suffix in ('.py', '.cjs')]
        self.assertCountEqual(invoked, expected)
        run.assert_any_call(release.sys.executable, (release.SITE / 'tools') / 'verify-site-discovery.py',
                            '--image', 'test-image', cwd=release.SITE)

    @patch.object(release, 'run', side_effect=RuntimeError('stop before Maven'))
    def test_maven_refresh_is_mandatory(self, run):
        with self.assertRaises(RuntimeError):
            release.build('candidate', release.SITE)
        self.assertIn('-U', run.call_args.args)
        self.assertIn('clean', run.call_args.args)


if __name__ == '__main__':
    unittest.main()
