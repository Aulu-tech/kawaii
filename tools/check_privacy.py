"""Check shareable source for home paths without printing the private values."""
from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
EXCLUDED = {'.git', '.gradle', 'build', '.idea', '.vscode', '__pycache__',
            '.runelite', '.kawaii-tools', '.codex', '.agents'}
PATTERNS = [
    re.compile(rb'(?i)\b[A-Z]:[\\/]+Users[\\/]+(?!<)[A-Za-z0-9_. -]+'),
    re.compile(rb'/(?:home|Users)/[A-Za-z0-9_.-]+'),
]
SENSITIVE_NAMES = {'credentials.properties', 'credentials.json', '.env',
                   'id_rsa', 'id_ed25519', 'settings.local.json'}

failures = []
checked = 0
for path in ROOT.rglob('*'):
    relative = path.relative_to(ROOT)
    if any(part in EXCLUDED for part in relative.parts) or not path.is_file():
        continue
    checked += 1
    if path.name.lower() in SENSITIVE_NAMES or path.suffix.lower() in {'.log', '.jks', '.p12', '.key'}:
        failures.append((relative, 'local or sensitive file'))
        continue
    raw = path.read_bytes()
    # Also inspect UTF-16 strings, including embedded image metadata.
    candidates = (raw, raw.replace(b'\x00', b''))
    if any(pattern.search(data) for pattern in PATTERNS for data in candidates):
        failures.append((relative, 'absolute home-directory path'))

for path, reason in failures:
    print(f'{path.as_posix()}: {reason}')
print(f'Checked {checked} source and asset files; {len(failures)} privacy findings.')
sys.exit(bool(failures))
