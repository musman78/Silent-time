package com.musman.silenttime;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private AudioManager audioManager;
    private NotificationManager notificationManager;
    private TextView statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(60, 60, 60, 60);

        TextView title = new TextView(this);
        title.setText("Silent Time");
        title.setTextSize(32);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        statusText = new TextView(this);
        statusText.setTextSize(18);
        statusText.setGravity(Gravity.CENTER);
        statusText.setPadding(0, 40, 0, 40);
        layout.addView(statusText);

        Button silentButton = new Button(this);
        silentButton.setText("Silent ON");
        silentButton.setOnClickListener(v -> setSilent(true));
        layout.addView(silentButton);

        Button normalButton = new Button(this);
        normalButton.setText("Silent OFF");
        normalButton.setOnClickListener(v -> setSilent(false));
        layout.addView(normalButton);

        setContentView(layout);
        updateStatus();
    }

    private void setSilent(boolean silent) {
        if (!notificationManager.isNotificationPolicyAccessGranted()) {
            Toast.makeText(this, "Pehle permission dein", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
            return;
        }
        audioManager.setRingerMode(silent
                ? AudioManager.RINGER_MODE_SILENT
                : AudioManager.RINGER_MODE_NORMAL);
        updateStatus();
    }

    private void updateStatus() {
        int mode = audioManager.getRingerMode();
        statusText.setText(mode == AudioManager.RINGER_MODE_SILENT
                ? "Phone Silent hai"
                : "Phone Normal hai");
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (statusText != null) updateStatus();
    }
}
