package com.musman.silenttime;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    AudioManager am;
    NotificationManager nm;
    TextView status, timerText;
    EditText minutesBox;
    Handler handler = new Handler();
    long endTime = 0;
    Runnable tick;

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
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, 160, 1);
        p.setMargins(10, 10, 10, 10);
        b.setLayoutParams(p);
        return b;
    }

    boolean ijazatHai() {
        return nm.isNotificationPolicyAccessGranted();
    }

    void ijazatMango() {
        Toast.makeText(this, "Silent Time ko ON kar dein", Toast.LENGTH_LONG).show();
        startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
    }

    void setSilent(boolean on) {
        if (!ijazatHai()) { ijazatMango(); return; }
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

    void startTimer(int minutes) {
        if (minutes <= 0) {
            Toast.makeText(this, "Minutes likhein", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!ijazatHai()) { ijazatMango(); return; }
        setSilent(true);
        endTime = System.currentTimeMillis() + minutes * 60000L;
        handler.removeCallbacks(tick);
        handler.post(tick);
        Toast.makeText(this, minutes + " minute ke liye silent", Toast.LENGTH_SHORT).show();
    }

    void stopTimer(boolean normalKaro) {
        handler.removeCallbacks(tick);
        endTime = 0;
        timerText.setText("Timer band hai");
        if (normalKaro) setSilent(false);
    }

    protected void onResume() {
        super.onResume();
        if (status != null) showStatus();
    }

    protected void onCreate(Bundle s) {
        super.onCreate(s);
        am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(50, 80, 50, 50);
        root.setBackground(new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.parseColor("#1A237E"), Color.parseColor("#6A1B9A")}));

        TextView title = new TextView(this);
        title.setText("Silent Time");
        title.setTextColor(Color.WHITE);
        title.setTextSize(36);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Class aur namaz ke liye");
        sub.setTextColor(Color.parseColor("#D1C4E9"));
        sub.setTextSize(16);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 10, 0, 50);
        root.addView(sub);

        status = new TextView(this);
        status.setTextColor(Color.WHITE);
        status.setTextSize(22);
        status.setGravity(Gravity.CENTER);
        status.setPadding(30, 40, 30, 40);
        root.addView(status);

        LinearLayout row1 = new LinearLayout(this);
        Button onBtn = makeBtn("SILENT ON", Color.parseColor("#C62828"));
        Button offBtn = makeBtn("SILENT OFF", Color.parseColor("#2E7D32"));
        onBtn.setOnClickListener(v -> { stopTimer(false); setSilent(true); });
        offBtn.setOnClickListener(v -> stopTimer(true));
        row1.addView(onBtn);
        row1.addView(offBtn);
        root.addView(row1);

        TextView label = new TextView(this);
        label.setText("Kitni der silent rakhein?");
        label.setTextColor(Color.WHITE);
        label.setTextSize(19);
        label.setPadding(10, 60, 10, 10);
        root.addView(label);

        LinearLayout row2 = new LinearLayout(this);
        int[] presets = {15, 30, 60};
        for (int m : presets) {
            Button b = makeBtn(m + " min", Color.parseColor("#1565C0"));
            b.setOnClickListener(v -> startTimer(m));
            row2.addView(b);
        }
        root.addView(row2);

        minutesBox = new EditText(this);
        minutesBox.setHint("Apne minutes likhein, maslan 45");
        minutesBox.setHintTextColor(Color.GRAY);
        minutesBox.setTextColor(Color.BLACK);
        minutesBox.setInputType(InputType.TYPE_CLASS_NUMBER);
        minutesBox.setBackground(round(Color.WHITE, 30));
        minutesBox.setPadding(40, 35, 40, 35);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, -2);
        mp.setMargins(10, 25, 10, 10);
        minutesBox.setLayoutParams(mp);
        root.addView(minutesBox);

        LinearLayout row3 = new LinearLayout(this);
        Button startBtn = makeBtn("TIMER START", Color.parseColor("#EF6C00"));
        Button cancelBtn = makeBtn("TIMER BAND", Color.parseColor("#455A64"));
        startBtn.setOnClickListener(v -> {
            String t = minutesBox.getText().toString().trim();
            startTimer(t.isEmpty() ? 0 : Integer.parseInt(t));
        });
        cancelBtn.setOnClickListener(v -> stopTimer(true));
        row3.addView(startBtn);
        row3.addView(cancelBtn);
        root.addView(row3);

        timerText = new TextView(this);
        timerText.setText("Timer band hai");
        timerText.setTextColor(Color.parseColor("#FFE082"));
        timerText.setTextSize(20);
        timerText.setGravity(Gravity.CENTER);
        timerText.setPadding(0, 40, 0, 0);
        root.addView(timerText);

        tick = new Runnable() {
            public void run() {
                long left = endTime - System.currentTimeMillis();
                if (left <= 0) {
                    stopTimer(true);
                    Toast.makeText(MainActivity.this, "Waqt khatam, phone normal ho gaya", Toast.LENGTH_LONG).show();
                    return;
                }
                timerText.setText("Baqi waqt: " + (left / 60000) + " minute " + ((left % 60000) / 1000) + " second");
                handler.postDelayed(this, 1000);
            }
        };

        setContentView(root);
        showStatus();
    }
}
