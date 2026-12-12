#!/usr/bin/env python3
"""Create a private, local save/build bundle from the legacy app over USB ADB.

No games, firmware, keys or Android settings are copied. Never upload the result.
Requires Python 3 and an already authorized Android USB debugging connection.
"""
from pathlib import Path, PurePosixPath
import argparse, datetime, glob, hashlib, json, os, re, shutil, subprocess, sys, tarfile, zipfile

PACKAGE='dev.nxnative.android.peanutsko'
FORMAT='peanuts-transfer-1'

def adb_path():
    found=shutil.which('adb')
    if found:return found
    for base in [os.environ.get('ANDROID_HOME'),os.environ.get('ANDROID_SDK_ROOT'),str(Path(os.environ.get('LOCALAPPDATA',''))/'Android/Sdk')]:
        if base and (Path(base)/'platform-tools/adb.exe').is_file():return str(Path(base)/'platform-tools/adb.exe')
    for base in [Path(os.environ.get('ProgramFiles','C:/Program Files'))/'Unity',Path(os.environ.get('ProgramFiles','C:/Program Files'))/'Unity/Hub/Editor']:
        matches=list(base.glob('*/Editor/Data/PlaybackEngines/AndroidPlayer/SDK/platform-tools/adb.exe'))
        if matches:return str(matches[-1])
    matches=list(Path(os.environ.get('ProgramFiles','C:/Program Files')).glob('Unity */Editor/Data/PlaybackEngines/AndroidPlayer/SDK/platform-tools/adb.exe'))
    if matches:return str(matches[-1])
    raise RuntimeError('ADB not found. Put platform-tools on PATH or pass --adb /path/to/adb.')

def permitted(kind,name):
    return bool(re.fullmatch(r'[0-9A-F]{16}(?:-mod-[A-Za-z0-9_-]+)?',name)) if kind=='packs' else kind=='saves' and bool(re.fullmatch(r'[0-9A-F]{16}(?:_device|_user_[0-9a-f]{32})?',name))

