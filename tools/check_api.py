"""Compare the public JVM surface of staged artifacts with the reviewed API snapshot."""
import argparse
import difflib
from pathlib import Path
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
BASELINE = ROOT / 'api/public.txt'


def signatures():
    repo = ROOT / 'build/central-staging/io/github/soloong'
    for name in ('htmltag-core', 'htmltag', 'htmltag-ktx', 'htmltag-compose'):
        stem = repo / name / '1.0.0' / (name + '-1.0.0')
        with tempfile.TemporaryDirectory() as temp:
            jar = Path(temp) / 'classes.jar'
            if name == 'htmltag-core':
                jar.write_bytes(Path(str(stem) + '.jar').read_bytes())
            else:
                with zipfile.ZipFile(str(stem) + '.aar') as aar:
                    jar.write_bytes(aar.read('classes.jar'))
            with zipfile.ZipFile(jar) as archive:
                names = sorted(path[:-6].replace('/', '.') for path in archive.namelist()
                               if path.endswith('.class'))
            text = subprocess.check_output(['javap', '-classpath', str(jar), '-public', *names],
                                           text=True)
            yield '## ' + name
            visible = False
            for line in text.splitlines():
                if line.endswith('{'):
                    visible = line.startswith('public ') and '$Companion$' not in line
                if visible and ' access$' not in line and ' $r8$' not in line:
                    yield line.rstrip()
                if line == '}':
                    visible = False


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--update', action='store_true')
    args = parser.parse_args()
    current = list(signatures())
    if args.update:
        BASELINE.parent.mkdir(exist_ok=True)
        BASELINE.write_text('\n'.join(current) + '\n')
    else:
        diff = list(difflib.unified_diff(BASELINE.read_text().splitlines(), current, lineterm=''))
        if diff:
            raise SystemExit('\n'.join(diff))
        print('Public JVM signatures match api/public.txt')
