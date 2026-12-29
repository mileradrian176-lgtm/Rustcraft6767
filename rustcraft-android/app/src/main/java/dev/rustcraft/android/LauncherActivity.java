package dev.rustcraft.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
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

/**
 * Small native Android launcher for Rustcraft. It writes the selected version
 * into the same launch.txt consumed by rustcraft-android/src/lib.rs.
 *
 * Only versions listed by rustcraft-protocol::version::VERSIONS are offered.
 * The first launch of a version triggers the existing in-game asset installer.
 */
public final class LauncherActivity extends Activity {
    private static final String PREFS = "rustcraft_launcher";
    private static final String KEY_VERSION = "selected_version";
    private static final String KEY_USERNAME = "local_username";

    // Keep this list in sync with rustcraft-protocol/src/version.rs.
    // 1.11.2 and 1.9 are intentionally omitted: their protocol translation
    // and embedded registry data are not present in this Rustcraft checkout.
    private static final String[] SUPPORTED_VERSIONS = {
        "26.3", "26.2",
        "26.1.2", "26.1.1", "26.1",
        "1.21.11", "1.21.10", "1.21.9", "1.21.8", "1.21.7",
        "1.21.6", "1.21.5", "1.21.4", "1.21.3", "1.21.2",
        "1.21.1", "1.21",
        "1.20.6", "1.20.5", "1.20.4", "1.20.3", "1.20.2", "1.20.1", "1.20"
    };

    private Spinner versionSpinner;
    private EditText usernameInput;
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int pad = dp(20);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(pad, pad, pad, pad);
        content.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView title = new TextView(this);
        title.setText("RUSTCRAFT");
        title.setTextSize(28);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        content.addView(title, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("Choose a Minecraft version before starting");
        subtitle.setTextSize(15);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subtitleParams = matchWrap();
        subtitleParams.topMargin = dp(8);
        subtitleParams.bottomMargin = dp(24);
        content.addView(subtitle, subtitleParams);

        TextView versionLabel = new TextView(this);
        versionLabel.setText("GAME VERSION");
        versionLabel.setTextSize(13);
        versionLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        content.addView(versionLabel, matchWrap());

        versionSpinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
            this, android.R.layout.simple_spinner_item, SUPPORTED_VERSIONS);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        versionSpinner.setAdapter(adapter);
        LinearLayout.LayoutParams spinnerParams = matchWrap();
        spinnerParams.topMargin = dp(8);
        spinnerParams.bottomMargin = dp(18);
        content.addView(versionSpinner, spinnerParams);

        String configuredVersion = readConfiguredVersion();
        String savedVersion = getSharedPreferences(PREFS, MODE_PRIVATE)
            .getString(KEY_VERSION, configuredVersion);
        int selected = Arrays.asList(SUPPORTED_VERSIONS).indexOf(savedVersion);
        versionSpinner.setSelection(selected >= 0 ? selected : 0);

        TextView accountLabel = new TextView(this);
        accountLabel.setText("PLAYER NAME");
        accountLabel.setTextSize(13);
        accountLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        content.addView(accountLabel, matchWrap());

        usernameInput = new EditText(this);
        usernameInput.setSingleLine(true);
        usernameInput.setHint("Local player name");
        usernameInput.setText(getSharedPreferences(PREFS, MODE_PRIVATE)
            .getString(KEY_USERNAME, "Player"));
        usernameInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT
            | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        LinearLayout.LayoutParams usernameParams = matchWrap();
        usernameParams.topMargin = dp(6);
        usernameParams.bottomMargin = dp(12);
        content.addView(usernameInput, usernameParams);

        TextView accountInfo = new TextView(this);
        accountInfo.setText("ACCOUNT: Local/offline. Rustcraft also has optional Microsoft sign-in in its in-game account menu. Ely.by is not integrated yet.");
        accountInfo.setTextSize(13);
        accountInfo.setPadding(0, 0, 0, dp(14));
        content.addView(accountInfo, matchWrap());

        TextView settingsInfo = new TextView(this);
        settingsInfo.setText("GAME SETTINGS\nGraphics, controls, sound, render distance and other supported options are managed in Rustcraft's own Options menu after launch. Android starts with a mobile-friendly 8-chunk distance and 60 FPS cap.");
        settingsInfo.setTextSize(14);
        settingsInfo.setPadding(0, dp(8), 0, dp(8));
        content.addView(settingsInfo, matchWrap());

        TextView versionsInfo = new TextView(this);
        versionsInfo.setText("The list contains versions supported by this Rustcraft build. 1.11.2 and 1.9 are not available yet.");
        versionsInfo.setTextSize(12);
        content.addView(versionsInfo, matchWrap());

        Button launch = new Button(this);
        launch.setText("LAUNCH RUSTCRAFT");
        LinearLayout.LayoutParams launchParams = matchWrap();
        launchParams.topMargin = dp(24);
        content.addView(launch, launchParams);

        status = new TextView(this);
        status.setText("The selected version's assets are downloaded automatically on first launch.");
        status.setTextSize(12);
        status.setPadding(0, dp(12), 0, 0);
        content.addView(status, matchWrap());

        launch.setOnClickListener(v -> confirmAssetDownload());

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(content);
        setContentView(scroll);
    }

    private void confirmAssetDownload() {
        String version = (String) versionSpinner.getSelectedItem();
        if (version == null) return;

        new AlertDialog.Builder(this)
            .setTitle("Prepare Minecraft " + version + "?")
            .setMessage("Rustcraft needs Minecraft's official assets from Mojang, including sound files and music. On a first install, the selected version's assets are downloaded automatically before entering the game. This needs an internet connection and may take a while. Continue?")
            .setNegativeButton("NOT NOW", (dialog, which) -> dialog.dismiss())
            .setPositiveButton("CONTINUE & DOWNLOAD", (dialog, which) -> launchSelectedVersion())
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
                .putString(KEY_VERSION, version)
                .putString(KEY_USERNAME, username).apply();

            status.setText("Starting Minecraft " + version + "… Its assets will download if needed.");
            Intent intent = new Intent(this, android.app.NativeActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
        } catch (Exception e) {
            status.setText("Couldn't save launch settings: " + e.getMessage());
        }
    }

    private String readConfiguredVersion() {
        File launchFile = new File(getFilesDir(), "launch.txt");
        if (!launchFile.isFile()) return "26.3";
        try {
            String[] words = new String(java.nio.file.Files.readAllBytes(launchFile.toPath()),
                StandardCharsets.UTF_8).trim().split("\\s+");
            for (int i = 0; i + 1 < words.length; i++) {
                if ("--version".equals(words[i])) return words[i + 1];
                if (words[i].startsWith("--version=")) return words[i].substring(10);
            }
        } catch (Exception ignored) {
            // A missing or unreadable launch file falls back to the preferred version.
        }
        return "26.3";
    }

    private void writeLaunchSettings(String version, String username) throws Exception {
        File launchFile = new File(getFilesDir(), "launch.txt");
        List<String> words = new ArrayList<>();
        if (launchFile.isFile()) {
            String current = new String(java.nio.file.Files.readAllBytes(launchFile.toPath()),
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
        updated.add("--version");
        updated.add(version);
        updated.add("--username");
        updated.add(username);

        try (FileOutputStream out = new FileOutputStream(launchFile, false)) {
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
