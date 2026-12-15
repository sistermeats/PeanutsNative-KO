package dev.peanuts.bl3;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;
import java.io.*;
import java.nio.file.Files;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import dalvik.system.BaseDexClassLoader;

public final class Repair {
    private static final String TAG="BL3r4";
    private static final String VER="3387dcaa24c95de4";
    private final Context app;
    private final File base, raw;
    private Repair(Context app) {
        this.app=app;
        base=new File(app.getFilesDir(),"bl3-repair-r4");
        raw=new File(base,"raw");
    }
    public static void enable(Activity a, java.util.List<String> env) {
        env.removeIf(v -> v.startsWith("PN_SHADER_RECOVERY_DIR="));
        for (String line : env) if ("PN_BL3_REPAIR=0".equals(line)) return;
        try {
            String path=start(a);
            if (path==null) return;
            env.add("PN_SHADER_RECOVERY_DIR="+path);
            File extra=new File(path,"extra.lib");
            if (!extra.isFile()) return;
            String mods="";
            for (String line : env) if (line.startsWith("DM_VK_SHLIB_MODS=")) mods=line.substring("DM_VK_SHLIB_MODS=".length());
            env.add("DM_VK_SHLIB_MODS="+(mods.isEmpty()?"":mods+":")+extra.getPath());
        } catch (RuntimeException e) {
            Log.e(TAG,"Unable to enable shader recovery",e);
        }
    }
    private static String start(Activity a) {
        Repair job=new Repair(a.getApplicationContext());
        if (!job.raw.isDirectory() && !job.raw.mkdirs()) return null;
        Thread w=new Thread(job::watch, "BL3-shader-repair");
        w.setDaemon(true);
        w.start();
        return job.base.getAbsolutePath();
    }
    private void note(String s) {
        Log.i(TAG,s);
        new Handler(Looper.getMainLooper()).post(()->Toast.makeText(app,s,Toast.LENGTH_LONG).show());
    }
    private void unpack(String asset, File dir) throws Exception {
        String prefix=dir.getCanonicalPath()+File.separator;
        byte[] buf=new byte[65536];
        try(ZipInputStream stream=new ZipInputStream(new BufferedInputStream(app.getAssets().open("pack/"+asset+".zip")))) {
            ZipEntry e;
            while ((e=stream.getNextEntry())!=null) {
                File f=new File(dir,e.getName());
                if(!f.getCanonicalPath().startsWith(prefix)) throw new IOException("Invalid archive entry");
                if(e.isDirectory()){ f.mkdirs(); continue; }
                f.getParentFile().mkdirs();
                try(FileOutputStream out=new FileOutputStream(f)) {
                    int n;
                    while((n=stream.read(buf))>0) out.write(buf,0,n);
                }
            }
        }
    }
    private int build() throws Exception {
        if(base.getUsableSpace()<384L*1024*1024) throw new IOException("Low storage");
        File home=new File(app.getFilesDir(),"pack/"+VER);
        if(!new File(home,"python/bin/nxpack_worker").isFile() || !new File(home,"repo/dm/peanuts/mods/mod_shaders.py").isFile()) {
            home=new File(base,"tools-"+VER);
            File ready=new File(home,"ready");
            if(!ready.isFile()) {
                unpack("python",new File(home,"python"));
                unpack("tools",new File(home,"repo"));
                ready.createNewFile();
            }
        }
        String lib=((BaseDexClassLoader)app.getClassLoader()).findLibrary("python3.14");
        if(lib==null) throw new IOException("Missing packer runtime");
        File script=new File(base,"repair.py");
        try(InputStream src=app.getAssets().open("bl3_repair.py")) {
            Files.copy(src,script.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        ProcessBuilder b=new ProcessBuilder("/system/bin/linker64", new File(home,"python/bin/nxpack_worker").getPath(),
              "-I","-X","utf8",script.getPath(),home.getPath(),base.getPath());
        b.directory(base);
        Map<String,String> e=b.environment();
        e.clear();
        e.put("PATH","/system/bin"); e.put("HOME",base.getPath()); e.put("ANDROID_ROOT","/system"); e.put("ANDROID_DATA","/data");
        e.put("LD_LIBRARY_PATH",new File(lib).getParent()); e.put("NXPACK_PYHOME",new File(home,"python").getPath());
        e.put("TMPDIR",app.getCacheDir().getPath()); e.put("XLATE","libdmsh_xlate.so"); e.put("SPIRV_VAL","libSPIRV-Tools-shared.so");
        e.put("DMSH_VK_SPVN","0");
        b.redirectErrorStream(true).redirectOutput(new File(base,"build.log"));
        Process p=b.start();
        p.getOutputStream().close();
        return p.waitFor();
    }
    private void watch() {
        try {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
            File lib=new File(base,"extra.lib"), stamp=new File(base,"count");
            int done=0;
            if(lib.isFile()) {
                Log.i(TAG,"Found supplemental library");
                if(stamp.isFile()) try(DataInputStream f=new DataInputStream(new FileInputStream(stamp))) {done=f.readInt();} catch(IOException ignored) {}
            }
            int last=0,quiet=0;
            for (;;) {
                Thread.sleep(2500);
                String[] names=raw.list((dir,name)->name.endsWith(".ctl"));
                if(names==null || names.length<=done) continue;
                if(last!=names.length) {last=names.length; quiet=0; continue;}
                if(++quiet<2) continue;
                note("보더랜드 3 추가 셰이더 변환 중입니다. 게임을 켜 두세요.");
                int r=build();
                if(r!=0 || !lib.isFile()) throw new IOException("worker exit "+r);
                done=last;
                try(DataOutputStream f=new DataOutputStream(new FileOutputStream(stamp))) {f.writeInt(done);}
                note("추가 셰이더 준비 완료. 다음 게임 실행부터 적용됩니다.");
            }
        } catch(Exception ex) {
            Log.e(TAG,"shader build",ex);
            note("보더랜드 3 셰이더 변환 실패. 기존 빌드를 유지합니다.");
        }
    }
}
