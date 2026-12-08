package vn.linh.doomcalendar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.Log;
import java.io.InputStream;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

final class CalendarWidgetPainter {
    private static final int MAX_PIXELS = 420000;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int RED_HOLIDAY = 0xFFFF5A5F;
    private static final int BLUE_SAT = 0xFF7DD3FC;
    private static final int DIM_DAY = 0x62FFFFFF;
    private static final int DIM_LUNAR = 0xC8FFFFFF;
    private static final Map<String, Bitmap> themeBitmaps = new HashMap<>();

    private CalendarWidgetPainter() {
    }

    static String description(Context c) {
        Calendar now = Calendar.getInstance();
        int dd = now.get(Calendar.DAY_OF_MONTH);
        int mm = now.get(Calendar.MONTH) + 1;
        int yy = now.get(Calendar.YEAR);
        LunarCalendar.LunarDate lunar = LunarCalendar.fromSolar(dd, mm, yy);
        return LunarCalendar.vietnameseWeekday(now) + ", " + dd + "/" + mm + " (" + lunar.shortLabel() + ").";
    }

    private static Bitmap getThemeBitmap(Context context, String assetName) {
        synchronized (themeBitmaps) {
            Bitmap cached = themeBitmaps.get(assetName);
            if (cached != null && !cached.isRecycled()) {
                return cached;
            }
            try (InputStream is = context.getAssets().open(assetName)) {
                Bitmap decoded = BitmapFactory.decodeStream(is);
                if (decoded != null) {
                    themeBitmaps.put(assetName, decoded);
                }
                return decoded;
            } catch (Exception e) {
                Log.w("DoomCalendar", "Failed to load " + assetName, e);
                return null;
            }
        }
    }

    private static void drawMcuWidgetBg(
        Canvas canvas,
        Paint p,
        Context context,
        String assetName,
        float w,
        float h,
        int[] gradColors,
        int scrimColor
    ) {
        RectF bounds = new RectF(0.0f, 0.0f, w, h);
        p.setShader(new LinearGradient(0.0f, 0.0f, w, h, gradColors, null, Shader.TileMode.CLAMP));
        canvas.drawRect(bounds, p);
        p.setShader(null);

        Bitmap bg = getThemeBitmap(context, assetName);
        if (bg != null) {
            float srcScale = Math.max(w / bg.getWidth(), h / bg.getHeight());
            float dw = bg.getWidth() * srcScale;
            float dh = bg.getHeight() * srcScale;
            float dx = (w - dw) * 0.78f;
            float dy = (h - dh) * 0.45f;
            p.setFilterBitmap(true);
            canvas.drawBitmap(bg, (Rect) null, new RectF(dx, dy, dx + dw, dy + dh), p);
            p.setFilterBitmap(false);
        }

        // Light scrim preserving vibrant MCU artwork while softly evening out bright spots
        p.setShader(new LinearGradient(
            0.0f, 0.0f, w, 0.0f,
            new int[]{
                (0x00FFFFFF & scrimColor) | 0x44000000,
                (0x00FFFFFF & scrimColor) | 0x26000000,
                (0x00FFFFFF & scrimColor) | 0x18000000
            },
            new float[]{0.0f, 0.5f, 1.0f},
            Shader.TileMode.CLAMP
        ));
        canvas.drawRect(bounds, p);
        p.setShader(null);
    }

