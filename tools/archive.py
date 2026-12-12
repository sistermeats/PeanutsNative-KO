#!/usr/bin/env python3
"""Archive corresponding source, omitting only build products and local state."""
import sys, zipfile
from pathlib import Path
source, output = map(Path, sys.argv[1:])
excluded = {'.git', '.gradle', '.cxx', '__pycache__', 'node_modules'}
with zipfile.ZipFile(output, 'w', zipfile.ZIP_DEFLATED, compresslevel=6) as archive:
    for path in sorted(source.rglob('*')):
        rel = path.relative_to(source)
        if not path.is_file() or any(part in excluded for part in rel.parts): continue
        if rel.parts[:3] == ('android','app','build'): continue
        if 'password' in path.name.lower() or path.name == 'local.properties' or path.suffix in {'.jks','.keystore','.p12','.apk','.idsig'}: continue
        archive.write(path, str(Path(source.name)/rel))
