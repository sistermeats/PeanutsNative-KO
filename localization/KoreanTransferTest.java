package dev.nxnative.android;

import android.app.Application;
import org.json.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,application=Application.class)
public class KoreanTransferTest {
    private static final String ID="0100000000001000", OTHER="0100000000002000";
    @Before public void load(){Korean.install(RuntimeEnvironment.getApplication());}
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private File data(File folder,String rel,String value) throws Exception {File f=new File(folder,rel);f.getParentFile().mkdirs();Files.write(f.toPath(),value.getBytes(java.nio.charset.StandardCharsets.UTF_8));return f;}
    private String text(File folder,String rel) throws Exception {return new String(Files.readAllBytes(new File(folder,rel).toPath()),java.nio.charset.StandardCharsets.UTF_8);}
    private File archive(String... kinds) throws Exception {
        List<KoreanTransferStore.Group> groups=new ArrayList<>();
        for(String kind:kinds){File f=temp.newFolder();data(f,"nested/data.bin",kind+"-fixture");groups.add(new KoreanTransferStore.Group(kind,ID,f));}
        File zip=temp.newFile();KoreanTransferStore.write(groups,new JSONObject().put("users","fixture"),new FileOutputStream(zip),(d,t)->{});return zip;
    }
    private File change(File zip,String path,String payload) throws Exception {
        File result=temp.newFile();try(ZipFile old=new ZipFile(zip);ZipOutputStream out=new ZipOutputStream(new FileOutputStream(result))){
            Enumeration<? extends ZipEntry> es=old.entries();while(es.hasMoreElements()){
                ZipEntry e=es.nextElement();out.putNextEntry(new ZipEntry(e.getName()));out.write(e.getName().equals(path)?payload.getBytes(java.nio.charset.StandardCharsets.UTF_8):old.getInputStream(e).readAllBytes());out.closeEntry();
            }
        }return result;
    }
    private void rejects(File zip,File dest) throws Exception {
        try{KoreanTransferStore.restore(zip,dest,(d,t)->{},(s,m)->{});fail("Must reject invalid input");}catch(IOException expected){}
        assertFalse(new File(dest,"saves/"+ID).exists());
    }
    @Test public void restoresSavesAndBuildsFromOneArchive() throws Exception {
        File zip=archive("saves","packs"),dest=temp.newFolder();
        KoreanTransferStore.Result r=KoreanTransferStore.restore(zip,dest,(d,t)->{},(s,m)->{});
        assertEquals(2,r.imported);assertEquals(0,r.skipped);
        assertEquals("saves-fixture",text(dest,"saves/"+ID+"/nested/data.bin"));
        assertEquals("packs-fixture",text(dest,"packs/"+ID+"/nested/data.bin"));
    }
    @Test public void neverReplacesExistingSave() throws Exception {
        File zip=archive("saves","packs"),dest=temp.newFolder();data(dest,"saves/"+ID+"/precious.dat","keep-me");
        KoreanTransferStore.Result r=KoreanTransferStore.restore(zip,dest,(d,t)->{},(s,m)->{});
        assertEquals(1,r.skipped);assertEquals(1,r.imported);assertEquals("keep-me",text(dest,"saves/"+ID+"/precious.dat"));
        assertFalse(new File(dest,"saves/"+ID+"/nested/data.bin").exists());
    }
    @Test public void damagedPayloadDoesNotCommitAnyGroup() throws Exception {
        File zip=archive("saves","packs");File bad=change(zip,"data/packs/"+ID+"/nested/data.bin","packs-damaged");rejects(bad,temp.newFolder());
    }
    @Test public void zipSlipAndUnexpectedTopLevelAreRejected() throws Exception {
        File zip=archive("saves");String manifest;
        try(ZipFile z=new ZipFile(zip)){manifest=new String(z.getInputStream(z.getEntry(KoreanTransferStore.MANIFEST)).readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);}
        JSONObject badPath=new JSONObject(manifest);badPath.getJSONArray("files").getJSONObject(0).put("path","data/saves/"+ID+"/../../escape");
        rejects(change(zip,KoreanTransferStore.MANIFEST,badPath.toString()),temp.newFolder());
        assertFalse(new File(temp.getRoot(),"escape").exists());
        JSONObject badKind=new JSONObject(manifest);badKind.getJSONArray("groups").getJSONObject(0).put("kind","keys");
        rejects(change(zip,KoreanTransferStore.MANIFEST,badKind.toString()),temp.newFolder());
    }
    @Test public void validatorFailureLeavesBothOriginalAndTargetUntouched() throws Exception {
        File zip=archive("saves","packs"),dest=temp.newFolder();data(dest,"sentinel.txt","unchanged");
        try{KoreanTransferStore.restore(zip,dest,(d,t)->{},(s,m)->{throw new IOException("Invalid build");});fail();}catch(IOException expected){}
        assertEquals("unchanged",text(dest,"sentinel.txt"));assertFalse(new File(dest,"saves/"+ID).exists());assertFalse(new File(dest,"packs/"+ID).exists());
    }
    @Test public void commitFailureRollsBackNewFoldersOnly() throws Exception {
        File zip=archive("saves","packs"),dest=temp.newFolder();data(dest,"packs","original-file");
        rejects(zip,dest);assertEquals("original-file",text(dest,"packs"));
    }
    @Test public void repeatedImportSkipsCompletedFolders() throws Exception {
        File zip=archive("saves","packs"),dest=temp.newFolder();KoreanTransferStore.restore(zip,dest,(d,t)->{},(s,m)->{});
        KoreanTransferStore.Result r=KoreanTransferStore.restore(zip,dest,(d,t)->{},(s,m)->{});assertEquals(0,r.imported);assertEquals(2,r.skipped);
    }
    @Test public void externalSourceFilesRemainUnmodified() throws Exception {
        File source=temp.newFolder();File f=data(source,"account.bin","original");File zip=temp.newFile();
        KoreanTransferStore.write(Collections.singletonList(new KoreanTransferStore.Group("saves",ID,source)),new JSONObject(),new FileOutputStream(zip),(d,t)->{});
        assertTrue(f.isFile());assertEquals("original",text(source,"account.bin"));
    }
    @Test public void groupRulesExcludeLocksWorkFoldersKeysAndRomFiles() throws Exception {
        assertTrue(KoreanTransferStore.validGroup("saves",ID+"_device"));
        assertTrue(KoreanTransferStore.validGroup("saves",ID+"_user_"+"a".repeat(32)));
        assertFalse(KoreanTransferStore.validGroup("saves",ID+".work"));assertFalse(KoreanTransferStore.validGroup("saves",ID+".lock"));
        assertFalse(KoreanTransferStore.validGroup("keys",ID));assertFalse(KoreanTransferStore.validGroup("packs","../"+ID));
    }
    @Test public void transferGateBlocksAnotherTransferAndLaunchChecks() throws Exception {
        Application app=RuntimeEnvironment.getApplication();
        try(KoreanTransferGate gate=KoreanTransferGate.acquire(app)){assertNotNull(gate);assertTrue(KoreanTransferGate.busy(app));assertNull(KoreanTransferGate.acquire(app));}
        assertFalse(KoreanTransferGate.busy(app));
    }
    @Test public void transferMenuIsPlacedInLibrary() throws Exception {
        assertEquals("library",dev.peanuts.ui.SettingsSections.place("Transfer saves and builds","About").section.key);
        assertEquals("세이브·빌드 한 번에 옮기기",Korean.s("Transfer saves and builds"));
    }
    @Test public void transferRowIsCollectedByTheActualSettingsLayout() throws Exception {
        MainActivity a=Robolectric.buildActivity(MainActivity.class).get();
        org.robolectric.util.ReflectionHelpers.setField(a,"mBase",RuntimeEnvironment.getApplication());
        android.widget.LinearLayout content=new android.widget.LinearLayout(a);content.setOrientation(android.widget.LinearLayout.VERTICAL);
        KoreanTransferActivity.add(a,content);
        java.lang.reflect.Method collect=dev.peanuts.ui.SettingsPage.class.getDeclaredMethod("collect",android.widget.LinearLayout.class);collect.setAccessible(true);
        List<?> items=(List<?>)collect.invoke(null,content);assertEquals(1,items.size());
        java.lang.reflect.Field title=items.get(0).getClass().getDeclaredField("title");title.setAccessible(true);
        assertEquals("Transfer saves and builds",title.get(items.get(0)));
    }
}