    static Bitmap paint(Context context, int widthDp, int heightDp, String rawTheme, int monthOffset) {
        String theme = CalendarStore.normalizeTheme(rawTheme);
        float baseH = 260.0f;
        float aspect = (widthDp > 0 && heightDp > 0) ? ((float) widthDp / (float) heightDp) : 1.0f;
        aspect = Math.max(0.75f, Math.min(2.2f, aspect));
        float w = baseH * aspect;
        float h = baseH;

        int bmpW = Math.round((float) Math.sqrt(MAX_PIXELS * aspect));
        int bmpH = Math.max(200, Math.round(bmpW / aspect));

        Bitmap bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        float scale = bmpH / h;
        canvas.scale(scale, scale);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        RectF card = new RectF(0.0f, 0.0f, w, h);
        Path clip = new Path();
        clip.addRoundRect(card, 24.0f, 24.0f, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);

        // 1. Background (11 themes: 7 MCU/Doomsday + iOS + Wallpaper + Midnight OLED + DeX Glass)
        int borderColor;
        int accentColor;
        boolean artTheme = true;
        switch (theme) {
            case "doomsday":
                drawMcuWidgetBg(canvas, p, context, "doomsday_widget_bg.webp", w, h,
                    new int[]{0xFF071B1E, 0xFF0C2A32, 0xFF10203A}, 0xFF06161C);
                borderColor = 0x886EE7B7;
                accentColor = 0xFF6EE7B7;
                break;
            case "doom":
                drawMcuWidgetBg(canvas, p, context, "doom_widget_bg.webp", w, h,
                    new int[]{0xFF0B2E20, 0xFF0F3B28, 0xFF185C3E}, 0xFF071E14);
                borderColor = 0x886EE7B7;
                accentColor = 0xFF6EE7B7;
                break;
            case "mcu":
                drawMcuWidgetBg(canvas, p, context, "mcu_widget_bg.webp", w, h,
                    new int[]{0xFF0A1430, 0xFF102046, 0xFF1B336B}, 0xFF081026);
                borderColor = 0x7767E8F9;
                accentColor = 0xFF67E8F9;
                break;
            case "mcu_ironman":
                drawMcuWidgetBg(canvas, p, context, "mcu_ironman_widget_bg.webp", w, h,
                    new int[]{0xFF3A0C12, 0xFF5A1622, 0xFF8C281E}, 0xFF2B080D);
                borderColor = 0x88FCD34D;
                accentColor = 0xFFFCD34D;
                break;
            case "mcu_spiderman":
                drawMcuWidgetBg(canvas, p, context, "mcu_spiderman_widget_bg.webp", w, h,
                    new int[]{0xFF0E3F8A, 0xFF1558B0, 0xFF2B7CE0}, 0xFF0B2554);
                borderColor = 0x88FB7185;
                accentColor = 0xFFFDA4AF;
                break;
            case "mcu_thor":
                drawMcuWidgetBg(canvas, p, context, "mcu_thor_widget_bg.webp", w, h,
                    new int[]{0xFF0A1F44, 0xFF0F2D5E, 0xFF1A4E8F}, 0xFF081A38);
                borderColor = 0x887DD3FC;
                accentColor = 0xFF7DD3FC;
                break;
            case "mcu_strange":
                drawMcuWidgetBg(canvas, p, context, "mcu_strange_widget_bg.webp", w, h,
                    new int[]{0xFF1E0B45, 0xFF2E1065, 0xFF55218A}, 0xFF180838);
                borderColor = 0x88FDBA74;
                accentColor = 0xFFFDBA74;
                break;
            case "wallpaper":
                artTheme = false;
                p.setShader(new LinearGradient(0.0f, 0.0f, w, h,
                    new int[]{0xFF4733A6, 0xFF6B52C7, 0xFF9470D6, 0xFFB888CF},
                    new float[]{0.0f, 0.52f, 0.85f, 1.0f}, Shader.TileMode.CLAMP));
                canvas.drawRect(card, p);
                p.setShader(null);
                borderColor = 0x70FFFFFF;
                accentColor = 0xFFFDE68A;
                break;
            case "midnight":
                artTheme = false;
                p.setShader(new LinearGradient(0.0f, 0.0f, 0.0f, h,
                    new int[]{0xFF23252C, 0xFF1B1D24, 0xFF15171D}, null, Shader.TileMode.CLAMP));
                canvas.drawRect(card, p);
                p.setShader(null);
                borderColor = 0x3DFFFFFF;
                accentColor = 0xFF6EE7B7;
                break;
            case "glass":
                artTheme = false;
                p.setShader(new LinearGradient(0.0f, 0.0f, w, h,
                    new int[]{0xE62E2456, 0xE63D2E6E, 0xE652397A}, null, Shader.TileMode.CLAMP));
                canvas.drawRect(card, p);
                p.setShader(null);
                borderColor = 0x66E9D5FF;
                accentColor = 0xFFFDE68A;
                break;
            case "transparent":
                artTheme = true;
                borderColor = 0x00000000;
                accentColor = 0xFF6EE7B7;
                break;
            case "liquid_glass":
                artTheme = false;
                drawLiquidGlassBg(canvas, p, card, w, h);
                borderColor = 0x00000000;
                accentColor = 0xFFE0F2FE;
                break;
            default:
                artTheme = false;
                p.setShader(new LinearGradient(0.0f, 0.0f, 0.0f, h,
                    new int[]{0xFF1A60B6, 0xFF3586DC, 0xFF5CA3EB}, null, Shader.TileMode.CLAMP));
                canvas.drawRect(card, p);
                p.setShader(null);
                borderColor = 0x55FFFFFF;
                accentColor = 0xFFBAE6FD;
                break;
        }

        // 2. Compute target month & today
        Calendar today = Calendar.getInstance();
        int todayY = today.get(Calendar.YEAR);
        int todayM = today.get(Calendar.MONTH) + 1;
        int todayD = today.get(Calendar.DAY_OF_MONTH);

        Calendar viewCal = Calendar.getInstance();
        viewCal.set(Calendar.DAY_OF_MONTH, 1);
        viewCal.add(Calendar.MONTH, monthOffset);
        int year = viewCal.get(Calendar.YEAR);
        int month = viewCal.get(Calendar.MONTH) + 1;
        int daysInMonth = viewCal.getActualMaximum(Calendar.DAY_OF_MONTH);
        int firstDow = (viewCal.get(Calendar.DAY_OF_WEEK) + 5) % 7;

        Calendar prevCal = (Calendar) viewCal.clone();
        prevCal.add(Calendar.MONTH, -1);
        int prevYear = prevCal.get(Calendar.YEAR);
        int prevMonth = prevCal.get(Calendar.MONTH) + 1;
        int prevMonthDays = prevCal.getActualMaximum(Calendar.DAY_OF_MONTH);

        Calendar nextCal = (Calendar) viewCal.clone();
        nextCal.add(Calendar.MONTH, 1);
        int nextYear = nextCal.get(Calendar.YEAR);
        int nextMonth = nextCal.get(Calendar.MONTH) + 1;

        Map<Integer, Integer> eventColors = CalendarReader.readEventColorsForMonth(context, year, month);
        LunarCalendar.LunarDate todayLunar = LunarCalendar.fromSolar(todayD, todayM, todayY);

        // 3. Clean Header (with crisp halo stroke on artwork themes)
        float padX = 14.0f;
        String headerTitle = "TH" + month + " · " + year;
        drawLeft(canvas, p, headerTitle, padX, 27.0f, 15.0f, WHITE, true, artTheme);

        String lunarBadge = todayLunar.shortLabel();
        drawRight(canvas, p, lunarBadge, w - padX, 26.5f, 11.2f, accentColor, true, artTheme);

        // 4. Weekday header row: T2 T3 T4 T5 T6 T7 CN
        String[] dows = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};
        float gridW = w - padX * 2.0f;
        float colW = gridW / 7.0f;
        float dowY = 47.0f;
        for (int c = 0; c < 7; c++) {
            float cx = padX + colW * (c + 0.5f);
            int dowColor = (c == 6) ? RED_HOLIDAY : (c == 5 ? BLUE_SAT : 0xD8FFFFFF);
            drawCenter(canvas, p, dows[c], cx, dowY, 9.8f, dowColor, true, artTheme);
        }

