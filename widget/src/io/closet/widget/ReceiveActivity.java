package io.closet.widget;

import android.app.Activity;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.widget.Toast;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/** Takes the outfit from Closet (extra "d": base64url JSON), saves it, redraws the widget and closes at once. */
public class ReceiveActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            String d = getIntent().getStringExtra("d");
            if (d == null || d.length() > 1_500_000) throw new IllegalArgumentException("no data");
            String json = new String(Base64.decode(d, Base64.URL_SAFE), StandardCharsets.UTF_8);
            JSONObject o = new JSONObject(json);
            if (o.getInt("v") != 1) throw new IllegalArgumentException("version");
            o.getJSONArray("days");
            Store.write(this, Store.OUTFIT, json);
            ClosetWidget.renderAll(this);
            if (getIntent().hasExtra("hello")) Toast.makeText(this, "Closet is connected to the widget", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Log.w("ClosetWidget", "outfit not saved", e);
        }
        finish();
    }
}
