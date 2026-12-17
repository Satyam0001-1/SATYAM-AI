package com.satyam.ai;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.ContentUris;
import android.content.pm.*;
import android.speech.RecognizerIntent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import android.text.*;
import android.net.Uri;
import android.database.Cursor;
import android.provider.MediaStore;
import android.provider.ContactsContract;
import android.Manifest;
import androidx.documentfile.provider.DocumentFile;
import java.util.*;

public class MainActivity extends Activity {

    EditText input;
    TextView status, recentView, historyView, countView, accessibilityStatus;
    LinearLayout appList, recentList;
    ArrayList<ResolveInfo> apps = new ArrayList<>();
    ArrayList<String> recent = new ArrayList<>();
    ArrayList<String> history = new ArrayList<>();
    PackageManager pm;
    SharedPreferences prefs;
    String pendingWhatsAppCommand = "";
    String pendingCallCommand = "";

    int bg = Color.rgb(12,18,32);
    int panel = Color.rgb(28,39,58);
    int blue = Color.rgb(65,175,255);

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        pm = getPackageManager();
        prefs = getSharedPreferences("satyam_ai", MODE_PRIVATE);
        loadSavedData();
        buildDashboard();
        loadApps();
        updateViews();

        if (Intent.ACTION_ASSIST.equals(getIntent().getAction())) {
            new Handler().postDelayed(() -> startVoice(), 700);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
    }



    void buildDashboard() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(1);
        page.setPadding(18,24,18,15);
        page.setBackgroundColor(bg);

        TextView title = new TextView(this);
        title.setText("SATYAM AI");
        title.setTextColor(Color.WHITE);
        title.setTextSize(30);
        title.setTypeface(null, Typeface.BOLD);
        page.addView(title);

        TextView sub = new TextView(this);
        sub.setText("YOUR PERSONAL ASSISTANT");
        sub.setTextColor(blue);
        sub.setTextSize(12);
        page.addView(sub);

        TextView welcome = new TextView(this);
        welcome.setText("नमस्ते! मैं आपकी क्या मदद कर सकता हूँ?");
        welcome.setTextColor(Color.WHITE);
        welcome.setTextSize(16);
        welcome.setPadding(0,18,0,15);
        page.addView(welcome);

