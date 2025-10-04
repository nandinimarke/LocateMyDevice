package com.example.locatemydevice;

import android.app.Activity;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.TextView;

public class AlertActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Show on top of lock screen
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);

        // Get message from intent
        String message = getIntent().getStringExtra("message");
        if (message == null) message = "No message provided";

        // Display the message in a simple TextView
        TextView textView = new TextView(this);
        textView.setTextSize(24);
        textView.setText(message);
        textView.setPadding(50, 200, 50, 50);
        setContentView(textView);
    }
}
