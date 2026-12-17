package dev.nxnative.android;
import android.app.Application;
import android.content.Context;
import dev.peanuts.bl3.Repair;
import dev.peanuts.ui.GameAreas;
import java.io.File;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=34, application=Application.class)
public class RecoveryTest {
 @Test public void independent() {
  Context a=RuntimeEnvironment.getApplication();
  String x="01009970122E4000",y="01007EF00011E000";
  assertTrue(Repair.enabled(a,x));
  assertFalse(Repair.enabled(a,y));
  Repair.setEnabled(a,y.toLowerCase(Locale.ROOT),true);
  Repair.setEnabled(a,x,false);
  assertTrue(Repair.enabled(a,y));
  assertFalse(Repair.enabled(a,x));
  Repair.setEnabled(a,y,false);
  assertFalse(Repair.enabled(a,y));
 }
 @Test public void isolated() throws Exception {
  Context a=RuntimeEnvironment.getApplication();
  var ctor=Repair.class.getDeclaredConstructor(Context.class,String.class);
  ctor.setAccessible(true);
  var base=Repair.class.getDeclaredField("base");
  base.setAccessible(true);
  Set<File> paths=new HashSet<>();
  for(String row:BuildConfig.NX_PROFILES.split("\n")){
   String id=row.split("\t")[0];
   if(id.isEmpty())continue;
   assertTrue(id,Repair.valid(id));
   File f=(File)base.get(ctor.newInstance(a,id));
   assertTrue(paths.add(f));
   assertEquals(id,f.getParentFile().getName());
   assertEquals(BuildConfig.NX_DMSH_VK_CHAIN,f.getName());
  }
  assertTrue(paths.size()>100);
  assertFalse(Repair.valid("../../../../data"));
  assertFalse(Repair.valid(null));
 }
 @Test public void graphics() {
  assertEquals(GameAreas.GRAPHICS,GameAreas.place("셰이더 자동 복구 (실험적)",null,null).area);
 }
 @Test public void disabled() {
  android.app.Activity a=org.robolectric.Robolectric.buildActivity(android.app.Activity.class).setup().get();
  List<String> env=new ArrayList<>(Arrays.asList("DM_VK_SHLIB_MODS=keep","PN_SHADER_RECOVERY_DIR=unexpected"));
  Repair.enable(a,"01007EF00011E000",env);
  assertEquals(Collections.singletonList("DM_VK_SHLIB_MODS=keep"),env);
 }
}