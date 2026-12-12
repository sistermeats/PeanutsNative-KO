#!/usr/bin/env python3
"""Fail if the Korean frontend changes any official runtime or build-kit payload."""
import argparse, hashlib, json, re, zipfile
import xml.etree.ElementTree as ET
from pathlib import Path
p=argparse.ArgumentParser()
p.add_argument('--official',type=Path,required=True)
p.add_argument('--candidate',type=Path,required=True)
p.add_argument('--source',type=Path,required=True)
p.add_argument('--output',type=Path,required=True)
a=p.parse_args()
sha=lambda data:hashlib.sha256(data).hexdigest()
assert sha(a.official.read_bytes())=='0d88ad5e852a26c72d2798a5d37b14fc879c9a7003f163b79badbfd724dc8497'
with zipfile.ZipFile(a.official) as official,zipfile.ZipFile(a.candidate) as candidate:
    expected={n for n in official.namelist() if n.startswith(('lib/','assets/')) and not n.endswith('/')}
    actual={n for n in candidate.namelist() if n.startswith(('lib/','assets/')) and not n.endswith('/')}
    assert actual==expected|{'assets/korean-ui.json'},f'Payload membership changed: {actual^expected}'
    checks={n:sha(official.read(n))==sha(candidate.read(n)) for n in sorted(expected)}
    assert all(checks.values()),[n for n,v in checks.items() if not v]
    dictionary=json.loads(candidate.read('assets/korean-ui.json'))
    assert dictionary['On-screen controller']=='화면 터치 컨트롤러'
    assert dictionary['Edit layout']=='배치 편집'
    assert dictionary['Check for updates']=='한글판 업데이트 확인'
reports=list((a.source/'android/app/build/test-results/testReleaseUnitTest').glob('TEST-*.xml'))
assert reports,'Missing unit test results'
tests=failures=errors=skipped=0
for f in reports:
    r=ET.parse(f).getroot()
    tests+=int(r.get('tests',0));failures+=int(r.get('failures',0));errors+=int(r.get('errors',0));skipped+=int(r.get('skipped',0))
assert not failures and not errors and not skipped, (failures,errors,skipped)
assert tests>=34,tests
config=(a.source/'android/app/src/main/java/dev/nxnative/android/BuildConfig.java').read_text(encoding='utf-8')
assert 'VERSION_NAME = "0.2.0"' in config
assert 'VERSION_CODE = 20003' in config
assert 'APPLICATION_ID = "dev.nxnative.android.peanutsko2"' in config
assert 'KO_UPDATE_VERSION = "0.2.0.3"' in config
result={'upstream_tag':'v0.2.0-1','upstream_commit':'24f42e1b109dde7fd6c86c4fa5b66fec12379739','korean_revision':'0.2.0.3','apk_sha256':sha(a.candidate.read_bytes()),'translation_entries':len(dictionary),'official_payload_files':len(checks),'official_payload_identical':all(checks.values()),'unit_tests':{'tests':tests,'failures':failures,'errors':errors,'skipped':skipped},'signing':'UNSIGNED; KO2 private signing key required','device_install':'NOT_RUN','gameplay':'NOT_RUN','payload':checks}
a.output.write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
print(json.dumps({k:v for k,v in result.items() if k!='payload'},ensure_ascii=False,indent=2))
