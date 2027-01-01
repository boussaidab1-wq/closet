package io.closet.widget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

/** The setup screen: connect Closet, then place the widget. */
public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        findViewById(R.id.open).setOnClickListener(v -> {
            try {
                startActivity(Closet.open(this, "#widget"));
            } catch (Exception e) {
                Toast.makeText(this, "No browser found to open Closet", Toast.LENGTH_LONG).show();
            }
        });
        findViewById(R.id.pin).setOnClickListener(v -> {
            AppWidgetManager m = getSystemService(AppWidgetManager.class);
            if (!m.isRequestPinAppWidgetSupported()
                    || !m.requestPinAppWidget(new ComponentName(this, ClosetWidget.class), null, null))
                manual();
        });
    }

    private void manual() {
        Toast.makeText(this, "Hold an empty spot on your home screen, tap Widgets, then pick Closet widget", Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean ok = Store.read(this, Store.OUTFIT) != null;
        ((TextView) findViewById(R.id.status)).setText(ok
                ? "Closet is connected. If the second button does nothing, hold an empty spot on your home screen, tap Widgets and pick Closet widget."
                : "Shows your outfit and the weather on your home screen. Connect Closet first, then place the widget.");
    }
}