        input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("App का नाम या command लिखें...");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.LTGRAY);
        input.setPadding(14,10,14,10);
        input.setBackgroundColor(panel);
        page.addView(input);

        Button voice = makeButton("🎤  Speak to SATYAM AI");
        page.addView(voice);

        Button search = makeButton("Search / Open App");
        page.addView(search);

        Button settings = makeButton("Phone Settings");
        page.addView(settings);

        Button assistant = makeButton("Set SATYAM as Default Assistant");
        page.addView(assistant);
        Button pdfFolder = makeButton("Choose AKTU PDF Folder");
        page.addView(pdfFolder);

        Button allFiles = makeButton("Enable All Files Access");
        page.addView(allFiles);

        Button accessibility = makeButton("Enable Accessibility Navigation");
        page.addView(accessibility);

        accessibilityStatus = new TextView(this);
        accessibilityStatus.setTextColor(Color.WHITE);
        accessibilityStatus.setTextSize(13);
        page.addView(accessibilityStatus);

        Button refresh = makeButton("Refresh App List");
        page.addView(refresh);

        status = new TextView(this);
        status.setTextColor(Color.rgb(80,220,160));
        status.setTextSize(15);
        status.setPadding(4,12,4,12);
        page.addView(status);

        countView = new TextView(this);
        countView.setTextColor(blue);
        countView.setTextSize(14);
        page.addView(countView);

        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(1);

        addHeading(content,"RECENT APPS");
        recentList = new LinearLayout(this);
        recentList.setOrientation(1);
        content.addView(recentList);

        addHeading(content,"COMMAND HISTORY");
        historyView = addText(content);

        addHeading(content,"ALL AVAILABLE APPS");
        appList = new LinearLayout(this);
        appList.setOrientation(1);
        content.addView(appList);

        scroll.addView(content);
        page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        setContentView(page);

        voice.setOnClickListener(v -> startVoice());
        search.setOnClickListener(v ->
                executeCommand(input.getText().toString()));
        refresh.setOnClickListener(v -> loadApps());
        settings.setOnClickListener(v -> openSettings());
        assistant.setOnClickListener(v -> requestAssistantRole());
        pdfFolder.setOnClickListener(v -> choosePdfFolder());
        allFiles.setText("Choose PDF Folder");
        allFiles.setOnClickListener(v -> choosePdfFolder());
        accessibility.setOnClickListener(v -> {
            try {
                startActivity(new Intent(
                    android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));
            } catch (Exception e) {
                status.setText("Accessibility Settings open nahi hui");
            }
        });

        input.setOnEditorActionListener((v,action,event) -> {
            executeCommand(input.getText().toString());
            return true;
        });
    }

    Button makeButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(14);
        return b;
    }

    void addHeading(LinearLayout box,String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(blue);
        t.setTextSize(17);
        t.setTypeface(null,Typeface.BOLD);
        t.setPadding(0,20,0,8);
        box.addView(t);
    }

    TextView addText(LinearLayout box) {
        TextView t = new TextView(this);
        t.setTextColor(Color.WHITE);
        t.setTextSize(14);
        t.setPadding(4,5,4,5);
        box.addView(t);
        return t;
    }

    void startVoice() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"hi-IN");
        if (Build.VERSION.SDK_INT >= 34) {
            i.putStringArrayListExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_DETECTION_ALLOWED_LANGUAGES,
                    new ArrayList<>(Arrays.asList("hi-IN", "en-IN")));
            i.putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_DETECTION, true);
            i.putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH,
                    RecognizerIntent.LANGUAGE_SWITCH_BALANCED);
        }
        i.putExtra(RecognizerIntent.EXTRA_PROMPT,
                "SATYAM AI को command दें");

        try {
            startActivityForResult(i,10);
        } catch(Exception e) {
            status.setText("Voice recognition unavailable");
        }
    }

    @Override
    protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);

        if(request == 20 && result == RESULT_OK && data != null) {
            Uri treeUri = data.getData();
            if(treeUri != null) {
                int flags = data.getFlags() &
                        (Intent.FLAG_GRANT_READ_URI_PERMISSION |
                         Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                try {
                    getContentResolver().takePersistableUriPermission(
                            treeUri, flags);
                    prefs.edit().putString("pdf_folder", treeUri.toString()).apply();
                    status.setText("PDF folder saved successfully");
                } catch(Exception e) {
                    status.setText("Folder permission save nahi hui");
                }
            }
        }

        if(request == 10 && result == RESULT_OK && data != null) {
            ArrayList<String> words = data.getStringArrayListExtra(
                    RecognizerIntent.EXTRA_RESULTS);
            if(words != null && !words.isEmpty()) {
                String[] choices = words.toArray(new String[0]);

                new AlertDialog.Builder(this)
                    .setTitle("Sahi voice command chunein")
                    .setItems(choices, (dialog, which) -> {
                        String spoken = choices[which];
                        input.setText(spoken);

                        new AlertDialog.Builder(this)
                            .setTitle("SATYAM AI ne ye suna:")
                            .setMessage(spoken)
                            .setPositiveButton("Continue", (d, w) ->
                                executeCommand(spoken))
                            .setNegativeButton("Cancel", null)
                            .show();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            }
        }
    }

    void loadApps() {
        appList.removeAllViews();
        apps.clear();

        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> found =
                pm.queryIntentActivities(intent,0);

        Collections.sort(found,(a,b) ->
                a.loadLabel(pm).toString().compareToIgnoreCase(
                        b.loadLabel(pm).toString()));

        for(ResolveInfo app : found) {
            if(app.activityInfo.packageName.equals(getPackageName()))
                continue;

            apps.add(app);

            Button item = makeButton(app.loadLabel(pm).toString());
            item.setOnClickListener(v -> launch(app));
            appList.addView(item);
        }

        countView.setText("Available Apps: " + apps.size());
        status.setText("App list updated");
    }

    String normalize(String s) {
        return s.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]","");
    }

    String transliterateHindi(String s) {
        StringBuilder out = new StringBuilder();

        String[][] consonants = {
            {"क","k"},{"ख","kh"},{"ग","g"},{"घ","gh"},{"ङ","ng"},
            {"च","ch"},{"छ","chh"},{"ज","j"},{"झ","jh"},{"ञ","ny"},
            {"ट","t"},{"ठ","th"},{"ड","d"},{"ढ","dh"},{"ण","n"},
            {"त","t"},{"थ","th"},{"द","d"},{"ध","dh"},{"न","n"},
            {"प","p"},{"फ","ph"},{"ब","b"},{"भ","bh"},{"म","m"},
            {"य","y"},{"र","r"},{"ल","l"},{"व","v"},
            {"श","sh"},{"ष","sh"},{"स","s"},{"ह","h"}
        };

        String[][] vowels = {
            {"अ","a"},{"आ","aa"},{"इ","i"},{"ई","ii"},
            {"उ","u"},{"ऊ","uu"},{"ऋ","ri"},{"ए","e"},
            {"ऐ","ai"},{"ओ","o"},{"औ","au"}
        };

        String[][] matras = {
            {"ा","aa"},{"ि","i"},{"ी","ii"},{"ु","u"},
            {"ू","uu"},{"ृ","ri"},{"े","e"},{"ै","ai"},
            {"ो","o"},{"ौ","au"}
        };

        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            String mapped = null;

            if (Character.isWhitespace(s.charAt(i))) {
                if (out.length() > 0 && out.charAt(out.length()-1) == 'a')
                    out.deleteCharAt(out.length()-1);
                continue;
            }

            for (String[] pair : consonants)
                if (pair[0].equals(ch)) { mapped = pair[1] + "a"; break; }

            if (mapped == null) {
                for (String[] pair : vowels)
                    if (pair[0].equals(ch)) { mapped = pair[1]; break; }
            }

            if (mapped == null) {
                for (String[] pair : matras)
                    if (pair[0].equals(ch)) {
                        if (out.length() > 0 && out.charAt(out.length()-1) == 'a')
                            out.deleteCharAt(out.length()-1);
                        mapped = pair[1];
                        break;
                    }
            }

            if (mapped != null) out.append(mapped);
            else if (ch.equals("्")) {
                if (out.length() > 0 && out.charAt(out.length()-1) == 'a')
                    out.deleteCharAt(out.length()-1);
            } else if (ch.equals("ं") || ch.equals("ँ")) out.append("n");
            else if (ch.equals("ः")) out.append("h");
            else if (ch.equals("़")) { }
            else if (ch.matches("[a-zA-Z0-9]")) out.append(ch);
        }

        if (out.length() > 0 && out.charAt(out.length()-1) == 'a') {
            out.deleteCharAt(out.length()-1);
        }

        return out.toString();
    }

    String canonicalContactName(String name) {
        String cleaned = name.toLowerCase(Locale.ROOT)
            .replaceAll("[^\\p{L}\\p{N}\\s]", " ")
            .trim();

        cleaned = cleaned.replaceAll(
            "(?i)\\s*(bhai|भाई|bro|ब्रो|bhaiya|भैया|ji|jii|जी|sir)$", ""
        ).trim();

        String n = normalize(cleaned);

        if (n.equals("अमित")) return "amit";
        if (n.equals("मयंक")) return "mayank";

        String[] birendraVariants = {
            "बिरेंद्र", "बिरेन्द्र", "वीरेंद्र", "विरेंद्र",
            "बिरेन", "बिरेंदर", "birender", "virendra",
            "veerendra", "birendra", "birindar"
        };

        for (String variant : birendraVariants) {
            if (n.equals(normalize(variant))) return "birendra";
        }

        return normalize(transliterateHindi(cleaned));
    }

    String englishAlias(String s) {
        String[][] aliases = {
            {"प्ले स्टोर","playstore"},
            {"प्लेस्टोर","playstore"},
            {"डेटा स्ट्रक्चर","data structure"},
            {"डाटा स्ट्रक्चर","data structure"},
            {"प्रश्न पत्र","question paper"},
            {"पिछले साल","previous year"},
            {"ए के टी यू","aktu"},
            {"डी एस टी एल","dstl"},
            {"सी ओ ए","coa"},
            {"यू एच वी","uhv"},
            {"लिनियर अलजेब्रा","linear algebra"},
            {"लीनियर अलजेब्रा","linear algebra"},
            {"यूट्यूब","youtube"},
            {"युट्यूब","youtube"},
            {"व्हाट्सएप","whatsapp"},
            {"व्हाट्सऐप","whatsapp"},
            {"वाट्सएप","whatsapp"},
            {"व्हाट्स अप","whatsapp"},
            {"इंस्टाग्राम","instagram"},
            {"फेसबुक","facebook"},
            {"क्रोम","chrome"},
            {"कैनवा","canva"},
            {"कनवा","canva"},
            {"कैमरा","camera"},
            {"कैलकुलेटर","calculator"},
            {"गूगल","google"},
            {"जीमेल","gmail"},
            {"मैप्स","maps"},
            {"मैप","maps"},
            {"सेटिंग्स","settings"},
            {"सेटिंग","settings"},
            {"एक्टू","aktu"},
            {"मैथ","math"},
            {"गणित","math"},
            {"कंप्यूटर","computer"},
            {"कम्प्यूटर","computer"},
            {"डीएसटीएल","dstl"},
            {"डीएस","ds"},
            {"सीओए","coa"},
            {"यूएचवी","uhv"},
            {"बजाओ","play"},
            {"चलाओ","play"},
            {"गाना","song"},
            {"गाने","songs"},
            {"संगीत","music"},
            {"खोल दीजिए","open"},
            {"खोल दो","open"},
            {"खोलना","open"},
            {"खोलो","open"},
            {"खोल","open"},
            {"चालू करो","open"},
            {"ओपन करो","open"},
            {"ओपन","open"},
            {"भेजो","send"},
            {"भेजिए","send"},
            {"भेज","send"},
            {"लिखो","write"},
            {"लिखिए","write"},
            {"लिख","write"},
            {"कॉल","call"},
            {"फोन","call"},
            {"को","ko"},
            {"और","and"},
            {"मुझे",""},
            {"जरा",""},
            {"प्लीज","please"}
        };

        String result = s.toLowerCase(Locale.ROOT);
        for (String[] pair : aliases) {
            result = result.replace(pair[0], pair[1]);
        }
        return result.replaceAll("\\s+", " ").trim();
    }

    String cleanCommand(String command) {
        String q = englishAlias(command);

        String[] remove = {
            "please open", "please", "open app",
            "app kholo", "app open", "launch",
            "start", "khol do", "kholo", "khol",
            "open", "कर दीजिए", "कर दो", "करना",
            "करो", "कर", "जाओ", "जाइए"
        };

        for (String word : remove) {
            q = q.replace(word, " ");
        }

        return q.replaceAll("\\s+", " ").trim();
    }

    int distance(String a,String b) {
        int[][] d = new int[a.length()+1][b.length()+1];

        for(int i=0;i<=a.length();i++) d[i][0]=i;
        for(int j=0;j<=b.length();j++) d[0][j]=j;

        for(int i=1;i<=a.length();i++) {
            for(int j=1;j<=b.length();j++) {
                int cost = a.charAt(i-1)==b.charAt(j-1) ? 0 : 1;
                d[i][j] = Math.min(
                    Math.min(d[i-1][j]+1,d[i][j-1]+1),
                    d[i-1][j-1]+cost);
            }
        }
        return d[a.length()][b.length()];
    }

    double similarity(String a,String b) {
        if(a.isEmpty() || b.isEmpty()) return 0;
        return 1.0 - (double)distance(a,b) /
                Math.max(a.length(),b.length());
    }


    void handleCallCommand(String command) {
        if (Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission(Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {
            pendingCallCommand = command;
            requestPermissions(
                new String[]{Manifest.permission.READ_CONTACTS}, 30);
            status.setText("Contacts permission allow karein");
            return;
        }

        String q = command.toLowerCase(Locale.ROOT)
            .replace("कॉल", "call")
            .replace("फोन", "phone")
            .replace("करो", "karo")
            .replace("लगाओ", "lagao")
            .replaceAll("\\s+", " ").trim();

        q = q.replaceFirst("(?i)^please\\s+", "");
        q = q.replaceFirst("(?i)^(?:call|phone)\\s+", "");
        q = q.replaceFirst(
            "(?i)\\s+(?:ko\\s*)?(?:call|phone)\\s*(?:karo|kar|lagao|lagana)?$", "");
        q = q.replaceFirst("(?i)\\s+ko$", "").trim();

        if (q.isEmpty()) {
            status.setText("Kiska call karna hai? Naam boliye");
            return;
        }

        String wanted = canonicalContactName(q);
        java.util.LinkedHashMap<String, String> matches =
            new java.util.LinkedHashMap<>();

        try (Cursor c = getContentResolver().query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            new String[]{
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            }, null, null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC")) {

            if (c != null) {
                while (c.moveToNext()) {
                    String name = c.getString(0);
                    String number = c.getString(1);

                    if (name == null || number == null) continue;

                    String candidate = canonicalContactName(name);
                    double score = similarity(candidate, wanted);

                    if (candidate.equals(wanted) ||
                        (wanted.length() >= 4 &&
                         candidate.startsWith(wanted))) {
                        String digits = number.replaceAll("\\D", "");
                        if (!digits.isEmpty()) matches.put(digits, name);
                    }
                }
            }
        } catch (Exception e) {
            status.setText("Contact search failed");
            return;
        }

        if (matches.isEmpty()) {
            status.setText("Contact nahi mila: " + q);
            return;
        }

        String[] numbers = matches.keySet().toArray(new String[0]);
        String[] names = matches.values().toArray(new String[0]);

        if (numbers.length == 1) {
            confirmDial(names[0], numbers[0]);
        } else {
            new AlertDialog.Builder(this)
                .setTitle("Kaunsa contact?")
                .setItems(names, (dialog, which) ->
                    confirmDial(names[which], numbers[which]))
                .setNegativeButton("Cancel", null)
                .show();
        }
    }

    void confirmDial(String name, String number) {
        new AlertDialog.Builder(this)
            .setTitle("Call confirm karein")
            .setMessage(name + "\\n" + number)
            .setPositiveButton("Open Dialer", (dialog, which) -> {
                try {
                    Intent dial = new Intent(
                        Intent.ACTION_DIAL,
                        Uri.fromParts("tel", number, null));
                    startActivity(dial);
                } catch (Exception e) {
                    status.setText("Dialer open nahi hua");
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }


    void handleMusicCommand(String command) {
        String query = command
            .replace("गाने", " ")
            .replace("गाना", " ")
            .replace("संगीत", " ")
            .replaceAll("(?i)\\b(play|music|song|songs|gana|gane|chalao|chala|bajao|baja|search|karo|please|open|kholo)\\b", " ")
            .replaceAll("\\s+", " ").trim();

        if (query.isEmpty()) {
            String[] musicApps = {
                "YouTube Music", "Spotify", "JioSaavn", "Gaana",
                "Amazon Music", "YouTube"
            };

            for (String target : musicApps) {
                for (ResolveInfo app : apps) {
                    String label = app.loadLabel(pm).toString();
                    if (normalize(label).contains(normalize(target))) {
                        launch(app);
                        return;
                    }
                }
            }

            query = "popular music";
        }

        try {
            Uri uri = Uri.parse(
                "https://www.youtube.com/results?search_query=" +
                Uri.encode(query));

            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            startActivity(intent);
            status.setText("Music search: " + query);
        } catch (Exception e) {
            status.setText("Music search open nahi hui");
        }
    }


    void handleInstagramCommand(String command) {
        for (ResolveInfo app : apps) {
            String packageName = app.activityInfo.packageName;
            String label = app.loadLabel(pm).toString();

            if (packageName.equals("com.instagram.android") ||
                normalize(label).contains("instagram")) {
                launch(app);
                status.setText("Instagram opened. Profile aur message verify karein.");
                return;
            }
        }

        try {
            startActivity(new Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.instagram.com/")));
            status.setText("Instagram website opened");
        } catch (Exception e) {
            status.setText("Instagram open nahi hua");
        }
    }

    void executeCommand(String command) {
        if(command == null || command.trim().isEmpty()) {
            status.setText("Command likhiye ya boliye");
            return;
        }

        addHistory(command);

        String lowerCommand = command.toLowerCase(Locale.ROOT)
                .replace("व्हाट्सएप", "whatsapp")
                .replace("व्हाट्सऐप", "whatsapp")
                .replace("व्हाट्स अप", "whatsapp")
                .replace("whats app", "whatsapp");

        boolean hasWhatsApp = lowerCommand.contains("whatsapp");
        boolean hasRecipient = java.util.regex.Pattern.compile(
                "(?iu)(?:\\bko\\b|को)")
                .matcher(lowerCommand).find();
        boolean hasMessageAction =
                lowerCommand.contains("लिख")
                || lowerCommand.contains("likh")
                || lowerCommand.contains("भेज")
                || lowerCommand.contains("bhej")
                || lowerCommand.contains("message")
                || lowerCommand.contains("msg")
                || lowerCommand.contains("मैसेज")
                || lowerCommand.contains("करो")
                || lowerCommand.contains("karo")
                || lowerCommand.contains("hello")
                || lowerCommand.contains("hlo");

        if (hasWhatsApp && hasRecipient && hasMessageAction) {
            handleWhatsAppCommand(command);
            return;
        }

        boolean hasCall = lowerCommand.contains("call")
                || lowerCommand.contains("कॉल")
                || lowerCommand.contains("फोन");

        if (hasCall) {
            handleCallCommand(command);
            return;
        }

        boolean hasMusic = lowerCommand.contains("music")
                || lowerCommand.contains("song")
                || lowerCommand.contains("गाना")
                || lowerCommand.contains("गाने")
                || lowerCommand.contains("संगीत")
                || lowerCommand.contains("gana")
                || lowerCommand.contains("gane");

        if (hasMusic) {
            handleMusicCommand(command);
            return;
        }

        if (lowerCommand.contains("instagram") ||
            lowerCommand.contains("इंस्टाग्राम")) {
            handleInstagramCommand(command);
            return;
        }

        String q = cleanCommand(command);
        String alias = englishAlias(q);
        String n = normalize(alias);

        if(isFileCommand(command)) {
            searchPdf(command);
            return;
        }

        if(n.contains("settings") || q.contains("सेटिंग")) {
            openSettings();
            return;
        }

        if(n.contains("refresh")) {
            loadApps();
            return;
        }

        ResolveInfo best = null;
        double bestScore = 0;

        for(ResolveInfo app : apps) {
            String label = app.loadLabel(pm).toString();
            String appName = normalize(englishAlias(label));

            double score = similarity(n,appName);

            if(n.equals(appName) || appName.contains(n)
                    || n.contains(appName))
                score = Math.max(score,0.90);

            if(score > bestScore) {
                bestScore = score;
                best = app;
            }
        }

        if(best == null || bestScore < 0.55) {
            status.setText("App nahi mila: " + command);
            return;
        }

        launch(best);
    }




    void handleWhatsAppCommand(String command) {
        if (Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission(Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {
            pendingWhatsAppCommand = command;
            requestPermissions(
                new String[]{Manifest.permission.READ_CONTACTS}, 30);
            status.setText("Contacts permission allow karein");
            return;
        }

        String q = command
            .replace("व्हाट्सएप", "whatsapp")
            .replace("व्हाट्सऐप", "whatsapp")
            .replaceAll("\\s+", " ").trim();

        q = q.replaceFirst("(?i)^.*?whatsapp", "").trim();
        q = q.replaceFirst(
            "^(?:(?:में|me|पर|par)\\s*)?(?:(?:खोलो|खोल|जाओ|open|launch|jao|kholo)\\s*)?(?:(?:और|aur|and)\\s*)?", "");

        java.util.regex.Matcher matcher =
            java.util.regex.Pattern.compile(
                "^(.+?)\\s+(?:को|ko)\\s+(.+)$",
                java.util.regex.Pattern.CASE_INSENSITIVE
            ).matcher(q);

        if (!matcher.find()) {
            status.setText("उदाहरण: WhatsApp खोलो और Rahul को Hi लिखो");
            return;
        }

        String contactName = matcher.group(1).trim();
        String message = matcher.group(2).trim();
        message = message
            .replaceAll("(?i)^(?:(?:msg|message|मैसेज|संदेश)\\s*(?:(?:karo|करो)\\s*)?|(?:karo|करो)\\s*(?:msg|message|मैसेज|संदेश)\\s*)", "")
            .replaceAll("(?i)\\s*(?:(?:msg|message|मैसेज|संदेश)\\s*)?(?:karo|करो|bhejo|भेजो|bhej|भेज|send|likho|लिखो|likh|लिख)$", "")
            .trim();

        if (contactName.isEmpty()) {
            status.setText("Contact aur message dobara boliye");
            return;
        }

        String wanted = canonicalContactName(contactName);
        if (wanted.isEmpty()) {
            status.setText("Contact name samajh nahi aaya");
            return;
        }

        java.util.LinkedHashMap<String, String> matches =
            new java.util.LinkedHashMap<>();

        try (Cursor c = getContentResolver().query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            new String[]{
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            }, null, null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC")) {

            if (c != null) {
                while (c.moveToNext()) {
                    String name = c.getString(0);
                    String number = c.getString(1);

                    if (name != null && number != null) {
                        String candidate = canonicalContactName(name);
                        double score = similarity(candidate, wanted);

                        boolean exact = candidate.equals(wanted);
                        boolean prefix = wanted.length() >= 4 &&
                                candidate.startsWith(wanted);
                        boolean containsName = wanted.length() >= 3
                                && candidate.contains(wanted);
                        if (exact || prefix || containsName) {
                            String digits = number.replaceAll("\\D", "");
                            if (digits.length() == 10) digits = "91" + digits;
                            if (!digits.isEmpty()) matches.put(digits, name);
                        }
                    }
                }
            }
        } catch (Exception e) {
            status.setText("Contact search failed");
            return;
        }

        if (matches.isEmpty()) {
            status.setText("Exact contact nahi mila: " + contactName);
            return;
        }

        String[] numbers = matches.keySet().toArray(new String[0]);
        String[] names = matches.values().toArray(new String[0]);
        final String whatsappMessage = message;

        new AlertDialog.Builder(this)
            .setTitle("Contact confirm karein")
            .setItems(names, (dialog, which) -> {
                if (whatsappMessage.isEmpty()) {
                    openWhatsAppDraft(numbers[which], "");
                    status.setText("Chat opened. Ab apna message boliye.");
                } else {
                    openWhatsAppDraft(numbers[which], whatsappMessage);
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    void openWhatsAppDraft(String digits, String message) {
        try {
            Uri uri = Uri.parse("https://wa.me/" + digits +
                "?text=" + Uri.encode(message));

            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            intent.setPackage("com.whatsapp");
            startActivity(intent);
            status.setText("Message draft ready. Check before sending.");
        } catch (Exception e) {
            try {
                Intent fallback = new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://wa.me/" + digits +
                        "?text=" + Uri.encode(message)));
                startActivity(fallback);
            } catch (Exception ex) {
                status.setText("WhatsApp open nahi hua");
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(
        int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults);

        if (requestCode == 30) {
            if (grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                String command = pendingWhatsAppCommand;
                pendingWhatsAppCommand = "";
                String callCommand = pendingCallCommand;
                pendingCallCommand = "";

                if (command != null && !command.isEmpty()) {
                    executeCommand(command);
                } else if (callCommand != null && !callCommand.isEmpty()) {
                    executeCommand(callCommand);
                }
            } else {
                pendingWhatsAppCommand = "";
                pendingCallCommand = "";
                status.setText("Contacts permission required");
            }
        }
    }




    boolean isFileCommand(String command) {
        String q = command.toLowerCase(Locale.ROOT);
        return isPdfCommand(command) ||
                q.contains("doc") || q.contains("word") ||
                q.contains("text") || q.contains("txt") ||
                q.contains("दस्तावेज") || q.contains("फाइल");
    }

    void searchDeviceFiles(String command) {
        String terms = pdfSearchTerms(command);
        String[] extensions = {".pdf", ".doc", ".docx", ".txt"};

        if (terms.isEmpty()) {
            status.setText("फाइल का नाम बोलें, जैसे Math PDF खोलो");
            return;
        }

        Uri collection = MediaStore.Files.getContentUri("external");
        String[] projection = {
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.MIME_TYPE
        };

        ArrayList<String> tokens = new ArrayList<>();
        for (String word : terms.split("\\s+")) {
            String token = normalize(englishAlias(word));
            if (token.length() >= 2) tokens.add(token);
        }

        try (Cursor cursor = getContentResolver().query(
                collection, projection, null, null,
                MediaStore.Files.FileColumns.DISPLAY_NAME + " COLLATE NOCASE ASC")) {

            if (cursor == null) {
                status.setText("File search unavailable");
                return;
            }

            Uri foundUri = null;
            String foundName = null;
            int scanned = 0;

            while (cursor.moveToNext() && scanned < 10000) {
                scanned++;

                String name = cursor.getString(1);
                if (name == null) continue;

                String lower = name.toLowerCase(Locale.ROOT);
                boolean supported = false;
                for (String ext : extensions) {
                    if (lower.endsWith(ext)) {
                        supported = true;
                        break;
                    }
                }
                if (!supported) continue;

                String normalized = normalize(englishAlias(name));
                boolean matches = true;

                for (String token : tokens) {
                    if (!normalized.contains(token)) {
                        matches = false;
                        break;
                    }
                }

                if (matches) {
                    long id = cursor.getLong(0);
                    foundUri = ContentUris.withAppendedId(collection, id);
                    foundName = name;
                    break;
                }
            }

            if (foundUri == null) {
                status.setText("Matching file nahi mili: " + terms);
                return;
            }

            String mime = getContentResolver().getType(foundUri);
            if (mime == null) mime = "*/*";

            Intent open = new Intent(Intent.ACTION_VIEW);
            open.setDataAndType(foundUri, mime);
            open.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(open);
            status.setText("Opening: " + foundName);

        } catch (Exception e) {
            status.setText("File open nahi hui. Compatible viewer check karein");
        }
    }

    void choosePdfFolder() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION |
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, 20);
            status.setText("Documents में SATYAM-PAPERS folder चुनें");
        } catch(Exception e) {
            status.setText("Folder picker unavailable");
        }
    }

    boolean isPdfCommand(String command) {
        String q = command.toLowerCase(Locale.ROOT);
        return q.contains("pdf") || q.contains("paper") ||
                q.contains("पेपर") || q.contains("पीडीएफ") ||
                q.contains("फाइल") || q.contains("file") ||
                q.contains("document") || q.contains("दस्तावेज");
    }

    String pdfSearchTerms(String command) {
        String q = englishAlias(command).toLowerCase(Locale.ROOT);
        String[] remove = {
            "aktu", "open", "please", "launch", "start",
            "khol do", "kholo", "khol", "खोल दीजिए",
            "खोल दो", "खोलना", "खोलो", "खोल",
            "पेपर", "पीडीएफ", "फाइल", "दस्तावेज",
            "paper", "pdf", "file", "document",
            "डाउनलोड", "download", "मेरा", "मेरी"
        };

        for(String word : remove) q = q.replace(word, " ");

        return q.replaceAll("[^\\p{L}\\p{N} ]", " ")
                .replaceAll("\\s+", " ").trim();
    }

    void searchPdf(String command) {
        String saved = prefs.getString("pdf_folder", "");

        if(saved.isEmpty()) {
            status.setText("पहले Choose AKTU PDF Folder दबाकर folder चुनें");
            return;
        }

        try {
            Uri treeUri = Uri.parse(saved);
            DocumentFile root = DocumentFile.fromTreeUri(this, treeUri);

            if(root == null || !root.canRead()) {
                status.setText("PDF folder access unavailable. Folder फिर चुनें");
                return;
            }

            String terms = pdfSearchTerms(command);

            if(terms.isEmpty()) {
                status.setText("जैसे बोलें: AKTU Math paper kholo");
                return;
            }

            ArrayList<DocumentFile> matches = new ArrayList<>();
            findPdfFiles(root, terms, matches, 0, new int[]{0});

            if(matches.isEmpty()) {
                status.setText("Matching PDF nahi mila: " + terms);
                return;
            }

            DocumentFile file = matches.get(0);
            Intent open = new Intent(Intent.ACTION_VIEW);
            open.setDataAndType(file.getUri(), "application/pdf");
            open.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(open);
            status.setText("Opening PDF: " + file.getName());

        } catch(Exception e) {
            status.setText("PDF open nahi hua. PDF viewer check karein");
        }
    }

    void findPdfFiles(DocumentFile folder, String terms,
                      ArrayList<DocumentFile> matches,
                      int depth, int[] scanned) {
        if(depth > 8 || scanned[0] > 1500 || folder == null) return;

        for(DocumentFile file : folder.listFiles()) {
            if(++scanned[0] > 1500) return;

            if(file.isDirectory()) {
                findPdfFiles(file, terms, matches, depth + 1, scanned);
            } else if(file.isFile()) {
                String name = file.getName();
                if(name == null || !name.toLowerCase(Locale.ROOT).endsWith(".pdf"))
                    continue;

                String normalizedName = normalize(englishAlias(name));
                int score = 0;

                for(String word : terms.split("\\s+")) {
                    String token = normalize(englishAlias(word));
                    if(token.length() >= 2 && normalizedName.contains(token))
                        score++;
                }

                if(score > 0) matches.add(file);
            }
        }
    }

    void openSettings() {
        try {
            startActivity(new Intent(
                    android.provider.Settings.ACTION_SETTINGS));
            status.setText("Opening Phone Settings");
        } catch(Exception e) {
            status.setText("Settings unavailable");
        }
    }

    void launch(ResolveInfo app) {
        String name = app.loadLabel(pm).toString();
        Intent intent = pm.getLaunchIntentForPackage(
                app.activityInfo.packageName);

        if(intent == null) {
            status.setText("Launch unavailable: " + name);
            return;
        }

        try {
            addRecent(name);
            status.setText("Opening: " + name);
            startActivity(intent);
        } catch(Exception e) {
            status.setText("App open nahi hua: " + name);
        }
    }

    void addRecent(String name) {
        recent.remove(name);
        recent.add(0,name);

        while(recent.size()>8)
            recent.remove(recent.size()-1);

        saveData();
        updateViews();
    }

    void addHistory(String command) {
        history.remove(command);
        history.add(0,command);

        while(history.size()>20)
            history.remove(history.size()-1);

        saveData();
        updateViews();
    }

    void updateViews() {
        if(historyView != null) {
            historyView.setText(history.isEmpty()
                    ? "No command history"
                    : android.text.TextUtils.join("\n",history));
        }

        if(recentList != null) {
            recentList.removeAllViews();

            if(recent.isEmpty()) {
                TextView empty = new TextView(this);
                empty.setText("No recent apps");
                empty.setTextColor(Color.LTGRAY);
                recentList.addView(empty);
            } else {
                for(String name : recent) {
                    Button b = makeButton(name);
                    b.setOnClickListener(v -> executeCommand(name));
                    recentList.addView(b);
                }
            }
        }
    }

    void saveData() {
        prefs.edit()
            .putString("recent",
                android.text.TextUtils.join("|||",recent))
            .putString("history",
                android.text.TextUtils.join("|||",history))
            .apply();
    }

    void loadSavedData() {
        String r = prefs.getString("recent","");
        String h = prefs.getString("history","");

        if(!r.isEmpty())
            recent.addAll(Arrays.asList(r.split("\\Q|||\\E")));

        if(!h.isEmpty())
            history.addAll(Arrays.asList(h.split("\\Q|||\\E")));
    }

    void requestAssistantRole() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            Toast.makeText(this, "Default Assistant role needs Android 10 or newer",
                    Toast.LENGTH_LONG).show();
            return;
        }

        android.app.role.RoleManager roles =
                getSystemService(android.app.role.RoleManager.class);

        if (roles == null ||
                !roles.isRoleAvailable(android.app.role.RoleManager.ROLE_ASSISTANT)) {
            Toast.makeText(this, "Assistant role is not available on this phone",
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (roles.isRoleHeld(android.app.role.RoleManager.ROLE_ASSISTANT)) {
            Toast.makeText(this, "SATYAM AI is already the Default Assistant",
                    Toast.LENGTH_LONG).show();
            return;
        }

        startActivityForResult(
                roles.createRequestRoleIntent(
                        android.app.role.RoleManager.ROLE_ASSISTANT),
                701
        );
    }

}
