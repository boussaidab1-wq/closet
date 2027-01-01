package io.closet.widget;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;

/** Opens the Closet web app: the installed one if there is one, else the browser. */
final class Closet {
    static final String URL = "https://boussaidab1-wq.github.io/closet/";

    private Closet() {}

    static Intent open(Context c, String hash) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(URL + hash))
                .addCategory(Intent.CATEGORY_BROWSABLE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        for (ResolveInfo r : c.getPackageManager().queryIntentActivities(i, PackageManager.MATCH_ALL)) {
            // Chrome installs web apps under this package prefix; the query only returns the one that covers Closet's address
            if (r.activityInfo.packageName.startsWith("org.chromium.webapk.")) {
                i.setPackage(r.activityInfo.packageName);
                break;
            }
        }
        return i;
    }
}
