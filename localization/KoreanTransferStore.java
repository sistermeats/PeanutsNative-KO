package dev.nxnative.android;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;

/** Private, local save/pack transfer. Never replaces an existing destination. */
final class KoreanTransferStore {
    static final String FORMAT = "peanuts-transfer-1", MANIFEST = "peanuts-transfer.json";
    static final int MAX_FILES = 200000, MAX_MANIFEST = 32 * 1024 * 1024;
    static final long RESERVE = 128L * 1024 * 1024;
    interface Progress { void update(long done, long total); }
    interface Validator { void check(File stagedRoot, JSONObject manifest) throws Exception; }
    static final class Group {
        final String kind, name; final File folder;
        Group(String kind, String name, File folder) throws IOException {
            if (!validGroup(kind,name)) throw new IOException("허용하지 않는 데이터 폴더: " + kind + "/" + name);
            this.kind=kind;this.name=name;this.folder=folder;
        }
        String key(){return kind+"/"+name;}
    }
    static final class Result {
        final int imported, skipped; final JSONObject manifest;
        Result(int imported,int skipped,JSONObject manifest){this.imported=imported;this.skipped=skipped;this.manifest=manifest;}
    }
    static boolean validGroup(String kind,String name) {
        return "packs".equals(kind) ? name.matches("[0-9A-F]{16}(?:-mod-[a-zA-Z0-9_-]+)?")
                : "saves".equals(kind) && name.matches("[0-9A-F]{16}(?:_device|_user_[0-9a-f]{32})?");
    }
    static boolean safe(String name) {
        if(name==null || name.isEmpty() || name.startsWith("/") || name.indexOf('\\')>=0 || name.indexOf(':')>=0 || name.indexOf('\0')>=0)return false;
        for(String part:name.split("/",-1))if(part.isEmpty() || part.equals(".") || part.equals(".."))return false;
        return true;
    }
    static File inside(File root,String relative) throws IOException {
        if(!safe(relative))throw new IOException("안전하지 않은 파일 경로");
        File f=new File(root,relative);
        if(!f.getCanonicalPath().startsWith(root.getCanonicalPath()+File.separator))throw new IOException("폴더 밖의 파일은 처리하지 않습니다");
        return f;
    }
    private static String hex(byte[] value){StringBuilder s=new StringBuilder();for(byte b:value)s.append(String.format(Locale.ROOT,"%02x",b&255));return s.toString();}
    private static MessageDigest digest(){try{return MessageDigest.getInstance("SHA-256");}catch(Exception e){throw new AssertionError(e);}}
    private static void list(File root,File dir,Map<String,File> files) throws IOException {
        if(Files.isSymbolicLink(dir.toPath()))throw new IOException("심볼릭 링크는 옮기지 않습니다");
        File[] children=dir.listFiles();if(children==null)throw new IOException("폴더를 읽을 수 없습니다: "+dir.getName());
        Arrays.sort(children,Comparator.comparing(File::getName));
        for(File f:children){
            if(Files.isSymbolicLink(f.toPath()) || !f.getCanonicalPath().startsWith(root.getCanonicalPath()+File.separator))throw new IOException("폴더 밖의 링크는 옮기지 않습니다");
            if(f.isDirectory())list(root,f,files);
            else if(f.isFile()){
                String rel=root.toPath().relativize(f.toPath()).toString().replace(File.separatorChar,'/');
                if(!safe(rel))throw new IOException("안전하지 않은 파일 이름");
                files.put(rel,f);if(files.size()>MAX_FILES)throw new IOException("묶음 파일 수가 너무 많습니다");
            }else throw new IOException("일반 파일만 옮길 수 있습니다");
        }
    }
    static JSONObject write(List<Group> groups,JSONObject metadata,OutputStream output,Progress progress) throws Exception {
        Map<String,File> files=new LinkedHashMap<>();JSONArray groupRows=new JSONArray();Set<String> keys=new HashSet<>();
        for(Group g:groups){
            if(!keys.add(g.key()))throw new IOException("중복된 데이터 폴더");
            Map<String,File> part=new LinkedHashMap<>();list(g.folder,g.folder,part);
            if(part.isEmpty())continue;
            groupRows.put(new JSONObject().put("kind",g.kind).put("name",g.name));
            for(Map.Entry<String,File> e:part.entrySet())files.put("data/"+g.key()+"/"+e.getKey(),e.getValue());
        }
        if(files.isEmpty())throw new IOException("옮길 세이브나 빌드 팩이 없습니다");
        if(files.size()>MAX_FILES)throw new IOException("묶음 파일 수가 너무 많습니다");
        long total=0;for(File f:files.values())total=Math.addExact(total,f.length());
        JSONArray rows=new JSONArray();long done=0;byte[] buffer=new byte[1024*1024];
        try(ZipOutputStream zip=new ZipOutputStream(output)){
            zip.setLevel(0); // Streaming large builds avoids recompression stalls.
            for(Map.Entry<String,File> e:files.entrySet()){
                File f=e.getValue();long size=f.length(),stamp=f.lastModified(),read=0;MessageDigest hash=digest();
                zip.putNextEntry(new ZipEntry(e.getKey()));
                try(InputStream in=new BufferedInputStream(new FileInputStream(f))){int n;while((n=in.read(buffer))!=-1){zip.write(buffer,0,n);hash.update(buffer,0,n);read+=n;done+=n;progress.update(done,total);}}
                zip.closeEntry();
                if(read!=size || f.length()!=size || f.lastModified()!=stamp)throw new IOException("복사 중 원본이 바뀌었습니다. 게임과 빌드를 종료하고 다시 시도하세요");
                rows.put(new JSONObject().put("path",e.getKey()).put("size",size).put("sha256",hex(hash.digest())));
            }
            JSONObject manifest=new JSONObject().put("format",FORMAT).put("groups",groupRows).put("files",rows).put("metadata",metadata).put("bytes",total);
            byte[] bytes=manifest.toString().getBytes(StandardCharsets.UTF_8);
            if(bytes.length>MAX_MANIFEST)throw new IOException("묶음 목록이 너무 큽니다");
            zip.putNextEntry(new ZipEntry(MANIFEST));zip.write(bytes);zip.closeEntry();
            return manifest;
        }
    }
    static JSONObject inspect(File archive) throws Exception {
        try(ZipFile zip=new ZipFile(archive)){
            ZipEntry entry=zip.getEntry(MANIFEST);
            if(entry==null || entry.getSize()<0 || entry.getSize()>MAX_MANIFEST)throw new IOException("세이브·빌드 통합 묶음이 아닙니다");
            byte[] b;try(InputStream in=zip.getInputStream(entry);ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1){if(out.size()+n>MAX_MANIFEST)throw new IOException("묶음 목록이 너무 큽니다");out.write(buffer,0,n);}b=out.toByteArray();
            }
            if(b.length>MAX_MANIFEST)throw new IOException("묶음 목록이 너무 큽니다");
            JSONObject manifest=new JSONObject(new String(b,StandardCharsets.UTF_8));
            validate(zip,manifest);return manifest;
        }
    }
    private static Map<String,JSONObject> validate(ZipFile zip,JSONObject manifest) throws Exception {
        if(!FORMAT.equals(manifest.getString("format")))throw new IOException("지원하지 않는 통합 묶음 형식입니다");
        JSONArray groups=manifest.getJSONArray("groups"),rows=manifest.getJSONArray("files");
        if(rows.length()==0 || rows.length()>MAX_FILES)throw new IOException("묶음 파일 수가 올바르지 않습니다");
        Set<String> allowed=new HashSet<>(),used=new HashSet<>();
        for(int i=0;i<groups.length();i++){
            JSONObject g=groups.getJSONObject(i);String kind=g.getString("kind"),name=g.getString("name");
            if(!validGroup(kind,name) || !allowed.add(kind+"/"+name))throw new IOException("올바르지 않거나 중복된 데이터 폴더");
        }
        Map<String,JSONObject> expected=new LinkedHashMap<>();long sum=0;
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.getJSONObject(i);String path=row.getString("path");
            if(!safe(path))throw new IOException("안전하지 않은 묶음 경로");
            String[] p=path.split("/",4);
            if(p.length!=4 || !p[0].equals("data") || !allowed.contains(p[1]+"/"+p[2]) || expected.put(path,row)!=null)throw new IOException("묶음 경로가 목록과 다릅니다");
            used.add(p[1]+"/"+p[2]);long size=row.getLong("size");
            if(size<0 || !row.getString("sha256").matches("[0-9a-f]{64}"))throw new IOException("크기 또는 검증값이 올바르지 않습니다");
            sum=Math.addExact(sum,size);
        }
        if(!used.equals(allowed) || sum!=manifest.getLong("bytes"))throw new IOException("묶음 목록의 크기나 폴더가 다릅니다");
        Set<String> seen=new HashSet<>();Enumeration<? extends ZipEntry> entries=zip.entries();
        while(entries.hasMoreElements()){
            ZipEntry entry=entries.nextElement();String name=entry.getName();
            if(!seen.add(name))throw new IOException("ZIP에 중복된 파일 이름이 있습니다");
            if(name.equals(MANIFEST))continue;
            JSONObject row=expected.get(name);
            if(row==null || entry.isDirectory() || entry.getSize()!=row.getLong("size"))throw new IOException("목록에 없거나 크기가 다른 ZIP 파일");
        }
        if(seen.size()!=expected.size()+1)throw new IOException("묶음에 빠진 파일이 있습니다");
        return expected;
    }
    static Result restore(File archive,File root,Progress progress,Validator validator) throws Exception {
        JSONObject manifest=inspect(archive);long total=manifest.getLong("bytes");
        if(total>Math.max(0,root.getUsableSpace()-RESERVE))throw new IOException("임시 복원 공간이 부족합니다. 묶음 크기만큼의 여유 공간이 더 필요합니다");
        File stage=new File(root,".ko-transfer-"+UUID.randomUUID());
        if(!stage.mkdirs())throw new IOException("임시 폴더를 만들 수 없습니다");
        List<File[]> committed=new ArrayList<>();int skipped=0;
        try(ZipFile zip=new ZipFile(archive)){
            Map<String,JSONObject> expected=validate(zip,manifest);long done=0;byte[] buffer=new byte[1024*1024];
            for(Map.Entry<String,JSONObject> item:expected.entrySet()){
                File file=inside(stage,item.getKey().substring(5));
                if(!file.getParentFile().isDirectory() && !file.getParentFile().mkdirs())throw new IOException("임시 폴더 생성 실패");
                long size=item.getValue().getLong("size"),read=0;MessageDigest hash=digest();
                try(InputStream in=zip.getInputStream(zip.getEntry(item.getKey()));OutputStream out=new BufferedOutputStream(new FileOutputStream(file))){
                    int n;while((n=in.read(buffer))!=-1){read+=n;if(read>size)throw new IOException("ZIP 파일이 목록보다 큽니다");out.write(buffer,0,n);hash.update(buffer,0,n);done+=n;progress.update(done,total);}
                }
                if(read!=size || !hex(hash.digest()).equals(item.getValue().getString("sha256")))throw new IOException("파일 검증 실패. 원본 데이터는 변경하지 않았습니다");
            }
            validator.check(stage,manifest); // Every pack and user is checked before the first commit.
            JSONArray groups=manifest.getJSONArray("groups");
            for(int i=0;i<groups.length();i++){
                JSONObject g=groups.getJSONObject(i);String key=g.getString("kind")+"/"+g.getString("name");
                File target=inside(root,key),source=inside(stage,key);
                if(target.exists()){skipped++;continue;}
                if(!target.getParentFile().isDirectory() && !target.getParentFile().mkdirs())throw new IOException("대상 폴더 생성 실패");
                if(!source.renameTo(target))throw new IOException("데이터 폴더를 옮길 수 없습니다");
                committed.add(new File[]{target,source});
            }
            return new Result(committed.size(),skipped,manifest);
        }catch(Exception e){
            boolean rolledBack=true;
            for(int i=committed.size()-1;i>=0;i--){File[] p=committed.get(i);rolledBack &= p[0].renameTo(p[1]);}
            if(!rolledBack)throw new IOException("일부 새 폴더가 이미 복원되었습니다. 기존 데이터는 유지됩니다. 다시 불러오면 완료된 폴더는 건너뜁니다",e);
            throw e;
        }finally{remove(stage);}
    }
    static void remove(File ownStage) throws IOException {
        if(!ownStage.exists())return;
        if(Files.isSymbolicLink(ownStage.toPath()))throw new IOException("임시 폴더에 링크가 있습니다");
        if(ownStage.isDirectory()){File[] children=ownStage.listFiles();if(children==null)throw new IOException("임시 폴더를 읽을 수 없습니다");for(File f:children)remove(f);}
        if(!ownStage.delete())throw new IOException("임시 파일을 정리하지 못했습니다: "+ownStage.getName());
    }
}
