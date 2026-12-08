package vn.linh.doomcalendar;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.ContentUris;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Calendar;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final int REQ_CALENDAR = 21;
    private LinearLayout root;
    private WebView web;

    public static int themeBgColor(String theme) {
        switch (CalendarStore.normalizeTheme(theme)) {
            case "wallpaper":
                return Color.rgb(91, 71, 194);
            case "mcu":
                return Color.rgb(16, 32, 70);
            case "mcu_ironman":
                return Color.rgb(92, 22, 24);
            case "mcu_spiderman":
                return Color.rgb(28, 46, 102);
            case "mcu_thor":
                return Color.rgb(18, 52, 92);
            case "mcu_strange":
                return Color.rgb(52, 26, 78);
            case "doom":
                return Color.rgb(15, 59, 40);
            case "doomsday":
                return Color.rgb(12, 34, 42);
            case "midnight":
                return Color.rgb(20, 22, 28);
            case "glass":
                return Color.rgb(46, 36, 86);
            case "transparent":
                return Color.rgb(18, 24, 38);
            case "liquid_glass":
                return Color.rgb(24, 34, 54);
            default:
                return Color.rgb(27, 100, 186);
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Intent launch = getIntent();
        if (launch != null && launch.hasExtra(CalendarWidget.EXTRA_THEME)) {
            CalendarStore.setTheme(this, launch.getStringExtra(CalendarWidget.EXTRA_THEME));
        }
        int bg = themeBgColor(CalendarStore.getTheme(this));

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            } else {
                v.setPadding(
                    insets.getSystemWindowInsetLeft(),
                    insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(),
                    insets.getSystemWindowInsetBottom()
                );
            }
            return insets;
        });

        web = new WebView(this);
        root.addView(web, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f));
        setContentView(root);

        web.setBackgroundColor(bg);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(true);
        web.getSettings().setAllowContentAccess(false);
        web.addJavascriptInterface(new Bridge(), "Native");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                view.evaluateJavascript("if(window.refreshAll) refreshAll();", null);
            }
        });

        try (InputStream input = getAssets().open("calendar.html")) {
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = input.read(buf)) != -1) {
                body.write(buf, 0, n);
            }
            web.loadDataWithBaseURL(
                "file:///android_asset/",
                body.toString("UTF-8"),
                "text/html",
                "UTF-8",
                null
            );
        } catch (Exception e) {
            Toast.makeText(this, "Không mở được giao diện Lịch", Toast.LENGTH_LONG).show();
        }

        if (!CalendarReader.hasPermission(this)) {
            requestPermissions(new String[]{"android.permission.READ_CALENDAR"}, REQ_CALENDAR);
        }
        CalendarWidget.render(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) {
            web.onResume();
            web.evaluateJavascript("if(window.refreshAll) refreshAll();", null);
        }
        CalendarWidget.render(this);
    }

    @Override
    protected void onPause() {
        if (web != null) {
            web.onPause();
        }
        super.onPause();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_CALENDAR) {
            CalendarWidget.render(this);
            if (web != null) {
                web.evaluateJavascript("if(window.refreshAll) refreshAll();", null);
            }
            if (grantResults == null || grantResults.length == 0 || grantResults[0] != 0) {
                Toast.makeText(this, "Bạn có thể cấp quyền Lịch trong Cài đặt bất cứ lúc nào.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void pinWidget() {
        AppWidgetManager m = AppWidgetManager.getInstance(this);
        if (m.isRequestPinAppWidgetSupported()) {
            m.requestPinAppWidget(new ComponentName(this, CalendarWidget.class), null, null);
        } else {
            Toast.makeText(this, "Nhấn giữ màn hình chính / DeX → Widget → Doom Calendar 4×2.", Toast.LENGTH_LONG).show();
        }
    }

    private void openSystemCalendar() {
        try {
            Uri.Builder builder = CalendarContract.CONTENT_URI.buildUpon();
            builder.appendPath("time");
            ContentUris.appendId(builder, System.currentTimeMillis());
            startActivity(new Intent(Intent.ACTION_VIEW).setData(builder.build()));
        } catch (Exception e) {
            Toast.makeText(this, "Không tìm thấy ứng dụng Lịch mặc định.", Toast.LENGTH_SHORT).show();
        }
    }

    final class Bridge {
        @JavascriptInterface
        public String getTheme() {
            return CalendarStore.getTheme(MainActivity.this);
        }

        @JavascriptInterface
        public void setTheme(final String theme) {
            runOnUiThread(() -> {
                CalendarStore.setTheme(MainActivity.this, theme);
                String normalized = CalendarStore.getTheme(MainActivity.this);
                CalendarWidget.syncSingleWidgetTheme(MainActivity.this, normalized);
                int bg = themeBgColor(normalized);
                root.setBackgroundColor(bg);
                web.setBackgroundColor(bg);
                CalendarWidget.render(MainActivity.this);
            });
        }

        @JavascriptInterface
        public boolean hasCalendarPermission() {
            return CalendarReader.hasPermission(MainActivity.this);
        }

        @JavascriptInterface
        public void requestCalendarPermission() {
            runOnUiThread(() -> requestPermissions(new String[]{"android.permission.READ_CALENDAR"}, REQ_CALENDAR));
        }

        @JavascriptInterface
        public String getEventsJson() {
            return CalendarReader.toJsonArray(CalendarReader.readUpcoming(MainActivity.this, 31, 40)).toString();
        }

        @JavascriptInterface
        public String getLunarForMonth(int year, int month) {
            JSONArray arr = new JSONArray();
            Calendar cal = Calendar.getInstance();
            cal.set(year, month - 1, 1);
            int days = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
            for (int d = 1; d <= days; d++) {
                LunarCalendar.LunarDate l = LunarCalendar.fromSolar(d, month, year);
                String jpHoliday = JapanHolidays.getHolidayName(year, month, d);
                try {
                    arr.put(new JSONObject()
                        .put("d", d)
                        .put("ld", l.day)
                        .put("lm", l.month)
                        .put("leap", l.leap)
                        .put("short", l.day == 1 ? (l.day + "/" + l.month) : String.valueOf(l.day))
                        .put("full", l.fullLabel())
                        .put("holiday", jpHoliday == null ? "" : jpHoliday));
                } catch (Exception ignored) {
                }
            }
            return arr.toString();
        }

        @JavascriptInterface
        public void pinWidget() {
            runOnUiThread(MainActivity.this::pinWidget);
        }

        @JavascriptInterface
        public void openSystemCalendar() {
            runOnUiThread(MainActivity.this::openSystemCalendar);
        }

        @JavascriptInterface
        public void refreshWidget() {
            runOnUiThread(() -> {
                CalendarWidget.render(MainActivity.this);
                Toast.makeText(MainActivity.this, "Đã làm mới widget Lịch", Toast.LENGTH_SHORT).show();
            });
        }
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.removeJavascriptInterface("Native");
            web.destroy();
        }
        super.onDestroy();
    }
}
