package io.closet.widget;

import android.content.Context;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** Forecast for one day, read the same way as Closet's dayWeather(). */
final class Weather {
    int max, min, rain, code;
    boolean hasMin = true;

    static Weather of(Context c, JSONObject outfit, JSONObject day, String k) {
        JSONObject sent = day == null ? null : day.optJSONObject("w");
        if (sent != null && sent.optBoolean("man")) return sent(sent);
        try {
            Weather w = forecast(outfit, Store.read(c, Store.WEATHER), k);
            if (w != null) return w;
        } catch (Exception e) {
            // fall through to what Closet sent
        }
        return sent == null ? null : sent(sent);
    }

    private static Weather sent(JSONObject s) {
        Weather w = new Weather();
        w.max = s.optInt("max");
        w.hasMin = s.has("min");
        w.min = s.optInt("min");
        w.rain = s.optInt("rain");
        w.code = s.optInt("code", 3);
        return w;
    }

    private static Weather forecast(JSONObject o, JSONObject f, String k) throws Exception {
        if (o == null || f == null || !key(o).equals(f.optString("key"))) return null;
        JSONObject daily = f.getJSONObject("daily"), hourly = f.getJSONObject("hourly");
        JSONArray days = daily.getJSONArray("time");
        int d = -1;
        for (int i = 0; i < days.length(); i++) if (days.getString(i).equals(k)) d = i;
        if (d < 0) return null;
        Weather w = new Weather();
        w.max = (int) Math.round(daily.getJSONArray("temperature_2m_max").getDouble(d));
        w.min = (int) Math.round(daily.getJSONArray("temperature_2m_min").getDouble(d));
        int from = o.optInt("m", 8), to = o.optInt("l", 17);
        JSONArray times = hourly.getJSONArray("time"), codes = hourly.getJSONArray("weather_code"),
                prob = hourly.getJSONArray("precipitation_probability"), mms = hourly.getJSONArray("precipitation");
        Map<Integer, Integer> seen = new HashMap<>();
        double mm = 0;
        for (int i = 0; i < times.length(); i++) {
            String t = times.getString(i);
            int h = Integer.parseInt(t.substring(11, 13));
            if (!t.startsWith(k) || h < from || h > to) continue;
            w.rain = Math.max(w.rain, prob.optInt(i, 0));
            mm += mms.optDouble(i, 0);
            if (!codes.isNull(i)) seen.merge(codes.getInt(i), 1, Integer::sum);
        }
        if (mm >= .5) w.rain = Math.max(w.rain, 60);
        // describe the working day: rain or worse if it lasts two hours, else the most common sky
        int wet = -1, common = -1;
        for (int c : seen.keySet()) {
            int n = seen.get(c);
            if (common < 0 || n > seen.get(common)) common = c;
            if (c >= 51 && (wet < 0 || n > seen.get(wet))) wet = c;
        }
        w.code = wet >= 0 && seen.get(wet) >= 2 ? wet : common >= 0 ? common : daily.getJSONArray("weather_code").optInt(d, 3);
        return w;
    }

    private static String key(JSONObject o) {
        return o.optString("lat") + "," + o.optString("lon");
    }

    /** Gets a new forecast if the last one is over 50 minutes old. Runs off the main thread. */
    static void refresh(Context c) throws Exception {
        JSONObject o = Store.read(c, Store.OUTFIT);
        if (o == null || !o.has("lat") || !o.has("lon")) return;
        JSONObject old = Store.read(c, Store.WEATHER);
        long now = System.currentTimeMillis();
        if (old != null && key(o).equals(old.optString("key")) && Math.abs(now - old.optLong("at")) < 50 * 60_000L) return;
        URL u = new URL(String.format(Locale.US, "https://api.open-meteo.com/v1/forecast?latitude=%.3f&longitude=%.3f"
                + "&hourly=precipitation_probability,precipitation,weather_code"
                + "&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=6", o.getDouble("lat"), o.getDouble("lon")));
        HttpURLConnection h = (HttpURLConnection) u.openConnection();
        h.setConnectTimeout(4000);
        h.setReadTimeout(4000);
        try (InputStream in = h.getInputStream()) {
            if (h.getResponseCode() != 200) throw new IOException("HTTP " + h.getResponseCode());
            JSONObject f = new JSONObject(new String(Store.bytes(in, 1 << 20), StandardCharsets.UTF_8));
            f.getJSONObject("daily");
            f.getJSONObject("hourly");
            Store.write(c, Store.WEATHER, f.put("key", key(o)).put("at", now).toString());
        } finally {
            h.disconnect();
        }
    }

    int icon() {
        return code <= 1 ? R.drawable.wx_sun : code == 2 ? R.drawable.wx_part : code == 3 ? R.drawable.wx_cloud
                : code <= 48 ? R.drawable.wx_fog : code >= 95 ? R.drawable.wx_storm
                : code >= 71 && code <= 77 || code == 85 || code == 86 ? R.drawable.wx_snow : R.drawable.wx_rain;
    }

    String text() {
        switch (code) {
            case 0: return "Clear";
            case 1: return "Mostly clear";
            case 2: return "Partly cloudy";
            case 3: return "Overcast";
            case 45: case 48: return "Fog";
            case 51: return "Light drizzle";
            case 53: return "Drizzle";
            case 55: return "Heavy drizzle";
            case 56: case 57: return "Freezing drizzle";
            case 61: return "Light rain";
            case 63: return "Rain";
            case 65: return "Heavy rain";
            case 66: case 67: return "Freezing rain";
            case 71: return "Light snow";
            case 73: return "Snow";
            case 75: return "Heavy snow";
            case 77: return "Snow grains";
            case 80: case 81: return "Showers";
            case 82: return "Heavy showers";
            case 85: case 86: return "Snow showers";
            default: return code >= 95 ? "Thunderstorm" : "";
        }
    }
}
