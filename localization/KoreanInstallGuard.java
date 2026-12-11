package dev.peanuts.update;

import android.content.Context;
import java.io.File;

/** Shares the upstream package/certificate checks with the legacy update fallback. */
public final class KoreanInstallGuard {
    private KoreanInstallGuard() {}
    public static void check(Context context, File apk) throws Problem { Install.check(context, apk); }
}
