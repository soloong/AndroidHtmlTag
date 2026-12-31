"""Check, sign and package Gradle's stageCentral output. Never uploads anything."""
from hashlib import new
from pathlib import Path
import os
import subprocess
from zipfile import ZipFile, ZIP_DEFLATED
from xml.etree import ElementTree

ROOT = Path(__file__).resolve().parents[1]
REPO = ROOT / 'build/central-staging'
VERSION = '1.0.0'
GROUP = 'io.github.soloong'
MODULES = ['htmltag-core', 'htmltag', 'htmltag-ktx', 'htmltag-compose']


def inputs():
    for name in MODULES:
        folder = REPO / GROUP.replace('.', '/') / name / VERSION
        base = name + '-' + VERSION
        suffixes = ['.jar' if name == 'htmltag-core' else '.aar',
                    '-sources.jar', '-javadoc.jar', '.pom', '.module']
        pom = ElementTree.parse(folder / (base + '.pom'))
        for field, value in [('groupId', GROUP), ('artifactId', name), ('version', VERSION)]:
            if pom.findtext('{*}' + field) != value:
                raise ValueError('Unexpected coordinate in ' + name)
        for suffix in suffixes:
            f = folder / (base + suffix)
            if suffix.endswith(('jar', 'aar')):
                with ZipFile(f) as jar:
                    if not any(n.endswith(('.class', '.java', '.kt', '.html', 'classes.jar'))
                               for n in jar.namelist()):
                        raise ValueError('Empty artifact ' + f.name)
            for algo in ['md5', 'sha1', 'sha256', 'sha512']:
                digest = new(algo, f.read_bytes()).hexdigest()
                if Path(str(f) + '.' + algo).read_text().strip() != digest:
                    raise ValueError('Bad checksum for ' + f.name)
            yield f


def main():
    files = list(inputs())
    target = ROOT / 'build' / ('central-' + VERSION + '.zip')
    temp = target.with_suffix('.tmp')
    signer = os.getenv('GPG_KEY_ID')
    key = ['--local-user', signer] if signer else []
    with ZipFile(temp, 'w', ZIP_DEFLATED) as bundle:
        for f in files:
            sig = subprocess.check_output(['gpg', '--batch', *key,
                                           '--armor', '--detach-sign', '--output', '-', str(f)])
            subprocess.run(['gpg', '--batch', '--verify', '-', str(f)], input=sig, check=True,
                           stderr=subprocess.PIPE)
            path = f.relative_to(REPO).as_posix()
            bundle.writestr(path + '.asc', sig)
            for suffix in ['', '.md5', '.sha1', '.sha256', '.sha512']:
                bundle.write(str(f) + suffix, path + suffix)
    temp.replace(target)
    print(f'Verified {len(files)} signed files in {target}')


if __name__ == '__main__':
    main()
