package dev.rustcraft.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Native Rustcraft launcher. The selected version and username are written to launch.txt. */
public final class LauncherActivity extends Activity {
    private static final String PREFS = "rustcraft_launcher";
    private static final String KEY_VERSION = "selected_version";
    private static final String KEY_USERNAME = "local_username";
    private static final int BG = Color.rgb(28, 17, 5);
    private static final int PANEL = Color.rgb(43, 29, 13);
    private static final int PANEL_DARK = Color.rgb(22, 16, 9);
    private static final int GOLD = Color.rgb(190, 119, 18);
    private static final int CREAM = Color.rgb(246, 224, 177);
    private static final int MUTED = Color.rgb(181, 158, 120);

    private static final String[] SUPPORTED_VERSIONS = {
        "26.3", "26.2", "26.1.2", "26.1.1", "26.1",
        "1.21.11", "1.21.10", "1.21.9", "1.21.8", "1.21.7",
        "1.21.6", "1.21.5", "1.21.4", "1.21.3", "1.21.2",
        "1.21.1", "1.21", "1.20.6", "1.20.5", "1.20.4",
        "1.20.3", "1.20.2", "1.20.1", "1.20"
    };

    private Spinner versionSpinner;
    private EditText usernameInput;
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int screenWidth = (int) (getResources().getDisplayMetrics().widthPixels
            / getResources().getDisplayMetrics().density);
        boolean wide = screenWidth >= 760;

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(wide ? 24 : 16), dp(16), dp(wide ? 24 : 16), dp(16));
        page.setBackgroundColor(BG);

        page.addView(buildTopBar(), matchWrap());

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        LinearLayout.LayoutParams bodyParams = matchWrap();
        bodyParams.topMargin = dp(18);
        page.addView(body, bodyParams);

        if (wide) body.addView(buildSidebar(), new LinearLayout.LayoutParams(dp(64), -1));

        LinearLayout center = buildCenterPanel(wide);
        LinearLayout.LayoutParams centerParams = new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, wide ? 1f : 0f);
        if (!wide) centerParams.width = LinearLayout.LayoutParams.MATCH_PARENT;
        if (wide) {
            centerParams.leftMargin = dp(22);
            centerParams.rightMargin = dp(22);
        }
        body.addView(center, centerParams);

        LinearLayout actions = buildActionPanel(wide);
        LinearLayout.LayoutParams actionParams = wide
            ? new LinearLayout.LayoutParams(dp(230), -2)
            : matchWrap();
        if (!wide) actionParams.topMargin = dp(16);
        body.addView(actions, actionParams);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        scroll.addView(page);
        setContentView(scroll);
    }

    private View buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setOrientation(LinearLayout.HORIZONTAL);

        TextView mark = new TextView(this);
        mark.setText("R");
        mark.setTextColor(CREAM);
        mark.setTextSize(25);
        mark.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(round(GOLD, 18));
        bar.addView(mark, new LinearLayout.LayoutParams(dp(48), dp(48)));

        TextView title = new TextView(this);
        title.setText("RUSTCRAFT");
        title.setTextColor(CREAM);
        title.setTextSize(18);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, -2, 1f);
        titleParams.leftMargin = dp(12);
        bar.addView(title, titleParams);

        TextView profile = new TextView(this);
        profile.setText("  " + getSavedUsername() + "  ");
        profile.setTextColor(CREAM);
        profile.setTextSize(13);
        profile.setGravity(Gravity.CENTER);
        profile.setBackground(round(PANEL, 22));
        profile.setPadding(dp(8), dp(10), dp(8), dp(10));
        bar.addView(profile);
        return bar;
    }

    private View buildSidebar() {
        LinearLayout rail = new LinearLayout(this);
        rail.setOrientation(LinearLayout.VERTICAL);
        rail.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        String[] icons = {"▶", "⌘", "▣", "▤", "⚙"};
        String[] labels = {"Play", "Controls", "World", "Info", "Settings"};
        for (int i = 0; i < icons.length; i++) {
            TextView item = new TextView(this);
            item.setText(icons[i]);
            item.setTextSize(22);
            item.setTextColor(i == 0 ? CREAM : MUTED);
            item.setGravity(Gravity.CENTER);
            item.setBackground(round(i == 0 ? GOLD : PANEL_DARK, 16));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(52), dp(48));
            p.bottomMargin = dp(10);
            rail.addView(item, p);
            item.setContentDescription(labels[i]);
            if (i > 0) item.setOnClickListener(v -> showInfo(
                labels[rail.indexOfChild(v)], "These options are currently managed inside the game."));
        }
        return rail;
    }

    private LinearLayout buildCenterPanel(boolean wide) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(wide ? 24 : 18), dp(20), dp(wide ? 24 : 18), dp(20));
        panel.setBackground(round(PANEL_DARK, 22));

        LinearLayout tabs = new LinearLayout(this);
        tabs.setGravity(Gravity.CENTER);
        tabs.setBackground(round(PANEL, 24));
        tabs.addView(tab("RUST", true), new LinearLayout.LayoutParams(0, dp(40), 1f));
        tabs.addView(tab("JAVA", false), new LinearLayout.LayoutParams(0, dp(40), 1f));
        tabs.addView(tab("???", false), new LinearLayout.LayoutParams(0, dp(40), 1f));
        panel.addView(tabs, matchWrap());

        TextView hero = new TextView(this);
        hero.setText("R");
        hero.setTextColor(CREAM);
        hero.setTextSize(wide ? 112 : 76);
        hero.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        hero.setGravity(Gravity.CENTER);
        hero.setBackground(round(Color.rgb(54, 35, 12), 26));
        LinearLayout.LayoutParams heroParams = matchWrap();
        heroParams.topMargin = dp(22);
        heroParams.bottomMargin = dp(14);
        heroParams.height = dp(wide ? 190 : 130);
        panel.addView(hero, heroParams);

        TextView welcome = new TextView(this);
        welcome.setText("Ready for your next world?");
        welcome.setTextColor(CREAM);
        welcome.setTextSize(21);
        welcome.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        welcome.setGravity(Gravity.CENTER);
        panel.addView(welcome, matchWrap());

        TextView desc = new TextView(this);
        desc.setText("Choose a game version and player name, then jump into Rustcraft.");
        desc.setTextColor(MUTED);
        desc.setTextSize(13);
        desc.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams descParams = matchWrap();
        descParams.topMargin = dp(7);
        descParams.bottomMargin = dp(20);
        panel.addView(desc, descParams);

        TextView versionLabel = label("GAME VERSION");
        panel.addView(versionLabel, matchWrap());
        versionSpinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_item, SUPPORTED_VERSIONS);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        versionSpinner.setAdapter(adapter);
        LinearLayout.LayoutParams spinnerParams = matchWrap();
        spinnerParams.topMargin = dp(7);
        spinnerParams.bottomMargin = dp(14);
        panel.addView(versionSpinner, spinnerParams);

        int selected = Arrays.asList(SUPPORTED_VERSIONS).indexOf(
            getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_VERSION, readConfiguredVersion()));
        versionSpinner.setSelection(selected >= 0 ? selected : 0);

        panel.addView(label("PLAYER NAME"), matchWrap());
        usernameInput = new EditText(this);
        usernameInput.setSingleLine(true);
        usernameInput.setTextColor(CREAM);
        usernameInput.setHintTextColor(MUTED);
        usernameInput.setHint("Local player name");
        usernameInput.setText(getSavedUsername());
        usernameInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        usernameInput.setPadding(dp(14), dp(8), dp(14), dp(8));
        usernameInput.setBackground(round(PANEL, 12));
        LinearLayout.LayoutParams userParams = matchWrap();
        userParams.topMargin = dp(7);
        userParams.bottomMargin = dp(14);
        panel.addView(usernameInput, userParams);

        Button launch = new Button(this);
        launch.setText("▶   PLAY RUSTCRAFT");
        launch.setTextColor(Color.WHITE);
        launch.setTextSize(15);
        launch.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        launch.setAllCaps(false);
        launch.setBackground(round(GOLD, 16));
        panel.addView(launch, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(54)));
        launch.setOnClickListener(v -> confirmAssetDownload());

        status = new TextView(this);
        status.setText("Selected version assets download automatically when needed.");
        status.setTextColor(MUTED);
        status.setTextSize(12);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusParams = matchWrap();
        statusParams.topMargin = dp(12);
        panel.addView(status, statusParams);
        return panel;
    }

    private LinearLayout buildActionPanel(boolean wide) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        String[] names = {"Accounts", "Logs", "Donate", "Report", "Info", "Manage"};
        String[] symbols = {"♟", "▤", "$", "△", "ⓘ", "◇"};
        for (int i = 0; i < names.length; i++) {
            final int item = i;
            LinearLayout card = new LinearLayout(this);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(14), 0, dp(12), 0);
            card.setBackground(round(PANEL, 15));
            TextView icon = new TextView(this);
            icon.setText(symbols[i]);
            icon.setTextColor(i == 2 ? Color.rgb(76, 195, 126) : CREAM);
            icon.setTextSize(23);
            card.addView(icon);
            TextView name = new TextView(this);
            name.setText(names[i]);
            name.setTextColor(CREAM);
            name.setTextSize(14);
            name.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(-2, -2);
            nameParams.leftMargin = dp(13);
            card.addView(name, nameParams);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(54));
            cardParams.bottomMargin = dp(9);
            panel.addView(card, cardParams);
            card.setOnClickListener(v -> onAction(item));
        }
        return panel;
    }

    private void onAction(int item) {
        switch (item) {
            case 0:
                showInfo("Accounts", "The launcher currently uses a local/offline player name. Optional Microsoft sign-in is available from the game's in-game account menu.");
                break;
            case 1:
                showInfo("Logs", "The in-game log viewer is not part of this launcher screen yet.");
                break;
            case 2:
                showInfo("Donate", "Thanks for supporting the project. Donation links are not configured in this build.");
                break;
            case 3:
                showInfo("Report", "Bug reports can be submitted through the Rustcraft GitHub repository.");
                break;
            case 4:
                showInfo("About Rustcraft", "Rustcraft is an open-source Minecraft client. This Android launcher starts the supported ARM64 build.");
                break;
            default:
                showInfo("Manage", "Worlds, resource packs and other game data are managed from inside Rustcraft.");
                break;
        }
    }

    private TextView tab(String text, boolean active) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(active ? Color.WHITE : MUTED);
        view.setTextSize(13);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setGravity(Gravity.CENTER);
        if (active) view.setBackground(round(GOLD, 22));
        return view;
    }

    private TextView label(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(CREAM);
        view.setTextSize(12);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private void confirmAssetDownload() {
        String version = (String) versionSpinner.getSelectedItem();
        if (version == null) return;
        new AlertDialog.Builder(this)
            .setTitle("Prepare Minecraft " + version + "?")
            .setMessage("Rustcraft may need to download the selected version's official assets from Mojang. This requires an internet connection and can take a while on first launch. Continue?")
            .setNegativeButton("NOT NOW", (dialog, which) -> dialog.dismiss())
            .setPositiveButton("CONTINUE", (dialog, which) -> launchSelectedVersion())
            .show();
    }

    private void launchSelectedVersion() {
        String version = (String) versionSpinner.getSelectedItem();
        if (version == null || !Arrays.asList(SUPPORTED_VERSIONS).contains(version)) {
            Toast.makeText(this, "Choose a supported version.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            String username = usernameInput.getText().toString().trim();
            if (!username.matches("[A-Za-z0-9_]{1,16}")) {
                usernameInput.setError("Use 1–16 letters, numbers or underscores");
                return;
            }
            writeLaunchSettings(version, username);
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString(KEY_VERSION, version).putString(KEY_USERNAME, username).apply();
            status.setText("Starting Minecraft " + version + "…");
            startActivity(new Intent(this, android.app.NativeActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
        } catch (Exception e) {
            status.setText("Couldn't save launch settings: " + e.getMessage());
        }
    }

    private String getSavedUsername() {
        return getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_USERNAME, "Player");
    }

    private void showInfo(String title, String message) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(message)
            .setPositiveButton("OK", null).show();
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), Color.rgb(83, 61, 31));
        return d;
    }

    private String readConfiguredVersion() {
        File file = new File(getFilesDir(), "launch.txt");
        if (!file.isFile()) return "26.3";
        try {
            String[] words = new String(java.nio.file.Files.readAllBytes(file.toPath()),
                StandardCharsets.UTF_8).trim().split("\\s+");
            for (int i = 0; i + 1 < words.length; i++) {
                if ("--version".equals(words[i])) return words[i + 1];
                if (words[i].startsWith("--version=")) return words[i].substring(10);
            }
        } catch (Exception ignored) { }
        return "26.3";
    }

    private void writeLaunchSettings(String version, String username) throws Exception {
        File file = new File(getFilesDir(), "launch.txt");
        List<String> words = new ArrayList<>();
        if (file.isFile()) {
            String current = new String(java.nio.file.Files.readAllBytes(file.toPath()),
                StandardCharsets.UTF_8).trim();
            if (!current.isEmpty()) words.addAll(Arrays.asList(current.split("\\s+")));
        }
        List<String> updated = new ArrayList<>();
        for (int i = 0; i < words.size(); i++) {
            String word = words.get(i);
            if ("--version".equals(word) || "--username".equals(word)) {
                if (i + 1 < words.size()) i++;
                continue;
            }
            if (word.startsWith("--version=") || word.startsWith("--username=")) continue;
            updated.add(word);
        }
        updated.add("--version"); updated.add(version);
        updated.add("--username"); updated.add(username);
        try (FileOutputStream out = new FileOutputStream(file, false)) {
            out.write(String.join(" ", updated).getBytes(StandardCharsets.UTF_8));
            out.flush();
        }
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
