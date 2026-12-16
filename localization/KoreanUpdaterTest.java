package dev.nxnative.android;

import android.app.Application;
import dev.peanuts.update.ApkCheck;
import dev.peanuts.update.Problem;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import java.util.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,application=Application.class)
public class KoreanUpdaterTest {
    private final UpdateCheck.Source source=UpdateCheck.github(UpdateCheck.KOREAN_REPO);
    private final String digest="sha256:"+"a".repeat(64);
    private UpdateCheck.Asset asset(String name,String sha) {
        return new UpdateCheck.Asset(name,"https://github.com/sistermeats/PeanutsNative-KO/releases/download/v0.2.2.1/"+name,36000000,sha);
    }
    private UpdateCheck.Release release(String tag,UpdateCheck.Asset... assets) {
        return new UpdateCheck.Release(tag,false,false,"한글판 수정",Arrays.asList(assets),source);
    }
    @Test public void onlyKoreanDistributionIsConfigured() {
        Application app=RuntimeEnvironment.getApplication();
        List<UpdateCheck.Source> sources=Updater.sources(app);
        assertEquals(1,sources.size());
        assertEquals("https://api.github.com/repos/sistermeats/PeanutsNative-KO/releases?per_page=10",sources.get(0).api);
        assertTrue(Updater.available(app));
    }
    @Test public void updateRevisionDoesNotChangeBuildKitVersion() {
        assertEquals("0.2.2.1",BuildConfig.VERSION_NAME);
        assertEquals("0.2.2.1",Updater.version(RuntimeEnvironment.getApplication()));
    }
    @Test public void updatePageShowsTheKoreanRevisionClearly() throws Exception {
        Korean.install(RuntimeEnvironment.getApplication());
        java.lang.reflect.Method have=dev.peanuts.ui.UpdatePage.class.getDeclaredMethod("have");have.setAccessible(true);
        assertTrue(have.invoke(null).toString().contains(BuildConfig.KO_UPDATE_VERSION));
        assertEquals("최신 버전입니다.",Korean.s("You have the newest version"));
        assertEquals("0.2.2.1",BuildConfig.VERSION_NAME);
    }
    @Test public void revisionWithinSameUpstreamVersionIsOffered() {
        UpdateCheck.Release r=release("v0.2.2.1",asset("PeanutsNative_0.2.2.1_KO2_v1.apk",digest));
        assertNotNull(UpdateCheck.pick(Collections.singletonList(r),UpdateCheck.appVersion("0.2.0.4")));
        assertNull(UpdateCheck.pick(Collections.singletonList(r),UpdateCheck.appVersion("0.2.2.1")));
    }
    @Test public void upstreamApkIsNotChosenEvenIfUploadedBesideKoreanApk() {
        UpdateCheck.Asset ko=asset("PeanutsNative_0.2.2.1_KO2_v1.apk",digest);
        UpdateCheck.Release r=release("v0.2.2.1",asset("PeanutsNative-0.2.2.1.apk",digest),ko);
        assertSame(ko,UpdateCheck.apk(r));
    }
    @Test public void koreanFeedRequiresSha256AndHttps() {
        assertNull(UpdateCheck.apk(release("v0.2.2.1",asset("PeanutsNative_0.2.2.1_KO2_v1.apk",null))));
        assertNull(UpdateCheck.apk(release("v0.2.2.1",asset("PeanutsNative_0.2.2.1_KO2_v1.apk","sha256:bad"))));
        UpdateCheck.Asset insecure=new UpdateCheck.Asset("PeanutsNative_0.2.2.1_KO2_v1.apk","http://github.com/example.apk",10,digest);
        assertNull(UpdateCheck.apk(release("v0.2.2.1",insecure)));
    }
    @Test public void unsignedCandidateIsNeverOfferedAsAnUpdate() {
        assertNull(UpdateCheck.apk(release("v0.2.2.1",asset("PeanutsNative_0.2.2.1_KO2_v1_unsigned.apk",digest))));
        assertNull(UpdateCheck.apk(release("v0.2.2.1",asset("PeanutsNative_0.2.2.1_KO2_v1_preview.apk",digest))));
    }
    @Test public void standaloneFeedRejectsLegacyKoreanApks() {
        assertEquals("dev.nxnative.android.peanutsko2",BuildConfig.APPLICATION_ID);
        assertNull(UpdateCheck.apk(release("v0.2.2.1",asset("PeanutsNative_0.2.2.1_KO_v3.apk",digest))));
        assertNull(UpdateCheck.apk(release("v0.2.2.1",asset("PeanutsNative_0.1.11_KO_v1.apk",digest))));
    }
    @Test public void legacyInstalledPackageCannotAcceptStandaloneApk() throws Exception {
        try {
            ApkCheck.check(new ApkCheck.Facts("dev.nxnative.android.peanutsko2",20003,Collections.singleton("new-cert")),
                    new ApkCheck.Facts("dev.nxnative.android.peanutsko",11101,Collections.singleton("old-cert")));
            fail("The standalone app must not replace the legacy app");
        } catch(Problem e) { assertEquals(Problem.Why.OTHER_APP,e.why); }
    }
    private void rejected(ApkCheck.Facts candidate,Problem.Why reason) throws Exception {
        try {
            ApkCheck.check(candidate,new ApkCheck.Facts("dev.nxnative.android.peanutsko2",20003,Collections.singleton("ko-cert")));
            fail("Candidate must be rejected");
        } catch(Problem e) { assertEquals(reason,e.why); }
    }
    @Test public void installRejectsOtherPackageCertificateAndDowngrade() throws Exception {
        rejected(new ApkCheck.Facts("dev.nxnative.android.peanuts",20201,Collections.singleton("ko-cert")),Problem.Why.OTHER_APP);
        rejected(new ApkCheck.Facts("dev.nxnative.android.peanutsko2",20201,Collections.singleton("upstream-cert")),Problem.Why.OTHER_SIGNER);
        rejected(new ApkCheck.Facts("dev.nxnative.android.peanutsko2",20002,Collections.singleton("ko-cert")),Problem.Why.OLDER);
    }
    @Test public void sameKoreanPackageAndSignerCanUpdate() throws Exception {
        ApkCheck.check(new ApkCheck.Facts("dev.nxnative.android.peanutsko2",20201,Collections.singleton("ko-cert")),
                new ApkCheck.Facts("dev.nxnative.android.peanutsko2",20003,Collections.singleton("ko-cert")));
    }
}
