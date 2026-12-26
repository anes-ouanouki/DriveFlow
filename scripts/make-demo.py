"""Create the one-file Linux launcher from the jpackage application image."""
import base64
import hashlib
import io
import tarfile
from pathlib import Path

root = Path(__file__).resolve().parents[1]
payload = io.BytesIO()
with tarfile.open(fileobj=payload, mode='w:gz', compresslevel=6) as archive:
    archive.add(root / 'build/demo/DriveFlow', arcname='DriveFlow')
    for name in ('schema.sql', 'seed.sql', 'security_roles.sql'):
        archive.add(root / 'sql' / name, arcname='sql/' + name)
header = (root / 'scripts/demo.sh').read_text().replace('PAYLOAD_HASH', hashlib.sha256(payload.getvalue()).hexdigest())
output = root / 'Open-DriveFlow.sh'
with output.open('wb') as file:
    file.write(header.encode())
    file.write(base64.encodebytes(payload.getvalue()))
output.chmod(0o755)
print(output, output.stat().st_size)
