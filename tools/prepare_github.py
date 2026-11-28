"""Prepare an isolated source checkout; never copy local Git history or caches."""
from pathlib import Path
import shutil
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
SKIP_DIRS = {'.git', '.gradle', 'build', '.idea', '.vscode', '__pycache__',
             '.runelite', '.kawaii-tools', '.codex', '.agents', '.settings',
             'bin', 'shader-dumps', 'nbproject'}
SKIP_NAMES = {'.DS_Store', 'credentials.properties', 'credentials.json',
              'settings.local.json', 'id_rsa', 'id_ed25519', '.project', '.classpath'}
ROOT_DIRS = {'art', 'gradle', 'hd-integration', 'LICENSES', 'src', 'tools'}
ROOT_FILES = {'.gitignore', '.gitattributes', 'build.gradle', 'settings.gradle',
              'gradlew', 'gradlew.bat', 'icon.png', 'LICENSE', 'README.md',
              'DEVELOPMENT.md', 'THIRD-PARTY-NOTICES.md', 'runelite-plugin.properties',
              'Start-Kawaii.cmd', 'Start-Kawaii.ps1'}

def ignored(directory, names):
    return [name for name in names if name in SKIP_DIRS or name in SKIP_NAMES
            or name.startswith('.env') or name.startswith('hs_err_pid')
            or Path(name).suffix.lower() in {'.log', '.iml', '.jks', '.p12', '.key'}]

def main():
    target = ROOT / 'build/github-standalone'
    if target.exists():
        sys.exit('build/github-standalone already exists; use the existing checkout or move it before preparing another.')
    target.mkdir(parents=True)
    for name in sorted(ROOT_FILES):
        shutil.copyfile(ROOT / name, target / name)
    for name in sorted(ROOT_DIRS):
        shutil.copytree(ROOT / name, target / name, ignore=ignored)
    # Scan the copied files, not the development folder.
    subprocess.run([sys.executable, 'tools/check_privacy.py'], cwd=target, check=True)
    oversized = [p.relative_to(target).as_posix() for p in target.rglob('*')
                 if p.is_file() and p.stat().st_size >= 100 * 1024 * 1024]
    if oversized:
        sys.exit('Files exceed the GitHub per-file limit: ' + ', '.join(oversized))
    subprocess.run(['git', 'init', '--initial-branch=main', '--quiet'], cwd=target, check=True)
    # Avoid inheriting a private name/email; supply the verified account at commit time.
    subprocess.run(['git', 'config', '--local', 'user.name', 'Siss'], cwd=target, check=True)
    subprocess.run(['git', 'config', '--local', 'user.email', 'siss@localhost'], cwd=target, check=True)
    subprocess.run(['git', '-c', 'core.autocrlf=false', 'add', '--all'], cwd=target, check=True)
    subprocess.run(['git', 'update-index', '--chmod=+x', 'gradlew'], cwd=target, check=True)
    print('Prepared build/github-standalone with staged source files. No commit, remote or upload was created.')

if __name__ == '__main__':
    main()
