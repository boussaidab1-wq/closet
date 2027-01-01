package io.closet.widget;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.json.JSONException;
import org.json.JSONObject;

/** Two small private files: what Closet sent, and the last forecast. */
final class Store {
    static final String OUTFIT = "outfit.json", WEATHER = "weather.json";

    private Store() {}

    static JSONObject read(Context c, String name) {
        try (InputStream in = new FileInputStream(new File(c.getFilesDir(), name))) {
            return new JSONObject(new String(bytes(in, 4 << 20), StandardCharsets.UTF_8));
        } catch (IOException | JSONException e) {
            return null;
        }
    }

    static void write(Context c, String name, String json) throws IOException {
        File tmp = File.createTempFile(name, null, c.getFilesDir());
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(json.getBytes(StandardCharsets.UTF_8));
        }
        if (!tmp.renameTo(new File(c.getFilesDir(), name))) {
            tmp.delete();
            throw new IOException("could not save " + name);
        }
    }

    static byte[] bytes(InputStream in, int max) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        for (int n; (n = in.read(buf)) > 0; ) {
            out.write(buf, 0, n);
            if (out.size() > max) throw new IOException("too big");
        }
        return out.toByteArray();
    }
}
