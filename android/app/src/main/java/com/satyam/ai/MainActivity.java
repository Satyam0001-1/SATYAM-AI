package com.satyam.ai;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.*;
import android.speech.RecognizerIntent;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {

    EditText input;
    TextView status;
    LinearLayout appList;
    ArrayList<ResolveInfo> apps = new ArrayList<>();
    PackageManager pm;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        pm = getPackageManager();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(20, 30, 20, 20);

        TextView title = new TextView(this);
        title.setText("SATYAM AI");
        title.setTextSize(30);
        root.addView(title);

        input = new EditText(this);
        input.setHint("App ka naam ya command likhen...");
        root.addView(input);

        Button voice = new Button(this);
        voice.setText("Speak to SATYAM AI");
        root.addView(voice);

        Button search = new Button(this);
        search.setText("Search / Open App");
        root.addView(search);

        Button refresh = new Button(this);
        refresh.setText("Refresh App List");
        root.addView(refresh);

        status = new TextView(this);
        status.setTextSize(16);
        root.addView(status);

        ScrollView scroll = new ScrollView(this);
        appList = new LinearLayout(this);
        appList.setOrientation(1);
        scroll.addView(appList);

        root.addView(scroll, new LinearLayout.LayoutParams(
                -1, 0, 1));

        setContentView(root);

        voice.setOnClickListener(v -> {
            Intent i = new Intent(
                    RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE,
                    "hi-IN");

            try {
                startActivityForResult(i, 10);
            } catch (Exception e) {
                status.setText("Voice recognition unavailable");
            }
        });

        search.setOnClickListener(v ->
                openApp(input.getText().toString()));

        refresh.setOnClickListener(v -> loadApps());

        loadApps();
    }

    @Override
    protected void onActivityResult(
            int request, int result, Intent data) {
        super.onActivityResult(request, result, data);

        if (request == 10 && result == RESULT_OK
                && data != null) {
            ArrayList<String> words =
                    data.getStringArrayListExtra(
                            RecognizerIntent.EXTRA_RESULTS);

            if (words != null && !words.isEmpty()) {
                input.setText(words.get(0));
                openApp(words.get(0));
            }
        }
    }

    void loadApps() {
        appList.removeAllViews();
        apps.clear();

        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> found =
                pm.queryIntentActivities(intent, 0);

        Collections.sort(found, (a, b) ->
                a.loadLabel(pm).toString().compareToIgnoreCase(
                        b.loadLabel(pm).toString()));

        for (ResolveInfo app : found) {
            if (app.activityInfo.packageName.equals(
                    getPackageName())) continue;

            apps.add(app);

            Button item = new Button(this);
            item.setText(app.loadLabel(pm).toString());
            item.setAllCaps(false);

            item.setOnClickListener(v ->
                    launch(app));

            appList.addView(item);
        }

        status.setText("Available Apps: " + apps.size());
    }

    void openApp(String command) {
        String query = command.toLowerCase(Locale.ROOT)
                .trim();

        String[] remove = {
                "खोल दो", "खोलो", "खोल", "चलाओ",
                "चालू करो", "open", "launch", "start",
                "khol do", "kholo", "khol", "chalao"
        };

        for (String word : remove) {
            query = query.replace(word, " ");
        }

        query = query.replaceAll("\\s+", " ").trim();

        if (query.isEmpty()) {
            status.setText("App ka naam batayein");
            return;
        }

        ResolveInfo best = null;

        for (ResolveInfo app : apps) {
            String label = app.loadLabel(pm).toString()
                    .toLowerCase(Locale.ROOT);

            if (label.equals(query)) {
                best = app;
                break;
            }
        }

        if (best == null) {
            for (ResolveInfo app : apps) {
                String label = app.loadLabel(pm).toString()
                        .toLowerCase(Locale.ROOT);

                if (label.contains(query) ||
                        query.contains(label)) {
                    best = app;
                    break;
                }
            }
        }

        if (best == null &&
                (query.contains("gallery") ||
                 query.contains("गैलरी"))) {
            for (ResolveInfo app : apps) {
                String label = app.loadLabel(pm).toString()
                        .toLowerCase(Locale.ROOT);

                if (label.contains("photos")) {
                    best = app;
                    break;
                }
            }
        }

        if (best == null) {
            status.setText("App nahi mila: " + query);
            return;
        }

        launch(best);
    }

    void launch(ResolveInfo app) {
        String packageName =
                app.activityInfo.packageName;

        Intent launchIntent =
                pm.getLaunchIntentForPackage(packageName);

        if (launchIntent != null) {
            try {
                startActivity(launchIntent);
                status.setText("Opening: " +
                        app.loadLabel(pm));
            } catch (Exception e) {
                status.setText("App open nahi hua");
            }
        } else {
            status.setText("Launch unavailable");
        }
    }
}
0

