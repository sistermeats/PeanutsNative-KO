#!/usr/bin/env python3
"""Prepare the Korean frontend using the pinned official source and APK payload."""
import argparse
import json
import re
import shutil
import zipfile
from pathlib import Path
import tree_sitter
import tree_sitter_java

ROOT = Path(__file__).resolve().parents[1]
PARSER = tree_sitter.Parser(tree_sitter.Language(tree_sitter_java.language()))


def replace_once(text, old, new):
    if text.count(old) != 1:
        raise ValueError(f'Expected one match: {old[:100]} ({text.count(old)})')
    return text.replace(old, new, 1)


def display_calls(path):
    code = path.read_bytes()
    tree = PARSER.parse(code)
    edits = []
    def visit(node):
        if node.type == 'method_invocation':
            name = node.child_by_field_name('name')
            args = node.child_by_field_name('arguments')
            obj = node.child_by_field_name('object')
            method = code[name.start_byte:name.end_byte].decode() if name else ''
            arguments = args.named_children if args else []
            index = None
            if method in {'setTitle','setMessage','setPositiveButton','setNegativeButton','setNeutralButton','setHint','setContentDescription'}:
                index = 0
                if method == 'setHint' and obj is None and path.name == 'BottomPanel.java':
                    index = None  # This is the panel's boolean visibility method.
            elif method == 'makeText' and obj and code[obj.start_byte:obj.end_byte].decode().endswith('Toast'):
                index = 1
            elif method == 'drawText' and len(arguments) == 4:
                # Canvas labels bypass TextViews (touch editor, controller drawing).
                arg = arguments[0]
                edits.append((arg.start_byte, arg.end_byte, b'Korean.s(' + code[arg.start_byte:arg.end_byte] + b')'))
                return
            if index is not None and len(arguments) > index:
                arg = arguments[index]
                # A parent display call is enough; avoid overlapping source edits.
                edits.append((arg.start_byte, arg.end_byte, b'Korean.t(' + code[arg.start_byte:arg.end_byte] + b')'))
                for child in node.named_children:
                    if child != args:
                        visit(child)
                return
        if node.type == 'object_creation_expression':
            typ = node.child_by_field_name('type')
            if typ and code[typ.start_byte:typ.end_byte] in (b'AlertDialog.Builder', b'android.app.AlertDialog.Builder'):
                edits.append((typ.start_byte, typ.end_byte, b'Korean.Builder'))
        for child in node.named_children:
            visit(child)
    visit(tree.root_node)
    for start, end, value in sorted(edits, reverse=True):
        code = code[:start] + value + code[end:]
    text = code.decode()
    if edits and not text.startswith('package dev.nxnative.android;'):
        text = re.sub(r'^(package [^;]+;)', r'\1\nimport dev.nxnative.android.Korean;', text, count=1)
    path.write_text(text)
    return len(edits)


def transfer_hooks(app):
    src=app/'src/main/java'
    p=src/'dev/nxnative/android/MainActivity.java';s=p.read_text(encoding='utf-8')
    s=replace_once(s,'        dev.peanuts.ui.SettingsPage.lay(this, content);','        KoreanTransferActivity.add(this, content);\n        dev.peanuts.ui.SettingsPage.lay(this, content);')
    s=replace_once(s,'    void launch(Game card) {','    void launch(Game card) {\n        if (KoreanTransferGate.busy(this)) { error("세이브·빌드 복사가 끝난 뒤 게임을 실행하세요"); return; }')
    p.write_text(s,encoding='utf-8',newline='\n')
    p=src/'dev/peanuts/ui/SettingsSections.java';s=p.read_text(encoding='utf-8')
    s=replace_once(s,'new Group("Builds", r("Only while charging", "battery"), r("Overnight", "sleep"))','new Group("Builds", r("Only while charging", "battery"), r("Overnight", "sleep"), r("Transfer saves and builds", "storage"))')
    p.write_text(s,encoding='utf-8',newline='\n')
    p=app/'src/main/AndroidManifest.xml';s=p.read_text(encoding='utf-8')
    s=replace_once(s,'        <activity android:name="dev.peanuts.ui.UpdatePage"','        <activity android:name="dev.nxnative.android.KoreanTransferActivity" android:exported="false" android:configChanges="orientation|screenSize|keyboardHidden" android:theme="@style/Theme.Banana" />\n        <activity android:name="dev.peanuts.ui.UpdatePage"')
    p.write_text(s,encoding='utf-8',newline='\n')
    for p in [src/'dev/peanuts/build/BuildService.java',src/'dev/peanuts/build/ModBuildService.java',app/'src/ondevice/java/dev/nxnative/android/PackService.java']:
        s=p.read_text(encoding='utf-8')
        s=replace_once(s,'    @Override public int onStartCommand(Intent intent, int flags, int startId) {','    @Override public int onStartCommand(Intent intent, int flags, int startId) {\n        if (dev.nxnative.android.KoreanTransferGate.busy(this)) { stopSelf(); return START_NOT_STICKY; }')
        p.write_text(s,encoding='utf-8',newline='\n')

    p=src/'dev/peanuts/ui/UpdatePage.java'
    s=p.read_text(encoding='utf-8')
    s=replace_once(s,'    private static String have() { return "You have " + BuildConfig.VERSION_NAME + (Updates.runningBeta() ? ", a beta." : "."); }','    private static String have() { return "설치된 한글판: " + BuildConfig.KO_UPDATE_VERSION + (Updates.runningBeta() ? " (베타)" : ""); }')
    p.write_text(s,encoding='utf-8',newline='\n')


