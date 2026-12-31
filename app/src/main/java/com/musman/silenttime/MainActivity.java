package com.musman.silenttime;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;
import java.util.Calendar;
import java.io.*;
import java.net.*;
import org.json.*;
public class MainActivity extends Activity {
    static final String[] OPTIONS = {"5 minute", "10 minute", "15 minute", "20 minute", "30 minute", "45 minute", "60 minute", "90 minute", "120 minute", "150 minute", "180 minute", "240 minute", "300 minute", "360 minute", "420 minute"};
    static final int[] VALUES = {5, 10, 15, 20, 30, 45, 60, 90, 120, 150, 180, 240, 300, 360, 420, 500};

    SharedPreferences prefs;
    LinearLayout list;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("silent", MODE_PRIVATE);

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 50, 40, 50);
        root.setBackgroundColor(Color.parseColor("#1B1035"));
        scroll.addView(root);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("Silent Time");
        title.setTextSize(32);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("10 waqt, har waqt 7 ghante tak silent");
        sub.setTextColor(Color.parseColor("#C9B8FF"));
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 10, 0, 30);
        root.addView(sub);

        Button perm = new Button(this);
        perm.setText("Silent ki ijazat dein");
        perm.setOnClickListener(v -> {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (!nm.isNotificationPolicyAccessGranted()) {
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
            } else {
                Toast.makeText(this, "Ijazat mil gayi hai", Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(perm);
        Button namaz = new Button(this);
        namaz.setText("5 Namaz - Kehror Pakka / Bahawalpur");
        namaz.setOnClickListener(v -> showPrayers());
        root.addView(namaz);
                Button city = new Button(this);
        boolean bwp = getSharedPreferences("silent", MODE_PRIVATE).getBoolean("cityBwp", false);
        city.setText(bwp ? "City: Bahawalpur" : "City: Kehror Pakka");
        city.setOnClickListener(v -> {
            boolean now = getSharedPreferences("silent", MODE_PRIVATE).getBoolean("cityBwp", false);
            getSharedPreferences("silent", MODE_PRIVATE).edit().putBoolean("cityBwp", !now).apply();
            scheduleAll(this);
            recreate();
        });
        root.addView(city);
                Button quran = new Button(this);
        quran.setText("قرآن پاک");
        quran.setOnClickListener(v -> showQuranOffline());
        root.addView(quran);
                Button taj = new Button(this);
        taj.setText("تجویدی قرآن 16 لائن");
        taj.setOnClickListener(v -> showTajPdf());
        root.addView(taj);
        
                applyPrayerTimes(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);
        buildSlots();
        scheduleAll(this);
        
    }
        void showQuran() {
        android.webkit.WebView w = new android.webkit.WebView(this);
        w.getSettings().setJavaScriptEnabled(true);
        w.getSettings().setDomStorageEnabled(true);
                    w.getSettings().setCacheMode(android.webkit.WebSettings.LOAD_CACHE_ELSE_NETWORK);
        w.setWebViewClient(new android.webkit.WebViewClient());
        setContentView(w);
        w.loadUrl("https://tajweediquran.com/");
        }
        void showQuranOffline() {
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(32, 32, 32, 32);
        sv.addView(box);
            Button back = new Button(this);
back.setText("← واپس");
back.setOnClickListener(v -> recreate());
box.addView(back);
        TextView title = new TextView(this);
        title.setText("قرآن پاک");
        title.setTextSize(28);
        box.addView(title);
        TextView status = new TextView(this);
        status.setText("لوڈ ہو رہا ہے...");
        status.setTextSize(18);
        box.addView(status);
        setContentView(sv);
        new Thread(() -> {
            try {
                File fa = new File(getFilesDir(), "quran_ar.json");
                File fu = new File(getFilesDir(), "quran_ur.json");
                if (!fa.exists() || fa.length() < 100000) {
                    runOnUiThread(() -> status.setText("پہلی بار قرآن ڈاؤن لوڈ ہو رہا ہے، انٹرنیٹ آن رکھو..."));
                    download("https://api.alquran.cloud/v1/quran/quran-uthmani", fa);
                }
                if (!fu.exists() || fu.length() < 100000) {
                    download("https://api.alquran.cloud/v1/quran/ur.jalandhry", fu);
                }
                JSONArray ar = readJson(fa).getJSONObject("data").getJSONArray("surahs");
                JSONArray ur = readJson(fu).getJSONObject("data").getJSONArray("surahs");
                runOnUiThread(() -> {
                    status.setText("سورت منتخب کرو");
                    for (int i = 0; i < ar.length(); i++) {
                        final int idx = i;
                        try {
                            JSONObject s = ar.getJSONObject(i);
                            Button b = new Button(this);
                            b.setText((i + 1) + ". " + s.getString("name") + "  (" + s.getString("englishName") + ")");
                            b.setTextSize(18);
                            b.setOnClickListener(v -> showSurah(ar, ur, idx));
                            box.addView(b);
                        } catch (Exception e) {}
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> status.setText("ڈاؤن لوڈ نہیں ہوا۔ انٹرنیٹ آن کر کے دوبارہ کوشش کرو۔"));
            }
        }).start();
    }

    void download(String url, File out) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(30000);
        c.setReadTimeout(60000);
        InputStream in = c.getInputStream();
        FileOutputStream fos = new FileOutputStream(out);
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
        fos.close();
        in.close();
    }

    JSONObject readJson(File f) throws Exception {
        FileInputStream in = new FileInputStream(f);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return new JSONObject(bos.toString("UTF-8"));
    }
        void showSurah(JSONArray ar, JSONArray ur, int idx) {
        try {
            JSONObject sa = ar.getJSONObject(idx);
            JSONObject su = ur.getJSONObject(idx);
            JSONArray aa = sa.getJSONArray("ayahs");
            JSONArray au = su.getJSONArray("ayahs");
            ScrollView sv = new ScrollView(this);
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(32, 32, 32, 32);
            sv.addView(box);
            Button back = new Button(this);
            back.setText("← سورتوں کی فہرست");
            back.setOnClickListener(v -> showQuranOffline());
            box.addView(back);
            TextView title = new TextView(this);
            title.setText((idx + 1) + ". " + sa.getString("name"));
            title.setTextSize(28);
            box.addView(title);
            for (int i = 0; i < aa.length(); i++) {
                JSONObject a = aa.getJSONObject(i);
                TextView tv = new TextView(this);
                tv.setText(a.getString("text") + " ﴿" + a.getInt("numberInSurah") + "﴾");
                tv.setTextSize(26);
                tv.setPadding(0, 24, 0, 8);
                tv.setTextAlignment(android.view.View.TEXT_ALIGNMENT_TEXT_END);
                box.addView(tv);
                if (i < au.length()) {
                    TextView tu = new TextView(this);
                    tu.setText(au.getJSONObject(i).getString("text"));
                    tu.setTextSize(18);
                    tu.setPadding(0, 0, 0, 24);
                    tu.setTextAlignment(android.view.View.TEXT_ALIGNMENT_TEXT_END);
                    box.addView(tu);
                }
            }
            setContentView(sv);
        } catch (Exception e) {}
        }
    
    void showPrayers() {
        String s = "Kehror Pakka\n" + prayerText(29.62, 71.25)
                + "\n\nBahawalpur\n" + prayerText(29.40, 71.68);
        new android.app.AlertDialog.Builder(this)
                .setTitle("5 Namaz ke Auqaat")
                .setMessage(s)
                .setPositiveButton("Theek hai", null)
                .show();
    }

    String prayerText(double lat, double lng) {
        double[] t = prayerTimes(lat, lng);
        String[] n = {"Fajr", "Zuhr", "Asr", "Maghrib", "Isha"};
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 5; i++) {
            int m = (int) Math.round(t[i]);
            int h = m / 60, mm = m % 60;
            String ap = h >= 12 ? "PM" : "AM";
            int h12 = h % 12; if (h12 == 0) h12 = 12;
            b.append(n[i]).append(": ").append(h12).append(":")
             .append(mm < 10 ? "0" : "").append(mm).append(" ").append(ap);
            if (i < 4) b.append("\n");
        }
        return b.toString();
    }
        double[] prayerTimes(double lat, double lng) {
            int doy = Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
        double g = 2 * Math.PI / 365.0 * (doy - 1);
        double eq = 229.18 * (0.000075 + 0.001868 * Math.cos(g)
                - 0.032077 * Math.sin(g) - 0.014615 * Math.cos(2 * g)
                - 0.040849 * Math.sin(2 * g));
        double decl = 0.006918 - 0.399912 * Math.cos(g)
                + 0.070257 * Math.sin(g) - 0.006758 * Math.cos(2 * g)
                + 0.000907 * Math.sin(2 * g) - 0.002697 * Math.cos(3 * g)
                + 0.00148 * Math.sin(3 * g);
        double noon = 720 - 4 * lng - eq + 300;
        double la = Math.toRadians(lat);
        double fajr = noon - 4 * hourAngle(la, decl, -18);
        double maghrib = noon + 4 * hourAngle(la, decl, -0.833);
        double isha = noon + 4 * hourAngle(la, decl, -18);
        double asrAlt = Math.toDegrees(Math.atan(1.0 /
                (2 + Math.tan(Math.abs(la - decl)))));
        double asr = noon + 4 * hourAngle(la, decl, asrAlt);
        return new double[]{fajr, noon + 5, asr, maghrib, isha};
    }

    double hourAngle(double la, double decl, double altDeg) {
        double a = Math.toRadians(altDeg);
        double c = (Math.sin(a) - Math.sin(la) * Math.sin(decl))
                / (Math.cos(la) * Math.cos(decl));
        if (c < -1) c = -1; if (c > 1) c = 1;
        return Math.toDegrees(Math.acos(c));
    }
    
    void buildSlots() {
        list.removeAllViews();
        for (int i = 0; i < 10; i++) {
            final int slot = i;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(30, 25, 30, 25);
            card.setBackgroundColor(Color.parseColor("#2A1B52"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 25, 0, 0);
            card.setLayoutParams(lp);

            Switch sw = new Switch(this);
                    sw.setText(prefs.getString("title" + i, "Waqt " + (i + 1)));
            sw.setTextSize(20);
            sw.setTextColor(Color.WHITE);
            sw.setChecked(prefs.getBoolean("on" + i, false));
            sw.setOnCheckedChangeListener((v, checked) -> {
                prefs.edit().putBoolean("on" + slot, checked).apply();
                scheduleAll(this);
            });
            card.addView(sw);

            int hour = prefs.getInt("hour" + i, 22);
            int min = prefs.getInt("min" + i, 0);
            int dur = prefs.getInt("dur" + i, 60);

            Button timeBtn = new Button(this);
            timeBtn.setText("Shuru: " + String.format("%02d:%02d", hour, min));
            timeBtn.setOnClickListener(v -> new TimePickerDialog(this, (view, h, m) -> {
                prefs.edit().putInt("hour" + slot, h).putInt("min" + slot, m).apply();
                buildSlots();
                scheduleAll(this);
            }, hour, min, false).show());
            card.addView(timeBtn);

            Button durBtn = new Button(this);
            durBtn.setText("Kitni der: " + labelFor(dur));
            durBtn.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Kitni der silent?")
                .setItems(OPTIONS, (d, which) -> {
                    prefs.edit().putInt("dur" + slot, VALUES[which]).apply();
                buildSlots();
                    scheduleAll(this);
                }).show());
            card.addView(durBtn);
            Button modeBtn = new Button(this);
modeBtn.setText(prefs.getBoolean("vib" + slot, false) ? "Mode: Vibration" : "Mode: Silent");
modeBtn.setOnClickListener(v -> {
    prefs.edit().putBoolean("vib" + slot, !prefs.getBoolean("vib" + slot, false)).apply();
    buildSlots();
    scheduleAll(this);
});
card.addView(modeBtn);

            list.addView(card);
        }
    }

    static String labelFor(int dur) {
        for (int i = 0; i < VALUES.length; i++)
            if (VALUES[i] == dur) return OPTIONS[i];
        return dur + " minute";
    }
    static void applyPrayerTimes(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences("silent", MODE_PRIVATE);
        boolean bwp = p.getBoolean("cityBwp", false);
        double lat = bwp ? 29.395 : 29.62;
        double lon = bwp ? 71.683 : 71.95;
        Calendar c = Calendar.getInstance();
        int y = c.get(Calendar.YEAR), m = c.get(Calendar.MONTH) + 1, d = c.get(Calendar.DAY_OF_MONTH);
        if (m <= 2) { y--; m += 12; }
        double a = Math.floor(y / 100.0), b = 2 - a + Math.floor(a / 4);
        double jd = Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + d + b - 1524.5;
        double dd = jd - 2451545.0;
        double g = Math.toRadians((357.529 + 0.98560028 * dd) % 360);
        double q = (280.459 + 0.98564736 * dd) % 360;
        double l = Math.toRadians((q + 1.915 * Math.sin(g) + 0.020 * Math.sin(2 * g)) % 360);
        double e = Math.toRadians(23.439 - 0.00000036 * dd);
        double ra = Math.toDegrees(Math.atan2(Math.cos(e) * Math.sin(l), Math.cos(l))) / 15;
        if (ra < 0) ra += 24;
        double decl = Math.asin(Math.sin(e) * Math.sin(l));
        double eqt = q / 15 - ra;
        double noon = 12 + 5 - lon / 15 - eqt;
        double latR = Math.toRadians(lat);
        String[] names = {"Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"};
        double[] angs = {18, 0, 0, 0.833, 18};
        SharedPreferences.Editor ed = p.edit();
        for (int i = 0; i < 5; i++) {
            double t;
            if (i == 1) t = noon;
            else if (i == 2) {
                double alt = Math.atan(1 / (1 + Math.tan(Math.abs(latR - decl))));
                double cosH = (Math.sin(alt) - Math.sin(latR) * Math.sin(decl)) / (Math.cos(latR) * Math.cos(decl));
                t = noon + Math.toDegrees(Math.acos(cosH)) / 15;
            } else {
                double cosH = (-Math.sin(Math.toRadians(angs[i])) - Math.sin(latR) * Math.sin(decl)) / (Math.cos(latR) * Math.cos(decl));
                double h = Math.toDegrees(Math.acos(cosH)) / 15;
                t = (i == 0) ? noon - h : noon + h;
            }
            int mins = (int) Math.round(t * 60) - 5;
            if (mins < 0) mins += 1440;
            ed.putString("title" + i, names[i]);
            ed.putInt("hour" + i, mins / 60);
            ed.putInt("min" + i, mins % 60);
            ed.putInt("dur" + i, 20);
        }
        ed.apply();
    }
    
        static void scheduleAll(Context ctx) {
        applyPrayerTimes(ctx);
        SharedPreferences p = ctx.getSharedPreferences("silent", MODE_PRIVATE);
        AlarmManager am = (AlarmManager) ctx.getSystemService(ALARM_SERVICE);
        long now = System.currentTimeMillis();
        long latestStart = -1;
        boolean latestVib = false;

        for (int i = 0; i < 10; i++) {
            cancel(ctx, am, i * 2);
            cancel(ctx, am, i * 2 + 1);
            if (!p.getBoolean("on" + i, false)) continue;

            int hour = p.getInt("hour" + i, 22);
            int min = p.getInt("min" + i, 0);
            int dur = p.getInt("dur" + i, 60);
            boolean vib = p.getBoolean("vib" + i, false);

            Calendar start = Calendar.getInstance();
            start.set(Calendar.HOUR_OF_DAY, hour);
            start.set(Calendar.MINUTE, min);
            start.set(Calendar.SECOND, 0);
            long startMs = start.getTimeInMillis();
            long endMs = startMs + dur * 60000L;

            if (now >= startMs && now < endMs) {
                if (startMs > latestStart) {
                    latestStart = startMs;
                    latestVib = vib;
                }
                setAlarm(ctx, am, i * 2 + 1, endMs, false, false);
            } else if (now < startMs) {
                setAlarm(ctx, am, i * 2, startMs, true, vib);
                setAlarm(ctx, am, i * 2 + 1, endMs, false, false);
            }
        }
        if (latestStart != -1) setSilent(ctx, true, latestVib);
    }
        static void setAlarm(Context ctx, AlarmManager am, int code, long timeMs, boolean silent, boolean vib) {
    Intent in = new Intent(ctx, SilentReceiver.class);
    in.putExtra("silent", silent);
    in.putExtra("vib", vib);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, code, in,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMs, pi);
        else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT)
            am.setExact(AlarmManager.RTC_WAKEUP, timeMs, pi);
        else am.set(AlarmManager.RTC_WAKEUP, timeMs, pi);
    }

    static void cancel(Context ctx, AlarmManager am, int code) {
        Intent in = new Intent(ctx, SilentReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, code, in,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
    }
        static void setSilent(Context ctx, boolean silent) {
    setSilent(ctx, silent, false);
}

static void setSilent(Context ctx, boolean silent, boolean vib) {
    AudioManager audio = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
    audio.setRingerMode(silent
        ? (vib ? AudioManager.RINGER_MODE_VIBRATE : AudioManager.RINGER_MODE_SILENT)
                                        //: AudioManager.RINGER_MODE_SILENT)
        : AudioManager.RINGER_MODE_NORMAL);
            if (silent && vib) {
            android.os.Vibrator v = (android.os.Vibrator) ctx.getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null) v.vibrate(android.os.VibrationEffect.createOneShot(600, android.os.VibrationEffect.DEFAULT_AMPLITUDE));
            }
}

    public static class SilentReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context ctx, Intent intent) {
            if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
                scheduleAll(ctx);
            } else {
    setSilent(ctx, intent.getBooleanExtra("silent", true), intent.getBooleanExtra("vib", false));
                scheduleAll(ctx);
                }}}
                    void showTajPdf() {
        java.io.File f = new java.io.File(getFilesDir(), "taj.pdf");
        if (!f.exists()) {
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
            i.setType("application/pdf");
            startActivityForResult(i, 7);
            return;
        }
        int page = getSharedPreferences("app", 0).getInt("tajpage", 0);
        renderTaj(page);
    }
        protected void onActivityResult(int q, int r, android.content.Intent d) {
        super.onActivityResult(q, r, d);
        if (q != 7 || d == null || d.getData() == null) return;
        new Thread(() -> {
            try {
                java.io.InputStream in = getContentResolver().openInputStream(d.getData());
                java.io.FileOutputStream out = new java.io.FileOutputStream(new java.io.File(getFilesDir(), "taj.pdf"));
                byte[] b = new byte[8192];
                int n;
                while ((n = in.read(b)) > 0) out.write(b, 0, n);
                in.close();
                out.close();
                runOnUiThread(() -> showTajPdf());
            } catch (Exception e) {
            }
        }).start();
    }
    void showTajIndex() {
    String[] n = "الفاتحہ,البقرہ,آل عمران,النساء,المائدہ,الانعام,الاعراف,الانفال,التوبہ,یونس,ہود,یوسف,الرعد,ابراہیم,الحجر,النحل,بنی اسرائیل,الکہف,مریم,طٰہٰ,الانبیاء,الحج,المؤمنون,النور,الفرقان,الشعراء,النمل,القصص,العنکبوت,الروم,لقمان,السجدہ,الاحزاب,سبا,فاطر,یٰس,الصافات,ص,الزمر,المؤمن,حم السجدہ,الشورٰی,الزخرف,الدخان,الجاثیہ,الاحقاف,محمد,الفتح,الحجرات,ق,الذاریات,الطور,النجم,القمر,الرحمٰن,الواقعہ,الحدید,المجادلہ,الحشر,الممتحنہ,الصف,الجمعہ,المنافقون,التغابن,الطلاق,التحریم,الملک,القلم,الحاقہ,المعارج,نوح,الجن,المزمل,المدثر,القیامہ,الدھر,المرسلات,النبا,النازعات,عبس,التکویر,الانفطار,المطففین,الانشقاق,البروج,الطارق,الاعلٰی,الغاشیہ,الفجر,البلد,الشمس,اللیل,الضحٰی,الم نشرح,التین,العلق,القدر,البینہ,الزلزال,العادیات,القارعہ,التکاثر,العصر,الھمزہ,الفیل,قریش,الماعون,الکوثر,الکافرون,النصر,اللہب,الاخلاص,الفلق,الناس".split(",");
    int[] pg = {2,3,46,70,97,116,137,160,169,188,200,213,225,231,236,241,255,265,276,282,291,300,309,318,326,333,341,348,356,361,365,368,371,379,385,390,396,401,407,411,417,423,427,432,437,439,441,445,447,451,453,455,457,459,461,463,467,470,473,475,477,479,480,482,483,484,486,488,490,492,493,494,495,496,497,498,499,500,501,502,503,504,505,506,507,508,509,510,511,512,513,514,515,516,517,518,519,520,521,522,523,524,525,526,527,528,529,530,531,532,533,534,535,536,537,538,539,540,541,542,543,544,545,546,547,548};
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    Button back = new Button(this);
    back.setText("← واپس");
    back.setOnClickListener(v -> showTajPdf());
    box.addView(back);
    for (int i = 0; i < n.length; i++) {
        final int p = pg[i] + (i >= 28 ? 2 : 0);
        Button b = new Button(this);
        b.setText((i + 1) + ". " + n[i]);
        b.setTextSize(18);
        b.setOnClickListener(v -> renderTaj(p));
        box.addView(b);
    }
    android.widget.ScrollView sv = new android.widget.ScrollView(this);
    sv.addView(box);
    setContentView(sv);
    }
        void renderTaj(int page) {
        try {
            android.os.ParcelFileDescriptor fd = android.os.ParcelFileDescriptor.open(new java.io.File(getFilesDir(), "taj.pdf"), android.os.ParcelFileDescriptor.MODE_READ_ONLY);
            android.graphics.pdf.PdfRenderer ren = new android.graphics.pdf.PdfRenderer(fd);
            if (page < 0) page = 0;
            if (page >= ren.getPageCount()) page = ren.getPageCount() - 1;
            final int p = page;
            getSharedPreferences("app", 0).edit().putInt("tajpage", p).apply();
            android.graphics.pdf.PdfRenderer.Page pg = ren.openPage(p);
            int w = 1080;
            int h = w * pg.getHeight() / pg.getWidth();
            android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
            bm.eraseColor(android.graphics.Color.WHITE);
            pg.render(bm, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            pg.close();
            ren.close();
            fd.close();
            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            android.widget.ImageView img = new android.widget.ImageView(this);
            img.setImageBitmap(bm);Button back = new Button(this);
back.setText("← واپس");
back.setOnClickListener(v -> recreate());
root.addView(back);
            img.setAdjustViewBounds(true);
            root.addView(img);
            LinearLayout bar = new LinearLayout(this);
            Button next = new Button(this);
            next.setText("اگلا صفحہ");
            next.setOnClickListener(v -> renderTaj(p + 1));
            bar.addView(next);
            TextView label = new TextView(this);
            label.setText("  صفحہ " + (p + 1) + "  ");
            label.setTextSize(18);
            bar.addView(label);
            Button prev = new Button(this);
            prev.setText("پچھلا صفحہ");
            prev.setOnClickListener(v -> renderTaj(p - 1));
            bar.addView(prev);
            Button idx = new Button(this);
idx.setText("فہرست");
idx.setOnClickListener(v -> showTajIndex());
bar.addView(idx);
            root.addView(bar);
            setContentView(root);
        } catch (Exception e) {
            android.widget.Toast.makeText(this, "PDF نہیں کھلی: " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show();
        }
    }
}
