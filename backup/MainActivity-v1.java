

package com.satyam.ai;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.*;
import android.speech.RecognizerIntent;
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
        input.setHint("अपना आदेश लिखें या बोलें...");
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
            item.setOnClickListener(v -> launch(app));
            appList.addView(item);
        }

        status.setText("Available Apps: " + apps.size());
    }

    String normalize(String s) {
        return s.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]", "");
    }

    String latin(String s) {
        StringBuilder out = new StringBuilder();

        String consonants = "कखगघङचछजझञटठडढणतथदधनपफबभमयरलवशषसह";
        String[] sounds = {
            "k","kh","g","gh","ng","ch","chh","j","jh","ny",
            "t","th","d","dh","n","t","th","d","dh","n",
            "p","ph","b","bh","m","y","r","l","v","sh","sh","s","h"
        };

        String vowels = "अआइईउऊऋएऐओऔ";
        String[] vowelSounds = {
            "a","aa","i","ii","u","uu","ri","e","ai","o","au"
        };

        String matras = "ािीुूृेैोौ";
        String[] matraSounds = {
            "aa","i","ii","u","uu","ri","e","ai","o","au"
        };

        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);

            int ci = consonants.indexOf(c);
            int vi = vowels.indexOf(c);
            int mi = matras.indexOf(c);

            if (ci >= 0) {
                out.append(sounds[ci]);
            } else if (vi >= 0) {
                out.append(vowelSounds[vi]);
            } else if (mi >= 0) {
                out.append(matraSounds[mi]);
            } else if (c == '्') {
                // Remove implicit vowel
                int n = out.length();
                if (n > 0) out.deleteCharAt(n - 1);
            } else if (c == 'ं' || c == 'ँ') {
                out.append("n");
            } else if (c == 'ः') {
                out.append("h");
            } else if (Character.isLetterOrDigit(c)) {
                out.append(Character.toLowerCase(c));
            }
        }

        return out.toString();
    }

    int distance(String a, String b) {
        int[][] d = new int[a.length() + 1][b.length() + 1];

        for (int i = 0; i <= a.length(); i++) d[i][0] = i;
        for (int j = 0; j <= b.length(); j++) d[0][j] = j;

        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) ==
                        b.charAt(j - 1) ? 0 : 1;

                d[i][j] = Math.min(
                        Math.min(d[i-1][j] + 1,
                                 d[i][j-1] + 1),
                        d[i-1][j-1] + cost);
            }
        }

        return d[a.length()][b.length()];
    }

    double similarity(String a, String b) {
        if (a.isEmpty() || b.isEmpty()) return 0;

        int max = Math.max(a.length(), b.length());
        return 1.0 - (double) distance(a, b) / max;
    }

    String cleanCommand(String command) {
        String q = command.toLowerCase(Locale.ROOT);

        String[] words = {
            "खोल दीजिए", "खोल दो", "खोलना", "खोलो", "खोल",
            "चलाओ", "चालू करो", "ओपन करो",
            "open", "please", "launch", "start",
            "khol do", "kholo", "khol", "chalao"
        };

        for (String word : words) {
            q = q.replace(word, " ");
        }

        return q.replaceAll("\\s+", " ").trim();
    }

    void openApp(String command) {
        String query = cleanCommand(command);

        if (query.isEmpty()) {
            status.setText("App ka naam batayein");
            return;
        }

        if (query.contains("settings") ||
                query.contains("सेटिंग")) {
            try {
                startActivity(new Intent(
                    android.provider.Settings.ACTION_SETTINGS));
                return;
            } catch (Exception e) {
                status.setText("Settings nahi khuli");
                return;
            }
        }

        String q1 = normalize(query);
        String q2 = normalize(latin(query));

        ResolveInfo best = null;
        double bestScore = 0;

        for (ResolveInfo app : apps) {
            String label = app.loadLabel(pm).toString();
            String l1 = normalize(label);
            String l2 = normalize(latin(label));

            double score = Math.max(
                    similarity(q1, l1),
                    similarity(q1, l2));

            score = Math.max(score, Math.max(
                    similarity(q2, l1),
                    similarity(q2, l2)));

            if (l1.equals(q1) || l2.equals(q2)) {
                score = 1.0;
            }

            if (score > bestScore) {
                bestScore = score;
                best = app;
            }
        }

        if (best == null || bestScore < 0.55) {
            status.setText("App nahi mila: " + command);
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