def prepare(upstream, official, config, dest):
    if dest.exists():
        raise ValueError('Destination must be a new directory')
    shutil.copytree(upstream, dest, ignore=shutil.ignore_patterns('.git','__pycache__'))
    app = dest/'android/app'
    src = app/'src/main/java'
    modified = sum(display_calls(f) for root in [src, app/'src/ondevice/java'] for f in root.rglob('*.java'))
    for relative, filename in [('dev/nxnative/android/Korean.java','Korean.java'),('dev/peanuts/update/KoreanInstallGuard.java','KoreanInstallGuard.java')]:
        shutil.copy2(ROOT/'localization'/filename, src/relative)
    f = src/'dev/nxnative/android/NxApp.java'
    f.write_text(replace_once(f.read_text(),'        super.onCreate();','        super.onCreate();\n        Korean.install(this);'))
    for relative in ['dev/nxnative/android/Ui.java','dev/peanuts/ui/PUi.java']:
        f = src/relative
        f.write_text(f.read_text().replace('t.setText(s);','t.setText(Korean.t(s));'))
    f = src/'dev/peanuts/ui/Sheet.java'
    f.write_text(replace_once(f.read_text(),'        PARTS.put(d, laid);','        Korean.watch(d.getWindow().getDecorView());\n        PARTS.put(d, laid);'))
    f = src/'dev/peanuts/ui/SettingsPage.java'
    text = f.read_text().replace('String.valueOf(((TextView) v).getText())','Korean.original(((TextView) v).getText())').replace('String.valueOf(((TextView) col.getChildAt(0)).getText())','Korean.original(((TextView) col.getChildAt(0)).getText())')
    if 'import dev.nxnative.android.Korean;' not in text:
        text = text.replace('package dev.peanuts.ui;','package dev.peanuts.ui;\nimport dev.nxnative.android.Korean;',1)
    f.write_text(text)
    for relative in ['dev/peanuts/ui/GamePage.java','dev/peanuts/overlay/HudSettings.java','dev/peanuts/ui/LibraryFolders.java']:
        f = src/relative
        text = f.read_text()
        # These labels are compared with upstream English keys after rendering.
        for expression in ['((TextView) v).getText()', '((CheckBox) v).getText()', 'b.getText()', '((TextView) ((LinearLayout) ((LinearLayout) row).getChildAt(1)).getChildAt(0)).getText()']:
            text = text.replace('String.valueOf('+expression+')','Korean.original('+expression+')')
        if 'import dev.nxnative.android.Korean;' not in text:
            text = re.sub(r'^(package [^;]+;)', r'\1\nimport dev.nxnative.android.Korean;', text, count=1)
        f.write_text(text)
    f = src/'dev/peanuts/ui/Popups.java'
    text = f.read_text().replace('push(kind, text, line == null || line.isEmpty() ? null : line,','push(kind, Korean.s(text), line == null || line.isEmpty() ? null : Korean.s(line),')
    if 'import dev.nxnative.android.Korean;' not in text:
        text = text.replace('package dev.peanuts.ui;','package dev.peanuts.ui;\nimport dev.nxnative.android.Korean;',1)
    f.write_text(text)
    f = src/'dev/nxnative/android/Updater.java'
    text = replace_once(f.read_text(),'    static List<UpdateCheck.Source> sources(Context c) {','    static List<UpdateCheck.Source> sources(Context c) {\n        if (BuildConfig.APPLICATION_ID.equals("dev.nxnative.android.peanutsko2")) return java.util.Collections.singletonList(UpdateCheck.github(UpdateCheck.KOREAN_REPO));')
    text = replace_once(text,'static String version(Context c) { return override(c).getOrDefault("version", BuildConfig.VERSION_NAME); }','static String version(Context c) { return BuildConfig.APPLICATION_ID.equals("dev.nxnative.android.peanutsko2") ? BuildConfig.KO_UPDATE_VERSION : override(c).getOrDefault("version", BuildConfig.VERSION_NAME); }')
    text = text.replace('UpdateCheck.appVersion(dev.nxnative.android.BuildConfig.VERSION_NAME)','UpdateCheck.appVersion(version(app))')
    text = replace_once(text,'    private static void install(Activity a, File apk) {','''    private static void install(Activity a, File apk) {
        if (BuildConfig.APPLICATION_ID.equals("dev.nxnative.android.peanutsko2")) {
            try { dev.peanuts.update.KoreanInstallGuard.check(a, apk); }
            catch (dev.peanuts.update.Problem error) {
                pending = null;
                msg(a, "한글판 업데이트 확인 실패", error.getMessage());
                return;
            }
        }''')
    f.write_text(text)
    f = src/'dev/nxnative/android/UpdateCheck.java'
    text = replace_once(f.read_text(),'    static final String REPO = "igawa6/peanuts-native";','    static final String REPO = "igawa6/peanuts-native";\n    static final String KOREAN_REPO = "sistermeats/PeanutsNative-KO";')
    text = replace_once(text,'            if (BAD_DIGEST.equals(sha256(a.digest))) continue;','''            if (BAD_DIGEST.equals(sha256(a.digest))) continue;
            if (r.source != null && r.source.api.startsWith("https://api.github.com/repos/" + KOREAN_REPO + "/releases?")) {
                if (!a.name.matches("PeanutsNative_[0-9.]+_KO2_v[0-9]+\\\\.apk") || sha256(a.digest) == null) continue;
            }''')
    f.write_text(text)
    # The official BuildConfig contains the exact registry and compatibility values.
    text = config.read_text().replace('/* JADX INFO: loaded from: classes.dex */\n','')
    text = replace_once(text,'APPLICATION_ID = "dev.nxnative.android.peanuts"','APPLICATION_ID = "dev.nxnative.android.peanutsko2"')
    text = replace_once(text,'VERSION_CODE = 200201','VERSION_CODE = 20204')
    text = replace_once(text,'public final class BuildConfig {','public final class BuildConfig {\n    public static final String KO_UPDATE_VERSION = "0.2.2.4";')
    text = replace_once(text,' DM_LSFG_FLOW ',' DM_LSFG_FI016 DM_LSFG_FLOW ')
    (src/'dev/nxnative/android/BuildConfig.java').write_text(text)
    for relative in ['src/main/AndroidManifest.xml', 'src/ondevice/AndroidManifest.xml']:
        f = app/relative
        f.write_text(f.read_text().replace('android:taskAffinity="dev.peanuts.companion"', 'android:taskAffinity="${applicationId}.companion"'))
    # Copy each official asset and native library without modification.
    assets = app/'src/main/assets'
    native = app/'src/main/jniLibs'
    with zipfile.ZipFile(official) as z:
        for entry in z.infolist():
            if entry.is_dir(): continue
            if entry.filename.startswith('assets/'):
                target = assets/entry.filename[len('assets/'):]
            elif entry.filename.startswith('lib/'):
                target = native/entry.filename[len('lib/'):]
            else: continue
            target.parent.mkdir(parents=True,exist_ok=True)
            target.write_bytes(z.read(entry))
    dictionary = json.loads((ROOT/'localization/korean-ui.json').read_text(encoding='utf-8'))
    dictionary.update(json.loads((ROOT/'localization/added-0.2.2.1.json').read_text(encoding='utf-8')))
    (assets/'korean-ui.json').write_text(json.dumps(dictionary, ensure_ascii=False, indent=2)+'\n',encoding='utf-8')
    shutil.copy2(app/'build.gradle',app/'build.upstream.gradle')
    shutil.copy2(ROOT/'tools/frontend.gradle',app/'build.gradle')
    settings = app/'settings.gradle'
    settings.write_text(settings.read_text().replace('google(); mavenCentral()', "google(); maven { url 'https://maven-central.storage-download.googleapis.com/maven2/' }; mavenCentral()"))
    (app/'gradle.properties').write_text('org.gradle.jvmargs=-Xmx3g\nandroid.useAndroidX=true\norg.gradle.workers.max=4\n')
    tests = app/'src/test/java/dev/nxnative/android'
    tests.mkdir(parents=True,exist_ok=True)
    for f in (ROOT/'localization').glob('*Test.java'):
        shutil.copy2(f,tests/f.name)
    for path in (ROOT/'localization').glob('KoreanTransfer*.java'):
        if not path.name.endswith('Test.java'):
            shutil.copy2(path,src/'dev/nxnative/android'/path.name)
    transfer_hooks(app)
    shutil.copytree(ROOT/'tools/dualfg',dest,dirs_exist_ok=True)
    shutil.copy2(ROOT/'KOREAN-BUILD.md',dest/'KOREAN-BUILD.md')
    (app/'gradlew').chmod(0o755)
    return {'display_hooks':modified,'source':str(dest),'translation_entries':len(json.loads((assets/'korean-ui.json').read_text()))}


if __name__ == '__main__':
    p=argparse.ArgumentParser()
    p.add_argument('--upstream',type=Path,required=True)
    p.add_argument('--official-apk',type=Path,required=True)
    p.add_argument('--official-config',type=Path,required=True)
    p.add_argument('--dest',type=Path,required=True)
    a=p.parse_args()
    print(json.dumps(prepare(a.upstream,a.official_apk,a.official_config,a.dest),indent=2))
