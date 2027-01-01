package io.closet.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.RemoteViews;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

public class ClosetWidget extends AppWidgetProvider {
    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        renderAll(c);
        PendingResult done = goAsync();
        Context app = c.getApplicationContext();
        new Thread(() -> {
            try {
                Weather.refresh(app);
                renderAll(app);
            } catch (Exception e) {
                Log.w("ClosetWidget", "no new forecast", e);
            } finally {
                if (done != null) done.finish();
            }
        }).start();
    }

    @Override
    public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle options) {
        m.updateAppWidget(id, render(c, options, Calendar.getInstance()));
    }

    static void renderAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (int id : m.getAppWidgetIds(new ComponentName(c, ClosetWidget.class)))
            m.updateAppWidget(id, render(c, m.getAppWidgetOptions(id), Calendar.getInstance()));
    }

    static String key(Calendar d) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d.getTime());
    }

    private static boolean work(Calendar d) {
        int g = d.get(Calendar.DAY_OF_WEEK);
        return g != Calendar.SATURDAY && g != Calendar.SUNDAY;
    }

    private static JSONObject day(JSONObject o, String k) {
        JSONArray days = o == null ? null : o.optJSONArray("days");
        for (int i = 0; days != null && i < days.length(); i++) {
            JSONObject d = days.optJSONObject(i);
            if (d != null && k.equals(d.optString("k"))) return d;
        }
        return null;
    }

    static RemoteViews render(Context c, Bundle size, Calendar now) {
        JSONObject o = Store.read(c, Store.OUTFIT);
        // same day choice as Closet: today, or the next work day in the evening, on a day off, or from 2 PM once today's outfit is logged
        Calendar d = (Calendar) now.clone();
        JSONObject day = day(o, key(d));
        int hour = now.get(Calendar.HOUR_OF_DAY);
        boolean worn = day != null && day.optBoolean("worn");
        String label = "Today";
        if (!work(d) || hour >= (o == null ? 19 : o.optInt("e", 19)) || worn && hour >= 14) {
            int ahead = 0;
            do {
                d.add(Calendar.DAY_OF_MONTH, 1);
                ahead++;
            } while (!work(d));
            day = day(o, key(d));
            worn = false;
            label = ahead == 1 ? "Tomorrow" : new SimpleDateFormat("EEEE", Locale.ENGLISH).format(d.getTime());
        }

        int w = size == null ? 0 : size.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
        int h = size == null ? 0 : size.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
        if (w <= 0) w = 340;
        if (h <= 0) h = 150;
        boolean tall = h >= 210;
        RemoteViews v = new RemoteViews(c.getPackageName(), tall ? R.layout.widget_tall : R.layout.widget);
        v.setTextViewText(R.id.day, worn ? label + " · worn" : label);

        Weather x = Weather.of(c, o, day, key(d));
        v.setViewVisibility(R.id.wx, x == null ? View.GONE : View.VISIBLE);
        v.setViewVisibility(R.id.cond, x == null ? View.GONE : View.VISIBLE);
        v.setViewVisibility(R.id.low, x == null ? View.GONE : View.VISIBLE);
        if (x != null) {
            v.setTextViewText(R.id.max, x.max + "°");
            v.setTextViewText(R.id.cond, x.text());
            v.setTextViewText(R.id.low, (x.hasMin ? "Low " + x.min + "°" : "") + (x.rain >= 40 ? (x.hasMin ? " · " : "") + "☔ " + x.rain + "%" : ""));
            v.setImageViewResource(R.id.icon, x.icon());
        }

        float dp = Math.min(3f, c.getResources().getDisplayMetrics().density);
        int pw = Math.round((tall ? w - 16 : w - 120) * dp), ph = Math.round((tall ? h - 60 : h - 16) * dp);
        Bitmap pic = null;
        JSONObject ids = day == null ? null : day.optJSONObject("ids"), pieces = o == null ? null : o.optJSONObject("pieces");
        if (ids != null && pieces != null) pic = Picture.draw(pieces, ids, Math.max(80, Math.min(pw, 1200)), Math.max(80, Math.min(ph, 1500)));
        v.setViewVisibility(R.id.outfit, pic == null ? View.GONE : View.VISIBLE);
        v.setViewVisibility(R.id.msg, pic == null ? View.VISIBLE : View.GONE);
        if (pic != null) v.setImageViewBitmap(R.id.outfit, pic);
        else v.setTextViewText(R.id.msg, c.getString(o == null ? R.string.set_up : R.string.no_outfit));

        v.setOnClickPendingIntent(android.R.id.background, PendingIntent.getActivity(c, 0,
                Closet.open(c, o == null ? "#widget" : "#today"), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        return v;
    }
}
