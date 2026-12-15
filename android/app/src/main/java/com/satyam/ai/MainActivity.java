package com.satyam.ai;

import android.app.*;
import android.os.*;
import android.content.*;
import android.speech.RecognizerIntent;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    EditText input;
    TextView output;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(1);
        layout.setPadding(24, 40, 24, 24);

        TextView title = new TextView(this);
        title.setText("SATYAM AI");
        title.setTextSize(30);
        layout.addView(title);

        input = new EditText(this);
        input.setHint("अपना आदेश लिखें...");
        layout.addView(input);

        Button voice = new Button(this);
        voice.setText("Speak to SATYAM AI");
        layout.addView(voice);

        Button send = new Button(this);
        send.setText("Send Command");
        layout.addView(send);

        output = new TextView(this);
        output.setTextSize(18);
        layout.addView(output);

        setContentView(layout);

        voice.setOnClickListener(v -> {
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
            try {
                startActivityForResult(i, 10);
            } catch (Exception e) {
                output.setText("Voice recognition उपलब्ध नहीं है।");
            }
        });

        send.setOnClickListener(v -> execute(input.getText().toString()));
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == 10 && result == RESULT_OK && data != null) {
            ArrayList<String> words =
                data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (words != null && !words.isEmpty()) {
                input.setText(words.get(0));
                execute(words.get(0));
            }
        }
    }

    void execute(String command) {
        String c = command.toLowerCase(Locale.ROOT);
        String url = null;

        if (c.contains("youtube") || c.contains("यूट्यूब"))
            url = "https://www.youtube.com";
        else if (c.contains("whatsapp") || c.contains("व्हाट्सएप"))
            url = "https://wa.me/";
        else if (c.contains("facebook") || c.contains("फेसबुक"))
            url = "https://www.facebook.com";
        else if (c.contains("chrome") || c.contains("google") || c.contains("क्रोम"))
            url = "https://www.google.com";
        else if (c.contains("play store") || c.contains("प्ले स्टोर"))
            url = "https://play.google.com/store";

        try {
            if (c.contains("settings") || c.contains("सेटिंग")) {
                startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));
                output.setText("Settings खोल रहा हूँ।");
            } else if (url != null) {
                startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
                output.setText("आदेश पूरा किया: " + command);
            } else {
                output.setText("यह आदेश अभी उपलब्ध नहीं है।");
            }
        } catch (Exception e) {
            output.setText("App नहीं खुल पाया।");
        }
    }
}
