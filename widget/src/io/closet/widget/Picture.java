package io.closet.widget;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.Base64;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;

/**
 * Draws the outfit for the space there is. Same rules as the picture in Closet: nothing overlaps or is cut, every top
 * piece has the same height, trousers are longer, shoes stand beside the trousers at the hem.
 */
final class Picture {
    private static final float GAP = .05f, SHOES = .5f;

    private Picture() {}

    static Bitmap draw(JSONObject pieces, JSONObject ids, int w, int h) {
        List<Bitmap> up = new ArrayList<>();
        for (String r : new String[] {"top", "layer", "outer"}) {
            Bitmap b = piece(pieces, ids, r);
            if (b != null) up.add(b);
        }
        Bitmap bot = piece(pieces, ids, "bottom"), shoes = piece(pieces, ids, "shoes");
        if (up.isEmpty() && bot == null) return null;
        float pad = Math.min(w, h) * .05f, W = w - 2 * pad, H = h - 2 * pad;
        // sizes for a top height of 1
        float ups = 0;
        for (Bitmap b : up) ups += ar(b);
        ups += GAP * Math.max(0, up.size() - 1);
        // side by side: trousers 1.2x the top, so the tops stay large in a low widget
        float row = ups + GAP + 1.2f * low(bot, shoes);
        float sRow = Math.min(W / row, H / 1.2f);
        // stacked as worn: trousers 1.45x the top
        float stackW = Math.max(ups, 1.45f * low(bot, shoes));
        float sStack = Math.min(W / stackW, H / (1 + GAP + 1.45f));

        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        if (sRow >= sStack && w > 1.5f * h) {
            float x = (w - row * sRow) / 2, tr = 1.2f * sRow, y = (h - tr) / 2;
            x = tops(c, up, x, y + (tr - sRow) / 2, sRow);
            lower(c, bot, shoes, x, y, tr);
        } else {
            float y = (h - (1 + GAP + 1.45f) * sStack) / 2, tr = 1.45f * sStack;
            tops(c, up, (w - ups * sStack) / 2, y, sStack);
            lower(c, bot, shoes, (w - low(bot, shoes) * tr) / 2, y + (1 + GAP) * sStack, tr);
        }
        return out;
    }

    private static float tops(Canvas c, List<Bitmap> up, float x, float y, float h) {
        for (Bitmap b : up) {
            put(c, b, x, y, h);
            x += (ar(b) + GAP) * h;
        }
        return x;
    }

    private static void lower(Canvas c, Bitmap bot, Bitmap shoes, float x, float y, float h) {
        if (bot != null) {
            put(c, bot, x, y, h);
            x += (ar(bot) + GAP) * h;
        }
        if (shoes != null) put(c, shoes, x, y + h * (1 - shoeH(shoes)), h * shoeH(shoes));
    }

    /** Width of trousers plus shoes for a trouser height of 1. */
    private static float low(Bitmap bot, Bitmap shoes) {
        return (bot == null ? 0 : ar(bot) + (shoes == null ? 0 : GAP)) + (shoes == null ? 0 : ar(shoes) * shoeH(shoes));
    }

    /** Shoe height for a trouser height of 1: the longer side is half the trousers, seen from the side or from above. */
    private static float shoeH(Bitmap b) {
        return SHOES / Math.max(1, ar(b));
    }

    private static void put(Canvas c, Bitmap b, float x, float y, float h) {
        c.drawBitmap(b, null, new RectF(x, y, x + h * ar(b), y + h), new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
    }

    private static float ar(Bitmap b) {
        return (float) b.getWidth() / b.getHeight();
    }

    private static Bitmap piece(JSONObject pieces, JSONObject ids, String role) {
        String data = pieces.optString(ids.optString(role));
        if (data.isEmpty()) return null;
        try {
            byte[] raw = Base64.decode(data, Base64.DEFAULT);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
            if (o.outWidth < 1 || o.outHeight < 1 || o.outWidth > 2000 || o.outHeight > 2000) return null;
            return BitmapFactory.decodeByteArray(raw, 0, raw.length);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
