package com.example.gradlebychatgpt;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        TextView message = new TextView(this);
        message.setText("Gradle build environment is ready!");
        message.setTextSize(22);
        message.setGravity(Gravity.CENTER);
        setContentView(message);
    }
}
