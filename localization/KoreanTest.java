package dev.peanuts.app;
import android.app.Application;
import android.widget.*;
import android.view.View;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=34, application=Application.class, shadows=KoreanTest.PcStorage.class)
public class KoreanTest {
 @org.robolectric.annotation.Implements(android.os.Environment.class)
 public static class PcStorage extends org.robolectric.shadows.ShadowEnvironment {
  // Robolectric 4.14 has no implementation for this permission query. The fixture
  // models a fresh install without all-files permission, not an actual storage mount.
  @org.robolectric.annotation.Implementation protected static boolean isExternalStorageManager(){return false;}
 }
 private static void finishAppearance(View v) {
  v.animate().cancel();v.setAlpha(1f);v.setTranslationY(0f);
  if(v instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)v;for(int i=0;i<g.getChildCount();i++)finishAppearance(g.getChildAt(i));}
 }
 @Before public void load(){Korean.install(RuntimeEnvironment.getApplication());}
 @Test public void newControllerAndTouchLabels(){
  assertEquals("화면 터치 컨트롤러",Korean.s("On-screen controller"));
  assertEquals("콘솔 언어",Korean.s("Console language"));
  assertEquals("세이브 폴더",Korean.s("Saves folder"));
  assertEquals("배치 편집",Korean.s("Edit layout"));
  assertEquals("아래쪽 버튼을 누르세요",Korean.s("Press the bottom button"));
  assertEquals("약하게",Korean.s("Weak"));
  assertEquals("진동으로 찾기",Korean.s("Rumble to find"));
  assertEquals("유리",Korean.s("Glass"));
  assertEquals("controller_layout",Korean.s("controller_layout"));
 }
 @Test public void sheetPreservesSelectionAndTranslatesDisplay() throws Exception {
  Application app=RuntimeEnvironment.getApplication();
  final int[] choice={-1};
  android.app.AlertDialog d=new dev.peanuts.ui.Sheet(app).setTitle("On-screen controller").setItems(new String[]{"Edit layout","Colors"},(dialog,which)->choice[0]=which).setNegativeButton("Cancel",null).create();
  d.show();
  java.lang.reflect.Method walk=Korean.class.getDeclaredMethod("walk",View.class);walk.setAccessible(true);walk.invoke(null,d.getWindow().getDecorView());
  assertEquals("취소",d.getButton(-2).getText().toString());
  d.getListView().performItemClick(d.getListView().getChildAt(0),0,0);
  assertEquals(0,choice[0]);d.dismiss();
 }
 @Test public void mainLabels(){assertEquals("설정",Korean.t("Settings").toString());assertEquals("라이브러리",Korean.t("Library").toString());assertEquals("진동",Korean.t("Rumble").toString());}
 @Test public void overlayPresetsKeepStableIds() throws Exception {
  for(String name:new String[]{"items","tableItems","pillItems"}) {
   java.lang.reflect.Method m=dev.peanuts.overlay.HudSettings.class.getDeclaredMethod(name,String.class);
   m.setAccessible(true);
   java.util.Set<?> ids=(java.util.Set<?>)m.invoke(null,"minimal");
   assertTrue(ids.contains("fps"));assertFalse(ids.contains("power"));
   assertEquals(!name.equals("pillItems"),ids.contains("graph"));
  }
  assertEquals("프레임 시간 그래프",Korean.s("Frame time graph"));
 }
 @Test public void koFrameChoice(){
  assertEquals("fi016",FrameGenChoice.backend(FrameGenChoice.valid(3,true)));
  assertTrue(FrameGenChoice.env(3).contains("DM_FG_BACKEND=fi016"));
  assertArrayEquals(new int[]{0,1,2,3},FrameGenChoice.offered(true));
  assertEquals(Integer.valueOf(3),FrameGenChoice.migrate(java.util.Map.of("lsfg@123",true,"ko_fi016@123",true),true,true).get("fg_choice@123"));
  assertEquals("ZeroFG (내장)",Korean.s(FrameGenChoice.label(1)));
 }
 @Test public void appLabelIsValidKorean(){
  Application app=RuntimeEnvironment.getApplication();
  assertEquals("Peanuts Native 한글 2",app.getApplicationInfo().loadLabel(app.getPackageManager()).toString());
 }
 @Test public void translatedRowsKeepTheirOriginalRouting() throws Exception {
  Application app=RuntimeEnvironment.getApplication();
  Ui.Setting row=new Ui.Setting(app,"📦","Export pack…",v->{});
  java.lang.reflect.Method title=dev.peanuts.ui.SettingsPage.class.getDeclaredMethod("title",View.class);title.setAccessible(true);
  assertEquals("Export pack…",title.invoke(null,row.view));
  dev.peanuts.ui.GameAreas.Place place=dev.peanuts.ui.GameAreas.place((String)title.invoke(null,row.view),null,null);
  assertEquals("files",place.area);
  assertEquals("빌드 팩 내보내기…",((TextView)((LinearLayout)((LinearLayout)row.view).getChildAt(1)).getChildAt(0)).getText().toString());
 }
 @Test public void originalMetadataSurvivesTextViewCopyAndRepeatedTranslation() {
  TextView view=new TextView(RuntimeEnvironment.getApplication());view.setText(Korean.t("Settings"));
  assertEquals("Settings",Korean.original(view.getText()));assertEquals("설정",Korean.t(view.getText()).toString());
 }
 @Test public void preserveTechnicalAndUserValues(){assertEquals("DM_FPS_LIMIT=30",Korean.t("DM_FPS_LIMIT=30"));assertEquals("/storage/emulated/0/내 게임",Korean.t("/storage/emulated/0/내 게임"));assertEquals("0100000000010000",Korean.t("0100000000010000"));}
 @Test public void textAndInputBoundary() throws Exception {
  Application app=RuntimeEnvironment.getApplication();LinearLayout root=new LinearLayout(app);
  TextView text=new TextView(app);text.setText("Settings");root.addView(text);
  EditText input=new EditText(app);input.setText("Settings");input.setHint("Settings");root.addView(input);
  java.lang.reflect.Method walk=Korean.class.getDeclaredMethod("walk",View.class);walk.setAccessible(true);walk.invoke(null,root);
  assertEquals("설정",text.getText().toString());assertEquals("Settings",input.getText().toString());assertEquals("설정",input.getHint().toString());
  walk.invoke(null,root);assertEquals("설정",text.getText().toString());
 }
 @Test public void dialogsTranslate() throws Exception {
  android.app.AlertDialog d=new Korean.Builder(RuntimeEnvironment.getApplication()).setTitle("Settings").setMessage("Library").setPositiveButton("Cancel",null).create();
  d.show();java.lang.reflect.Method walk=Korean.class.getDeclaredMethod("walk",View.class);walk.setAccessible(true);walk.invoke(null,d.getWindow().getDecorView());
  assertEquals("취소",d.getButton(-1).getText().toString());d.dismiss();
 }
 @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) public void launcherScreen() throws Exception {
  // The PC fixture models a single-screen device, without a hardware display context.
  dev.peanuts.PeanutsPrefs.bottomScreen(RuntimeEnvironment.getApplication(),false);
  org.robolectric.android.controller.ActivityController<MainActivity> controller=org.robolectric.Robolectric.buildActivity(MainActivity.class).create();
  MainActivity a=controller.get();
  // ScreensCard queries the activity's display. Associate the PC fixture with
  // Robolectric's default display, as a real attached activity would be.
  android.view.Display display=((android.hardware.display.DisplayManager)a.getSystemService(android.content.Context.DISPLAY_SERVICE)).getDisplay(0);
  org.robolectric.util.ReflectionHelpers.setField(a,"mBase",a.getBaseContext().createDisplayContext(display));
  android.view.View root=a.getWindow().getDecorView();
  java.lang.reflect.Method walk=Korean.class.getDeclaredMethod("walk",View.class);walk.setAccessible(true);
  root.measure(View.MeasureSpec.makeMeasureSpec(1080,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(1920,View.MeasureSpec.EXACTLY));root.layout(0,0,1080,1920);walk.invoke(null,root);
  finishAppearance(root);
  android.graphics.Bitmap bitmap=android.graphics.Bitmap.createBitmap(1080,1920,android.graphics.Bitmap.Config.ARGB_8888);root.draw(new android.graphics.Canvas(bitmap));
  java.io.File dir=new java.io.File(System.getProperty("user.dir"),"../../../ui-check");dir.mkdirs();
  try(java.io.FileOutputStream out=new java.io.FileOutputStream(new java.io.File(dir,"launcher-ko.png"))){bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}
  assertTrue(new java.io.File(dir,"launcher-ko.png").length()>1000);
  java.lang.reflect.Field settings=MainActivity.class.getDeclaredField("settingsPage");settings.setAccessible(true);settings.setBoolean(a,true);
  java.lang.reflect.Method build=MainActivity.class.getDeclaredMethod("build");build.setAccessible(true);build.invoke(a);
  root=a.getWindow().getDecorView();root.measure(View.MeasureSpec.makeMeasureSpec(1080,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(1920,View.MeasureSpec.EXACTLY));root.layout(0,0,1080,1920);walk.invoke(null,root);
  finishAppearance(root);bitmap.eraseColor(android.graphics.Color.WHITE);root.draw(new android.graphics.Canvas(bitmap));
  try(java.io.FileOutputStream out=new java.io.FileOutputStream(new java.io.File(dir,"settings-ko.png"))){bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}
  controller.destroy();
 }
}