        // Subtle separator line
        p.clearShadowLayer();
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x28FFFFFF);
        canvas.drawRect(padX, 53.0f, w - padX, 54.0f, p);

        // 5. 6x7 Month Grid
        int totalCells = firstDow + daysInMonth;
        int rows = totalCells <= 35 ? 5 : 6;
        float gridTop = 58.0f;
        float gridBottom = h - 10.0f;
        float rowH = (gridBottom - gridTop) / rows;
        float solarSize = rows == 5 ? 15.0f : 13.8f;
        float lunarSize = rows == 5 ? 9.2f : 8.5f;

        for (int idx = 0; idx < rows * 7; idx++) {
            int row = idx / 7;
            int col = idx % 7;
            float cx = padX + colW * (col + 0.5f);
            float cellTop = gridTop + row * rowH;

            int cellY, cellM, cellD;
            boolean inMonth;
            if (idx < firstDow) {
                inMonth = false;
                cellY = prevYear;
                cellM = prevMonth;
                cellD = prevMonthDays - firstDow + idx + 1;
            } else if (idx >= firstDow + daysInMonth) {
                inMonth = false;
                cellY = nextYear;
                cellM = nextMonth;
                cellD = idx - (firstDow + daysInMonth) + 1;
            } else {
                inMonth = true;
                cellY = year;
                cellM = month;
                cellD = idx - firstDow + 1;
            }

            boolean isToday = inMonth && cellY == todayY && cellM == todayM && cellD == todayD;
            boolean isJpHoliday = JapanHolidays.isHoliday(cellY, cellM, cellD);
            boolean isSunday = (col == 6);
            boolean isSaturday = (col == 5);

            LunarCalendar.LunarDate ld = LunarCalendar.fromSolar(cellD, cellM, cellY);
            String lunarStr = (ld.day == 1) ? (ld.day + "/" + ld.month) : String.valueOf(ld.day);

            // Subtle red-tinted pill behind Japanese National Holidays so they pop unmistakably on any theme
            if (inMonth && isJpHoliday && !isToday) {
                p.clearShadowLayer();
                float boxPadX = Math.max(2.0f, (colW - Math.min(colW - 3.0f, rowH * 0.96f)) * 0.5f);
                RectF holBox = new RectF(
                    padX + col * colW + boxPadX,
                    cellTop + 1.5f,
                    padX + (col + 1) * colW - boxPadX,
                    cellTop + rowH - 2.0f
                );
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x38FF3B30);
                canvas.drawRoundRect(holBox, 7.5f, 7.5f, p);
            }

            // Today highlight
            if (isToday) {
                p.clearShadowLayer();
                float boxPadX = Math.max(2.0f, (colW - Math.min(colW - 3.0f, rowH * 0.96f)) * 0.5f);
                RectF box = new RectF(
                    padX + col * colW + boxPadX,
                    cellTop + 1.0f,
                    padX + (col + 1) * colW - boxPadX,
                    cellTop + rowH - 1.5f
                );
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x38000000);
                canvas.drawRoundRect(box, 8.0f, 8.0f, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.4f);
                p.setColor(WHITE);
                canvas.drawRoundRect(box, 8.0f, 8.0f, p);
            }

            int solarColor;
            if (!inMonth) {
                solarColor = (isJpHoliday || isSunday) ? 0x66FF6B6B : (isSaturday ? 0x667DD3FC : DIM_DAY);
            } else if (isJpHoliday || isSunday) {
                solarColor = RED_HOLIDAY;
            } else if (isSaturday) {
                solarColor = BLUE_SAT;
            } else {
                solarColor = WHITE;
            }

            int lunarColor;
            if (!inMonth) {
                lunarColor = 0x48FFFFFF;
            } else if (ld.day == 1) {
                lunarColor = accentColor;
            } else if (isJpHoliday) {
                lunarColor = 0xEEFF9A9A;
            } else {
                lunarColor = DIM_LUNAR;
            }

            float solarY = cellTop + rowH * 0.48f;
            float lunarY = cellTop + rowH * 0.80f;

            drawCenter(canvas, p, String.valueOf(cellD), cx, solarY, solarSize, solarColor, inMonth, inMonth && artTheme);
            drawCenter(canvas, p, lunarStr, cx, lunarY, lunarSize, lunarColor, ld.day == 1 && inMonth, inMonth && artTheme);

            if (inMonth && eventColors.containsKey(cellD)) {
                p.clearShadowLayer();
                p.setStyle(Paint.Style.FILL);
                p.setColor(eventColors.get(cellD));
                canvas.drawCircle(cx, cellTop + rowH - 3.0f, 1.9f, p);
            }
        }

        // 6. Subtle inner border (or specular Liquid Glass double rim)
        p.clearShadowLayer();
        if ("liquid_glass".equals(theme)) {
            drawLiquidGlassRim(canvas, p, w, h);
        } else if (borderColor != 0) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.2f);
            p.setColor(borderColor);
            canvas.drawRoundRect(new RectF(0.6f, 0.6f, w - 0.6f, h - 0.6f), 23.4f, 23.4f, p);
        }
        canvas.restore();
        return bitmap;
    }

    private static void drawLiquidGlassBg(Canvas canvas, Paint p, RectF card, float w, float h) {
        // Pure neutral translucent glass (no colored blotches, no harsh horizontal band)
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(
            0.0f, 0.0f, w, h,
            new int[]{0x38FFFFFF, 0x20FFFFFF, 0x2CFFFFFF},
            new float[]{0.0f, 0.5f, 1.0f},
            Shader.TileMode.CLAMP
        ));
        canvas.drawRect(card, p);
        // Subtle dark-glass depth layer so white text stays crisp on light pastel wallpapers
        p.setShader(null);
        p.setColor(0x18101420);
        canvas.drawRect(card, p);
    }

    private static void drawLiquidGlassRim(Canvas canvas, Paint p, float w, float h) {
        // Soft inner specular edge refraction (thin 3px feathered rim)
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3.0f);
        p.setShader(new LinearGradient(
            0.0f, 0.0f, w, h,
            new int[]{0x42FFFFFF, 0x08FFFFFF, 0x08FFFFFF, 0x36FFFFFF},
            new float[]{0.0f, 0.30f, 0.72f, 1.0f},
            Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(new RectF(2.0f, 2.0f, w - 2.0f, h - 2.0f), 22.0f, 22.0f, p);
        // Razor-crisp outer iOS 26 glass bevel rim
        p.setStrokeWidth(1.1f);
        p.setShader(new LinearGradient(
            0.0f, 0.0f, w, h,
            new int[]{0xE8FFFFFF, 0x3AFFFFFF, 0x28FFFFFF, 0xC8FFFFFF},
            new float[]{0.0f, 0.32f, 0.68f, 1.0f},
            Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(new RectF(0.6f, 0.6f, w - 0.6f, h - 0.6f), 23.4f, 23.4f, p);
        p.setShader(null);
    }

    private static void drawHaloText(Canvas c, Paint p, String s, float x, float y, float size, int color, boolean medium, boolean halo) {
        p.setTextSize(size);
        p.setLetterSpacing(-0.01f);
        p.setTypeface(Typeface.create(medium ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        if (halo) {
            p.clearShadowLayer();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeWidth(Math.max(1.4f, size * 0.14f));
            p.setColor(0xA6000000);
            c.drawText(s, x, y, p);
            p.setShadowLayer(3.0f, 0.0f, 1.0f, 0xCC000000);
        } else {
            p.setShadowLayer(1.6f, 0.0f, 0.8f, 0x55000000);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawText(s, x, y, p);
    }

    private static void drawLeft(Canvas c, Paint p, String s, float x, float y, float size, int color, boolean medium, boolean halo) {
        drawHaloText(c, p, s, x, y, size, color, medium, halo);
    }

    private static void drawRight(Canvas c, Paint p, String s, float x, float y, float size, int color, boolean medium, boolean halo) {
        p.setTextSize(size);
        p.setLetterSpacing(-0.01f);
        p.setTypeface(Typeface.create(medium ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        drawHaloText(c, p, s, x - p.measureText(s), y, size, color, medium, halo);
    }

    private static void drawCenter(Canvas c, Paint p, String s, float cx, float y, float size, int color, boolean medium, boolean halo) {
        p.setTextSize(size);
        p.setLetterSpacing(-0.01f);
        p.setTypeface(Typeface.create(medium ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        drawHaloText(c, p, s, cx - p.measureText(s) / 2.0f, y, size, color, medium, halo);
    }
}
