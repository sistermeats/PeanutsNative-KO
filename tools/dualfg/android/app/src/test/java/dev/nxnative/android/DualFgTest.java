package dev.nxnative.android;
import android.app.Application;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import java.util.ArrayList;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,application=Application.class)
public class DualFgTest {
    @Test public void legacyAndIndependentGames() {
        Application c=RuntimeEnvironment.getApplication();
        Lsfg.on(c,null,true);
        assertEquals(1,Lsfg.mode(c,"a"));
        Lsfg.select(c,"a",2);
        assertEquals(2,Lsfg.mode(c,"a"));
        assertEquals(1,Lsfg.mode(c,"b"));
        Lsfg.on(c,"a",false);
        assertEquals(0,Lsfg.mode(c,"a"));
        Lsfg.on(c,"a",true);
        assertEquals(2,Lsfg.mode(c,"a"));
        Lsfg.select(c,"a",0);
        assertEquals(0,Lsfg.mode(c,"a"));
        assertTrue(Lsfg.on(c));
    }
    @Test public void fiWithoutDllAndReturnToLsfg() {
        Application c=RuntimeEnvironment.getApplication();
        Prefs.of(c).edit().putInt("lsfg_mult",4).putInt("lsfg_target",90).commit();
        ArrayList<String> env=new ArrayList<>();
        Lsfg.select(c,"g",2); Lsfg.env(c,"g",env);
        assertTrue(env.contains("DM_LSFG_FI016=1") && env.contains("DM_LSFG=1"));
        assertTrue(env.contains("DM_LSFG_MULT=2") && env.contains("DM_LSFG_TARGET=0"));
        for(String v:env) assertFalse(v.startsWith("DM_LSFG_DLL="));
        env.clear(); Lsfg.select(c,"g",1); Lsfg.env(c,"g",env);
        assertTrue(env.contains("DM_LSFG_FI016=0") && env.contains("DM_LSFG_MULT=4") && env.contains("DM_LSFG_TARGET=90"));
        env.clear(); Lsfg.select(c,"g",0); Lsfg.env(c,"g",env);
        assertTrue(env.contains("DM_LSFG=0"));
    }
}
