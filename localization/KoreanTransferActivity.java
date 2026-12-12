package dev.nxnative.android;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.util.*;

/** Local transfer UI. The legacy app's Android/data is reached only by the PC helper. */
public final class KoreanTransferActivity extends Activity {
    private static final int EXPORT=1,IMPORT=2;
    private volatile boolean working;
    private TextView status;
    private ProgressBar progress;
    private final List<Button> buttons=new ArrayList<>();
    private long progressAt;
    static void add(MainActivity activity,LinearLayout content){
        Ui.Setting row=new Ui.Setting(activity,"📦","Transfer saves and builds",v->activity.startActivity(new Intent(activity,KoreanTransferActivity.class)));
        LinearLayout card=Ui.add(content,Ui.card(activity),8);
        card.addView(row.view);
    }
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);setTitle("세이브·빌드 한 번에 옮기기");
        ScrollView scroll=new ScrollView(this);LinearLayout column=new LinearLayout(this);column.setOrientation(LinearLayout.VERTICAL);int pad=(int)(20*getResources().getDisplayMetrics().density);column.setPadding(pad,pad,pad,pad);scroll.addView(column);setContentView(scroll);
        text(column,"세이브·빌드 한 번에 옮기기",22);
        text(column,"세이브와 빌드 팩을 ZIP 하나로 옮깁니다. 같은 데이터가 이미 있으면 덮어쓰지 않고 건너뜁니다. 게임 실행과 빌드를 모두 종료한 뒤 사용하세요.",16);
        button(column,"전체 내보내기",v->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/zip").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"Peanuts-saves-builds-"+System.currentTimeMillis()+".zip"),EXPORT));
        button(column,"묶음 파일 한 번에 불러오기",v->chooseImport());
        button(column,"기존 한글판에서 가져오는 방법",v->new dev.peanuts.ui.Sheet(this).setTitle("기존 한글판 → 한글 2").setMessage("Android는 다른 앱의 전용 폴더 접근을 막습니다. PC용 일괄 백업 도구로 기존 한글판의 세이브·빌드 묶음을 만든 뒤, 위의 ‘묶음 파일 한 번에 불러오기’에서 선택하세요.\n\n기존 앱은 그대로 보관하세요. 게임 폴더 접근 권한·키·펌웨어·그래픽 설정은 자동 이전되지 않습니다. 새 앱에서 게임 폴더를 한 번 등록하면 가져온 빌드 팩을 찾습니다. 빌드 팩이 새 버전과 맞지 않으면 재빌드가 필요할 수 있습니다.").setPositiveButton("확인",null).show());
        text(column,"게임 원본·NSP/XCI/NUP, 키, 펌웨어, 드라이버는 이 묶음에 포함하지 않습니다. 이전 도구로 만든 ZIP에는 개인 세이브와 게임에서 생성된 빌드가 있으므로 개인 백업으로 보관하세요.",14);
        status=text(column,"준비됨",16);progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(1000);column.addView(progress,new LinearLayout.LayoutParams(-1,-2));
    }
    private TextView text(LinearLayout column,String value,int size){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setPadding(0,12,0,12);column.addView(t);return t;}
    private void button(LinearLayout column,String value,View.OnClickListener listener){Button b=new Button(this);b.setText(value);b.setOnClickListener(listener);column.addView(b,new LinearLayout.LayoutParams(-1,-2));buttons.add(b);}
    private void pickImport(){startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),IMPORT);}
    private void chooseImport(){
        File folder=new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),"Peanuts-Transfer");
        File[] files=folder.listFiles(f->f.isFile() && f.getName().endsWith(".zip"));
        if(files==null || files.length==0){pickImport();return;}
        Arrays.sort(files,Comparator.comparingLong(File::lastModified).reversed());
        String[] names=new String[files.length+1];
        for(int i=0;i<files.length;i++)names[i]=files[i].getName()+String.format(Locale.KOREA," (%.1f MB)",files[i].length()/1048576.0);
        names[files.length]="다른 위치의 ZIP 선택…";
        new dev.peanuts.ui.Sheet(this).setTitle("다운로드 폴더의 이전 묶음").setItems(names,(d,w)->{if(w==files.length)pickImport();else begin(IMPORT,Uri.fromFile(files[w]));}).setNegativeButton("취소",null).show();
    }
    @Override public void onBackPressed(){if(working)Toast.makeText(this,"복사가 끝날 때까지 기다려 주세요",Toast.LENGTH_SHORT).show();else super.onBackPressed();}
    private void update(long done,long total){long now=SystemClock.elapsedRealtime();if(now-progressAt<200 && done!=total)return;progressAt=now;runOnUiThread(()->{progress.setProgress(total==0?0:(int)Math.min(1000,done*1000.0/total));status.setText(String.format(Locale.KOREA,"복사 중: %.1f / %.1f MB",done/1048576.0,total/1048576.0));});}
    private boolean otherWork(){
        ActivityManager am=getSystemService(ActivityManager.class);
        List<ActivityManager.RunningAppProcessInfo> processes=am.getRunningAppProcesses();
        if(processes!=null)for(ActivityManager.RunningAppProcessInfo p:processes)if(p.processName.equals(getPackageName()+":game"))return true;
        for(ActivityManager.RunningServiceInfo s:am.getRunningServices(Integer.MAX_VALUE)){
            String name=s.service.getClassName();
            if(s.service.getPackageName().equals(getPackageName()) && (name.endsWith("PackService") || name.endsWith("BuildService")))return true;
        }
        for(Game g:Game.load(this))if(SaveUi.busy(g.titleId) || SaveUi.gameRunning(this,g))return true;
        return false;
    }
    private List<KoreanTransferStore.Group> groups() throws Exception {
        Map<String,KoreanTransferStore.Group> groups=new LinkedHashMap<>();File root=AppStorage.root(this);
        for(String kind:new String[]{"saves","packs"}){
            File[] folders=new File(root,kind).listFiles();if(folders==null)continue;
            for(File f:folders)if(f.isDirectory() && KoreanTransferStore.validGroup(kind,f.getName()))groups.put(kind+"/"+f.getName(),new KoreanTransferStore.Group(kind,f.getName(),f));
        }
        for(Game g:Game.load(this)){
            File save=Folders.save(this,g);addSave(groups,g.titleId,save);
            File pack=new File(g.packDir);
            if(new File(pack,"pack.tsv").isFile())groups.put("packs/"+g.titleId,new KoreanTransferStore.Group("packs",g.titleId,pack));
        }
        return new ArrayList<>(groups.values());
    }
    private void addSave(Map<String,KoreanTransferStore.Group> out,String id,File base) throws Exception {
        if(base==null)return;
        if(base.isDirectory())out.put("saves/"+id,new KoreanTransferStore.Group("saves",id,base));
        File device=SaveStore.device(base);
        if(device.isDirectory())out.put("saves/"+id+"_device",new KoreanTransferStore.Group("saves",id+"_device",device));
        File[] others=base.getParentFile().listFiles();if(others==null)return;
        for(File f:others)if(f.isDirectory() && f.getName().startsWith(base.getName()+"_user_")){
            String name=id+f.getName().substring(base.getName().length());
            if(KoreanTransferStore.validGroup("saves",name))out.put("saves/"+name,new KoreanTransferStore.Group("saves",name,f));
        }
    }
    private JSONObject metadata() throws Exception {
        JSONArray games=new JSONArray();for(Game g:Game.load(this))games.put(g.toJson());
        return new JSONObject().put("games",games).put("users",Users.format(Users.list(this))).put("source_package",getPackageName()).put("app_version",BuildConfig.VERSION_NAME);
    }
    private List<Users.User> mergedUsers(JSONObject manifest) throws Exception {
        List<Users.User> users=new ArrayList<>(Users.list(this));Set<String> ids=new HashSet<>();for(Users.User u:users)ids.add(u.uid);
        JSONObject metadata=manifest.optJSONObject("metadata");
        List<Users.User> incoming=Users.parse(metadata==null?"":metadata.optString("users",""));
        JSONArray groups=manifest.getJSONArray("groups");
        for(int i=0;i<groups.length();i++){
            JSONObject g=groups.getJSONObject(i);String name=g.getString("name");int at=name.indexOf("_user_");
            if(g.getString("kind").equals("saves") && at>=0){String uid=name.substring(at+6);boolean known=false;for(Users.User u:incoming)known|=u.uid.equals(uid);if(!known)incoming.add(new Users.User(uid,"이전 사용자 "+uid.substring(0,6)));}
        }
        for(Users.User u:incoming)if(ids.add(u.uid))users.add(u);
        if(users.size()>Users.MAX)throw new IOException("이전할 사용자 수가 앱의 지원 범위를 넘습니다. 사용자별 세이브 불러오기를 이용하세요");
        return users;
    }
    private void validate(File stage,JSONObject manifest) throws Exception {
        mergedUsers(manifest);
        File[] packs=new File(stage,"packs").listFiles();if(packs==null)return;
        for(File folder:packs){Pack p=Pack.read(folder);if(!folder.getName().startsWith(p.titleId) || p.simulated || p.unfinishedModule()!=null || (Pack.libraryOf(folder)==null && Pack.libraryVersions(folder).isEmpty()))throw new IOException("완료되지 않았거나 다른 게임의 빌드 팩입니다: "+folder.getName());}
    }
    private String register(JSONObject manifest) throws Exception {
        List<Users.User> users=mergedUsers(manifest);
        if(!Prefs.of(this).edit().putString("users",Users.format(users)).commit())throw new IOException("데이터 복원은 끝났지만 사용자 이름 저장에 실패했습니다");
        JSONObject metadata=manifest.optJSONObject("metadata");JSONArray games=metadata==null?null:metadata.optJSONArray("games");
        int added=0;List<Game> current=Game.load(this);
        if(games!=null)for(int i=0;i<games.length();i++){
            Game g=Game.fromJson(games.getJSONObject(i));boolean duplicate=false;for(Game old:current)duplicate|=old.titleId.equals(g.titleId);
            if(!duplicate && g.titleId.matches("[0-9A-F]{16}") && new File(g.gameDir).exists() && new File(AppStorage.packs(this),g.titleId+"/pack.tsv").isFile()){
                current.add(new Game(g.titleId,g.name,g.gameDir,new File(AppStorage.packs(this),g.titleId).getPath(),g.used));added++;
            }
        }
        if(added>0)Game.save(this,current);
        return "\n게임 목록 추가: "+added+"개. 게임이 보이지 않으면 새 앱에서 게임 폴더를 한 번 등록하세요.";
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(result!=RESULT_OK || data==null || data.getData()==null)return;
        if(request!=IMPORT && request!=EXPORT)return;
        begin(request,data.getData());
    }
    private void begin(int request,Uri uri){
        if(working || otherWork()){new dev.peanuts.ui.Sheet(this).setMessage("게임과 빌드를 모두 종료한 뒤 다시 시도하세요").setPositiveButton("확인",null).show();return;}
        working=true;for(Button b:buttons)b.setEnabled(false);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);status.setText("준비 중…");
        new Thread(()->{
            String message;
            PowerManager.WakeLock wake=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"peanuts:ko-transfer");
            File input=null;
            try(KoreanTransferGate gate=KoreanTransferGate.acquire(this)){
                if(gate==null || otherWork())throw new IOException("다른 작업이 진행 중입니다. 게임과 빌드를 종료하고 다시 시도하세요");
                wake.acquire(30*60*1000L);
                File root=AppStorage.root(this);File[] stale=root.listFiles();if(stale!=null)for(File f:stale)if(f.getName().startsWith(".ko-transfer-"))KoreanTransferStore.remove(f);
                if(request==EXPORT){
                    JSONObject manifest;
                    try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        if(out==null)throw new IOException("ZIP 파일을 만들 수 없습니다");
                        manifest=KoreanTransferStore.write(groups(),metadata(),out,this::update);
                    }
                    message="전체 내보내기 완료\n세이브·빌드 폴더 "+manifest.getJSONArray("groups").length()+"개를 ZIP 하나로 저장했습니다.";
                }else{
                    input=new File(root,".ko-transfer-input-"+UUID.randomUUID()+".zip");
                    try(InputStream in=getContentResolver().openInputStream(uri);OutputStream out=new BufferedOutputStream(new FileOutputStream(input))){
                        if(in==null)throw new IOException("묶음 파일을 열 수 없습니다");byte[] buffer=new byte[1024*1024];int n;
                        while((n=in.read(buffer))!=-1){if(root.getUsableSpace()<KoreanTransferStore.RESERVE+n)throw new IOException("묶음을 읽을 공간이 부족합니다");out.write(buffer,0,n);}
                    }
                    KoreanTransferStore.Result r=KoreanTransferStore.restore(input,root,this::update,this::validate);
                    message="한 번에 불러오기 완료\n복원한 세이브·빌드 폴더: "+r.imported+"개\n기존 데이터가 있어 건너뜀: "+r.skipped+"개"+register(r.manifest)+"\n빌드 버전이 맞지 않으면 실행 시 재빌드 안내가 나올 수 있습니다.";
                }
            }catch(Exception e){message="처리하지 못했습니다\n"+(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage())+"\n원본 앱과 기존 데이터는 보관되어 있습니다. 내보내기 실패 시 완성되지 않은 ZIP은 다시 사용하지 마세요.";}
            finally{if(input!=null)try{KoreanTransferStore.remove(input);}catch(IOException ignored){}if(wake.isHeld())wake.release();}
            final String resultText=message;runOnUiThread(()->{working=false;for(Button b:buttons)b.setEnabled(true);getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);status.setText(resultText);progress.setProgress(0);new dev.peanuts.ui.Sheet(this).setMessage(resultText).setPositiveButton("확인",null).show();});
        },"peanuts-ko-transfer").start();
    }
}
