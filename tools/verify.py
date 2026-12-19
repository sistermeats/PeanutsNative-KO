#!/usr/bin/env python3
"""Check all official assets and libraries except the rebuilt host, then compare the additions against source."""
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
assert sha(a.official.read_bytes())=='5ec4a38b2d1317318d00667762d9d70888897072b5a1ef4da35ae5714b8e0de5'
with zipfile.ZipFile(a.official) as official,zipfile.ZipFile(a.candidate) as candidate:
    expected={n for n in official.namelist() if n.startswith(('lib/','assets/')) and not n.endswith('/')}
    actual={n for n in candidate.namelist() if n.startswith(('lib/','assets/')) and not n.endswith('/')}
    assert actual==expected|{'assets/korean-ui.json','assets/bl3_repair.py','assets/ko_bl3_split.py'},f'Payload membership changed: {actual^expected}'
    host='lib/arm64-v8a/libnxhost.so'
    assert candidate.read(host)==(a.source/'android/app/src/main/jniLibs/arm64-v8a/libnxhost.so').read_bytes()
    assert b'Shader recovery saved' in candidate.read(host)
    assert candidate.read('assets/bl3_repair.py')==(a.source/'android/app/src/main/assets/bl3_repair.py').read_bytes()
    host_sha=sha(candidate.read(host))
    checks={n:sha(official.read(n))==sha(candidate.read(n)) for n in sorted(expected-{host})}
    assert all(checks.values()),[n for n,v in checks.items() if not v]
    dictionary=json.loads(candidate.read('assets/korean-ui.json'))
    assert dictionary['Two different saves']=='서로 다른 세이브 2개'
    assert dictionary['Export layout']=='배치 내보내기'
    assert dictionary['Console language']=='콘솔 언어'
    assert dictionary['Plaintext NSP']=='평문 NSP'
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
assert tests>=38,tests
config=(a.source/'android/app/src/main/java/dev/nxnative/android/BuildConfig.java').read_text(encoding='utf-8')
assert 'VERSION_NAME = "0.2.2.1"' in config
assert 'VERSION_CODE = 20204' in config
assert 'APPLICATION_ID = "dev.nxnative.android.peanutsko2"' in config
assert 'KO_UPDATE_VERSION = "0.2.2.4"' in config
result={'upstream_tag':'v0.2.2.1-1','upstream_commit':'b208b0cc8ca47ddb38acfe956aa6e7a6a07847d2','korean_revision':'0.2.2.4','apk_sha256':sha(a.candidate.read_bytes()),'translation_entries':len(dictionary),'official_payload_files':len(checks),'rebuilt_host_sha256':host_sha,'unmodified_payload_identical':all(checks.values()),'unit_tests':{'tests':tests,'failures':failures,'errors':errors,'skipped':skipped},'signing':'verify separately with apksigner','device_install':'NOT_RUN','gameplay':'NOT_RUN','payload':checks}
a.output.write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
print(json.dumps({k:v for k,v in result.items() if k!='payload'},ensure_ascii=False,indent=2))