def bundle(tar_path,output):
    groups={};files=[];total=0;seen=set()
    partial=output.with_name(output.name+'.partial')
    if output.exists() or partial.exists():raise RuntimeError('Keep existing backups. Choose a new output name.')
    with tarfile.open(tar_path,'r:') as tar,zipfile.ZipFile(partial,'x',compression=zipfile.ZIP_STORED,allowZip64=True) as zip:
        for entry in tar:
            parts=PurePosixPath(entry.name).parts
            if len(parts)<3 or not permitted(parts[0],parts[1]):continue
            if entry.isdir():continue
            if not entry.isfile() or any(p in {'.','..'} for p in parts) or entry.name.startswith('/') or '\\' in entry.name or ':' in entry.name:raise RuntimeError('Unsafe source entry')
            name='data/'+'/'.join(parts)
            if name in seen:raise RuntimeError('Duplicate source entry')
            seen.add(name)
            if len(seen)>200000:raise RuntimeError('Too many files in one bundle')
            groups[parts[0]+'/'+parts[1]]={'kind':parts[0],'name':parts[1]}
            sha=hashlib.sha256();size=0
            with tar.extractfile(entry) as src,zip.open(name,'w',force_zip64=True) as dest:
                while block:=src.read(1024*1024):dest.write(block);sha.update(block);size+=len(block)
            if size!=entry.size:raise RuntimeError('Source entry is truncated')
            files.append({'path':name,'size':size,'sha256':sha.hexdigest()});total+=size
        if not files:raise RuntimeError('No saves or completed build folders found')
        manifest={'format':FORMAT,'groups':list(groups.values()),'files':files,'bytes':total,'metadata':{'source_package':PACKAGE,'games':[],'users':''}}
        zip.writestr('peanuts-transfer.json',json.dumps(manifest,ensure_ascii=False,separators=(',',':')).encode('utf-8'))
    with zipfile.ZipFile(partial) as zip:
        if zip.testzip() is not None:raise RuntimeError('Backup ZIP verification failed')
    partial.rename(output)
    return manifest

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--adb');p.add_argument('--serial');p.add_argument('--output',type=Path);p.add_argument('--push',action='store_true')
    args=p.parse_args();adb=args.adb or adb_path()
    def run(*words):
        command=[adb]+(['-s',args.serial] if args.serial else [])+list(words)
        r=subprocess.run(command,check=True,capture_output=True,text=True,encoding='utf-8',errors='replace')
        return r.stdout.strip()
    device_lines=[s for s in run('devices').splitlines()[1:] if '\tdevice' in s]
    if not args.serial and len(device_lines)!=1:raise RuntimeError('Connect exactly one authorized device, or pass --serial.')
    if run('shell',f'pidof {PACKAGE}:game || true'):raise RuntimeError('Stop the legacy game first. Its save must not be changing.')
    services=run('shell','dumpsys','activity','services',PACKAGE)
    if re.search(r'ServiceRecord.*(?:PackService|BuildService|GameHold)',services) and re.search(r'\b(?:app=ProcessRecord|isForeground=true|startRequested=true)',services):raise RuntimeError('Stop the legacy game/build services first.')
    folder=Path.home()/'Documents/Peanuts-Private-Backups'
    output=(args.output or folder/('Peanuts-legacy-transfer-'+datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'.zip')).resolve()
    output.parent.mkdir(parents=True,exist_ok=True)
    for parent in [output.parent,*output.parents]:
        if (parent/'.git').exists():raise RuntimeError('Keep private game/save backups outside Git repositories.')
    root=f'/sdcard/Android/data/{PACKAGE}/files'
    existing=[kind for kind in ['saves','packs'] if run('shell',f'test -d {root}/{kind} && echo yes || true')=='yes']
    if not existing:raise RuntimeError('Legacy save/build folders are not accessible over ADB.')
    sizes=run('shell','du','-sk',*[root+'/'+kind for kind in existing])
    estimate=sum(int(line.split()[0])*1024 for line in sizes.splitlines())
    if shutil.disk_usage(output.parent).free<estimate*2+256*1024*1024:raise RuntimeError('PC disk needs room for a temporary copy plus the finished bundle.')
    tar_path=output.with_name(output.name+'.private-temp.tar')
    if tar_path.exists():raise RuntimeError('A temporary backup already exists. Choose a new output name.')
    command=[adb]+(['-s',args.serial] if args.serial else [])+['exec-out','tar','-cf','-','-C',root,*existing]
    print('Reading legacy saves and builds; original app files are not changed.',flush=True)
    with tar_path.open('xb') as f:
        r=subprocess.run(command,stdout=f,stderr=subprocess.PIPE)
    if r.returncode:raise RuntimeError('ADB backup read failed; no original files were changed.')
    if run('shell',f'pidof {PACKAGE}:game || true'):raise RuntimeError('A game started during backup. Close it and create a fresh backup.')
    manifest=bundle(tar_path,output)
    assert tar_path.parent.resolve()==output.parent.resolve()
    tar_path.unlink() # Only this run's verified, private temporary file.
    with output.open('rb') as f:sha=hashlib.file_digest(f,'sha256').hexdigest()
    result={'archive':str(output),'groups':len(manifest['groups']),'files':len(manifest['files']),'bytes':output.stat().st_size,'sha256':sha,'original_files_changed':False}
    if args.push:
        remote='/sdcard/Download/Peanuts-Transfer/Peanuts-legacy-transfer-'+datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'.zip'
        if run('shell',f'test -e {remote} && echo exists || true'):raise RuntimeError('A phone backup with that name exists. Keep it and use a new name.')
        free=int(run('shell','df','-k','/sdcard').splitlines()[-1].split()[3])*1024
        if free<output.stat().st_size+256*1024*1024:raise RuntimeError('Phone does not have enough free space; the PC backup is complete.')
        run('shell','mkdir','-p','/sdcard/Download/Peanuts-Transfer')
        print('Copying the verified backup to phone Downloads.',flush=True)
        run('push',str(output),remote)
        if run('shell','sha256sum',remote).split()[0]!=sha:raise RuntimeError('Phone copy hash mismatch; keep the PC backup.')
        result['phone_archive']=remote;result['phone_copy_sha256']='PASS'
    output.with_suffix('.receipt.json').write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print(json.dumps(result,ensure_ascii=False,indent=2),flush=True)

if __name__=='__main__':
    try:main()
    except Exception as e:print('Backup stopped:',str(e),file=sys.stderr);sys.exit(1)
