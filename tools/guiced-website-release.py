"""Local Guiced website release checks. Never push or deploy from here."""
import argparse
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
import time
from urllib.request import urlopen

ROOT = Path(__file__).resolve().parents[1]
SITE = ROOT / 'GuicedEE/website'
if os.environ.get('GUICED_WEBSITE_WORKTREE'):
    candidate = Path(os.environ['GUICED_WEBSITE_WORKTREE']).resolve()
    def common_dir(path):
        return subprocess.check_output(
            ['git', 'rev-parse', '--path-format=absolute', '--git-common-dir'], cwd=path, text=True).strip()
    if candidate.parent != SITE.parent or common_dir(candidate) != common_dir(SITE):
        raise SystemExit('Expected a sibling worktree of the Guiced Website repository.')
    SITE = candidate
AUDIT = Path.home() / '.codex/skills/guicedee-dependency-refresh/scripts/standard-audit.py'


def run(*args, cwd=SITE, capture=False):
    print('+', *args, flush=True)
    return subprocess.run([shutil.which(args[0]) or args[0], *args[1:]], cwd=cwd,
                          text=True, check=True, stdout=subprocess.PIPE if capture else None).stdout


def audit():
    folder = ROOT / 'target'
    folder.mkdir(exist_ok=True)
    evidence = Path(tempfile.mkdtemp(prefix='website-version-update-', dir=folder))
    run(sys.executable, AUDIT, '--root', ROOT, '--out', evidence, cwd=ROOT)
    report = json.loads((evidence / 'audit.json').read_text(encoding='utf8'))
    errors = []
    for row in report['rows']:
        for artifact in row['artifacts']:
            if 'error' not in artifact:
                continue
            # Some legacy releases have only a Central directory listing.
            if artifact['error'].startswith('HTTP Error 404:'):
                directory = artifact['url'].rsplit('/', 1)[0] + '/'
                with urlopen(directory, timeout=30) as response:
                    listing = response.read().decode()
                versions = re.findall(r'href="([^"/]+)/"', listing)
                if versions == [artifact['currentArtifactVersion']]:
                    print('Verified sole published version', directory, versions[0], flush=True)
                    continue
            errors.append(artifact['url'])
    if not report['coordinateCount'] or report['scanErrors'] or report['unresolvedUsages'] or errors:
        raise SystemExit(f'Incomplete dependency audit. Review {evidence}/audit.json')


def build(image, site):
    app = site / 'target/webroot/guicedee-website'
    run('mvn', '-B', '-ntp', '-U', '-Dwebsite.angular.build=false',
        '-Djwebmp.angular.docker=false', 'clean', 'install', cwd=site)
    versions = (site / 'target/classes/deployment/versions.properties').read_text()
    for key in ('maven.jlink.version', 'maven.asm.version'):
        if not re.search(rf'^{re.escape(key)}=\d+(?:\.\d+)+$', versions, re.M):
            raise SystemExit(f'Unresolved website version {key}')
    run('npm', 'install', cwd=app)
    run('npm', 'run', 'build-prod', cwd=app)
    dist = app / 'dist/jwebmp/browser'
    if not (dist / 'index.html').is_file() or not any(dist.glob('main-*.js')):
        raise SystemExit('Missing production bundle')
    with tempfile.TemporaryDirectory() as folder:
        context = Path(folder)
        for name in ('Dockerfile', 'site.conf'):
            shutil.copy(site / 'src/main/nginx' / name, context)
        shutil.copytree(dist, context / 'browser')
        run('docker', 'build', '-t', image, context)


def verify(image, site):
    tools = site / 'tools'
    import playwright
    os.environ.setdefault('PLAYWRIGHT_MODULE', str(Path(playwright.__file__).parent / 'driver/package'))
    container = run('docker', 'run', '--rm', '-d', '-p', '127.0.0.1::80', image, capture=True).strip()
    try:
        base = 'http://' + run('docker', 'port', container, '80/tcp', capture=True).strip()
        for attempt in range(30):
            try:
                with urlopen(base + '/home', timeout=3):
                    break
            except OSError:
                if attempt == 29:
                    raise
                time.sleep(.3)
        checks = {
            'benchmarks': [ROOT / 'benchmarks'],
            'site-discovery': ['--image', image],
            'code-examples': ['--url', base, '--all-downloads'],
            'languages': [site / 'target/webroot/guicedee-website/dist/jwebmp/browser'],
        }
        for name in 'external-links java-formatter jlink-builder runtime-properties'.split():
            checks[name] = []
        for name in ('capabilities cloud content-loading end-to-end-guide home-cards marketplace-card '
                     'mermaid module-documentation modules navigation-path usage-guides version-selector').split():
            checks[name] = [base]
        for name in ('apm-builder builder-templates guide-index home-examples module-highlighting '
                     'module-selection page-navigation project-download scroll-behavior site-previews').split():
            checks[name] = ['--url', base]
        if (tools / 'verify-scrollers.py').exists():
            checks['scrollers'] = [base]
        extra = {p.stem.removeprefix('verify-') for p in tools.glob('verify-*.py')} - checks.keys()
        if extra:
            raise SystemExit(f'Configure arguments for new website checks {extra}')
        for name, args in checks.items():
            run(sys.executable, tools / f'verify-{name}.py', *args, cwd=site)
        scripts = set(tools.glob('verify-*.cjs'))
        scripts.update(tools / f'verify-{name}.cjs' for name in ('deployment-builder', 'kotlin-builder', 'site-search'))
        for script in sorted(scripts):
            run('node', script, cwd=site)
    finally:
        run('docker', 'rm', '-f', container)


def check_revision(revision):
    if run('git', 'rev-parse', 'HEAD', capture=True).strip() != revision or run(
            'git', 'status', '--porcelain', '--untracked-files=all', capture=True).strip():
        raise SystemExit('Website publication requires the exact outgoing commit in a clean checkout.')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--tag', action='append', default=[])
    parser.add_argument('--revision')
    args = parser.parse_args()
    os.environ.pop('PYTHONOPTIMIZE', None)
    os.environ['PYTHONDONTWRITEBYTECODE'] = '1'
    os.environ['PYTHONUTF8'] = '1'
    if args.revision:
        check_revision(args.revision)
    audit()
    image = f'guiced-website-check:{os.getpid()}'
    # Keep the framework parent for the runtime-property scan. Maven clean
    # must never remove local evidence or race another website build.
    with tempfile.TemporaryDirectory(prefix='.website-', dir=SITE.parent) as folder:
        site = Path(folder)
        shutil.copy(SITE / 'pom.xml', site)
        shutil.copy(SITE / 'LICENSE', site)
        for name in ('src', 'docs', 'tools'):
            shutil.copytree(SITE / name, site / name)
        build(image, site)
        try:
            verify(image, site)
            if args.revision:
                check_revision(args.revision)
            for tag in args.tag:
                run('docker', 'tag', image, tag)
        finally:
            run('docker', 'image', 'rm', image)


if __name__ == '__main__':
    main()
