package com.musman.silenttime;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Calendar;

public class MainActivity extends Activity {
    static final int TOTAL = 10;
    AudioManager am;
    NotificationManager nm;
    TextView status;
    TextView[] slotText = new TextView[TOTAL];
    Switch[] slotSwitch = new Switch[TOTAL];
    SharedPreferences prefs;

    public static class SilentReceiver extends BroadcastReceiver {
        public void onReceive(Context c, Intent intent) {
            if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
                scheduleAll(c);
                return;
            }
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (!nm.isNotificationPolicyAccessGranted()) return;
            boolean silent = intent.getBooleanExtra("silent", true);
            int slot = intent.getIntExtra("slot", 0);
            int dur = intent.getIntExtra("dur", 45);
            am.setRingerMode(silent ? AudioManager.RINGER_MODE_SILENT
                                    : AudioManager.RINGER_MODE_NORMAL);
            if (silent) {
                long end = System.currentTimeMillis() + dur * 60000L;
                setAlarm(c, end, 200 + slot, false, slot, dur);
            } else {
                scheduleAll(c);
            }
        }
    }

    static void setAlarm(Context c, long time, int code, boolean silent, int slot, int dur) {
        AlarmManager alm = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        Intent i = new Intent(c, SilentReceiver.class);
        i.putExtra("silent", silent);
        i.putExtra("slot", slot);
        i.putExtra("dur", dur);
        PendingIntent pi = PendingIntent.getBroadcast(c, code, i,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (Build.VERSION.SDK_INT >= 31 && !alm.canScheduleExactAlarms()) {
            alm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi);
        } else {
            alm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi);
        }
    }

    static void scheduleAll(Context c) {
        SharedPreferences p = c.getSharedPreferences("slots", MODE_PRIVATE);
        for (int s = 0; s < TOTAL; s++) {
            if (!p.getBoolean("on" + s, false)) continue;
            int h = p.getInt("h" + s, 8);
            int m = p.getInt("m" + s, 0);
            int dur = p.getInt("dur" + s, 45);
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, h);
            cal.set(Calendar.MINUTE, m);
            cal.set(Calendar.SECOND, 0);
            if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
                cal.add(Calendar.DAY_OF_YEAR, 1);
            }
            setAlarm(c, cal.getTimeInMillis(), 100 + s, true, s, dur);
        }
    }

    GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    Button makeBtn(String text, int color) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setTextSize(17);
        b.setBackground(round(color, 40));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, 150, 1);
        p.setMargins(10, 10, 10, 10);
        b.setLayoutParams(p);
        return b;
    }

    String timeText(int h, int m) {
        String ap = h < 12 ? "subah" : (h < 17 ? "dopahar" : (h < 20 ? "sham" : "raat"));
        int hh = h % 12;
        if (hh == 0) hh = 12;
        return hh + ":" + (m < 10 ? "0" : "") + m + " " + ap;
    }

    void refreshSlot(int s) {
        int h = prefs.getInt("h" + s, 8 + s);
        int m = prefs.getInt("m" + s, 0);
        int dur = prefs.getInt("dur" + s, 45);
        slotText[s].setText((s + 1) + ".  " + timeText(h, m) + "  -  " + dur + " minute");
        slotSwitch[s].setChecked(prefs.getBoolean("on" + s, false));
    }

    void pickTime(final int s) {
        int h = prefs.getInt("h" + s, 8 + s);
        int m = prefs.getInt("m" + s, 0);
        new TimePickerDialog(this, (view, hh, mm) -> {
            prefs.edit().putInt("h" + s, hh).putInt("m" + s, mm).apply();
            String[] options = {"15 minute", "30 minute", "45 minute", "60 minute", "90 minute", "120 minute"};
            int[] values = {15, 30, 45, 60, 90, 120};
            new AlertDialog.Builder(this)
                .setTitle("Kitni der silent rakhein?")
                .setItems(options, (d, which) -> {
                    prefs.edit().putInt("dur" + s, values[which])
                                .putBoolean("on" + s, true).apply();
                    refreshSlot(s);
                    scheduleAll(this);
                    checkAlarmPermission();
                    Toast.makeText(this, "Waqt set ho gaya", Toast.LENGTH_SHORT).show();
                }).show();
        }, h, m, false).show();
    }

    void setSilent(boolean on) {
        if (!nm.isNotificationPolicyAccessGranted()) {
            Toast.makeText(this, "Silent Time ko ON kar dein", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
            return;
        }
        am.setRingerMode(on ? AudioManager.RINGER_MODE_SILENT
                            : AudioManager.RINGER_MODE_NORMAL);
        showStatus();
    }

    void showStatus() {
        boolean silent = am.getRingerMode() != AudioManager.RINGER_MODE_NORMAL;
        status.setText(silent ? "Phone Silent hai" : "Phone Normal hai");
        status.setBackground(round(silent ? Color.parseColor("#C62828")
                                           : Color.parseColor("#2E7D32"), 40));
    }

    protected void onResume() {
        super.onResume();
        if (status != null) showStatus();
    }

    protected void onCreate(Bundle s) {
        super.onCreate(s);
        am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        prefs = getSharedPreferences("slots", MODE_PRIVATE);

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(50, 70, 50, 70);
        root.setBackground(new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.parseColor("#1A237E"), Color.parseColor("#6A1B9A")}));
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("Silent Time");
        title.setTextColor(Color.WHITE);
        title.setTextSize(34);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        status = new TextView(this);
        status.setTextColor(Color.WHITE);
        status.setTextSize(21);
        status.setGravity(Gravity.CENTER);
        status.setPadding(30, 35, 30, 35);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.setMargins(0, 40, 0, 20);
        status.setLayoutParams(sp);
        root.addView(status);

        LinearLayout row = new LinearLayout(this);
        Button onBtn = makeBtn("SILENT ON", Color.parseColor("#C62828"));
        Button offBtn = makeBtn("SILENT OFF", Color.parseColor("#2E7D32"));
        onBtn.setOnClickListener(v -> setSilent(true));
        offBtn.setOnClickListener(v -> setSilent(false));
        row.addView(onBtn);
        row.addView(offBtn);
        root.addView(row);

        TextView label = new TextView(this);
        label.setText("Rozana ke 10 waqt (waqt par dabayein)");
        label.setTextColor(Color.parseColor("#FFE082"));
        label.setTextSize(19);
        label.setPadding(10, 50, 10, 20);
        root.addView(label);

        for (int i = 0; i < TOTAL; i++) {
            final int slot = i;
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setBackground(round(Color.parseColor("#283593"), 35));
            r.setPadding(35, 30, 25, 30);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
            rp.setMargins(0, 10, 0, 10);
            r.setLayoutParams(rp);

            slotText[i] = new TextView(this);
            slotText[i].setTextColor(Color.WHITE);
            slotText[i].setTextSize(19);
            slotText[i].setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
            slotText[i].setOnClickListener(v -> pickTime(slot));
            r.addView(slotText[i]);

            slotSwitch[i] = new Switch(this);
            slotSwitch[i].setOnCheckedChangeListener((v, checked) -> {
                prefs.edit().putBoolean("on" + slot, checked).apply();
                scheduleAll(this);
                if (checked) checkAlarmPermission();
            });
            r.addView(slotSwitch[i]);
            root.addView(r);
            refreshSlot(i);
        }

        TextView note = new TextView(this);
        note.setText("Waqt set karne ke baad switch ON rakhein. Phone us waqt khud silent ho jayega.");
        note.setTextColor(Color.parseColor("#D1C4E9"));
        note.setTextSize(15);
        note.setPadding(10, 40, 10, 0);
        root.addView(note);

        setContentView(scroll);
        showStatus();
        scheduleAll(this);
    }

    void checkAlarmPermission() {
        if (Build.VERSION.SDK_INT >= 31) {
            AlarmManager alm = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (!alm.canScheduleExactAlarms()) {
                Toast.makeText(this, "Alarm ki ijazat ON kar dein", Toast.LENGTH_LONG).show();
                startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:" + getPackageName())));
            }
        }
    }
}
