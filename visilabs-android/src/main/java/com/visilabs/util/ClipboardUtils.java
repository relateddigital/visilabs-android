package com.visilabs.util;

import android.content.ClipData;
import android.content.ClipDescription;
import android.os.Build;
import android.os.PersistableBundle;

/**
 * Helper for writing coupon / promotion codes to the clipboard.
 * The created clip is flagged as sensitive so that Android 13+ does not show the content
 * in the clipboard preview overlay and keyboards/other surfaces can hide it.
 */
public final class ClipboardUtils {

    // ClipDescription.EXTRA_IS_SENSITIVE (API 33). The raw key is used so the code also
    // compiles and runs safely on older API levels, where the extra is simply ignored.
    private static final String EXTRA_IS_SENSITIVE = "android.content.extra.IS_SENSITIVE";

    private ClipboardUtils() {
    }

    public static ClipData newSensitivePlainText(CharSequence label, CharSequence text) {
        ClipData clip = ClipData.newPlainText(label, text);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                ClipDescription description = clip.getDescription();
                PersistableBundle extras = new PersistableBundle();
                extras.putBoolean(EXTRA_IS_SENSITIVE, true);
                description.setExtras(extras);
            }
        } catch (Exception ignored) {
            // The code is still copied, just without the sensitive flag.
        }
        return clip;
    }
}
