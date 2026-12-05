package com.pubgm.activity;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.widget.SwitchCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.pubgm.Login;
import com.pubgm.R;
import com.pubgm.adapter.RecyclerViewAdapter;
import com.pubgm.floating.FloatLogo;
import com.pubgm.libhelper.ApkEnv;
import com.pubgm.utils.ActivityCompat;
import com.pubgm.utils.FPrefs;
import com.pubgm.utils.Shell;

import org.lsposed.lsparanoid.Obfuscate;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Locale;

import static com.pubgm.Config.GAME_LIST_ICON;

@Obfuscate
public class MainActivity extends ActivityCompat {

    public static MainActivity instance;
    private String daemonPath;
    public static String socket;
    public String CURRENT_PACKAGE = "";
    private LinearProgressIndicator progress;
    private RecyclerView recyclerView;
    private RecyclerViewAdapter adapter;
    private Dialog verifyDialog;
    private TextView txtDay, txtHour, txtMin, txtSec;
    private long expiryTimeMillis = 0;
    private Handler timerHandler = new Handler(Looper.getMainLooper());
    private Runnable timerRunnable;
    private boolean verified = false;

    public static MainActivity get() {
        return instance;
    }

    public static void goMain(Context context) {
        Intent i = new Intent(context, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        context.startActivity(i);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        instance = this;
        setContentView(R.layout.activity_main);

        // Safely call FixCrash
        try {
            Login.safeFixCrash();
        } catch (Exception ignored) {}

        // progress = findViewById(R.id.progress); // Removed from UI
        recyclerView = findViewById(R.id.recyclerview);
        txtDay = findViewById(R.id.txtDay);
        txtHour = findViewById(R.id.txtHour);
        txtMin = findViewById(R.id.txtMin);
        txtSec = findViewById(R.id.txtSec);

        SwitchCompat switchHideEsp = findViewById(R.id.switchHideEsp);
        if (switchHideEsp != null) {
            // Read initial state
            boolean isHide = FPrefs.with(this).readBoolean("anti_recorder", true);
            switchHideEsp.setChecked(isHide);
            switchHideEsp.setOnCheckedChangeListener((buttonView, isChecked) -> {
                FPrefs.with(this).writeBoolean("anti_recorder", isChecked);
                Toast.makeText(this, isChecked ? "Hide ESP Enabled" : "Hide ESP Disabled", Toast.LENGTH_SHORT).show();
            });
        }

        View btnStartGame = findViewById(R.id.btnStartGame);
        if (btnStartGame != null) {
            btnStartGame.setOnClickListener(v -> {
                if (adapter != null) {
                    adapter.launchSelectedGame();
                } else {
                    // Default behavior if no game selected, launch first one for demo
                    launchGame("com.pubg.imobile");
                }
            });
        }

        View btnSignOut = findViewById(R.id.btnSignOut);
        if (btnSignOut != null) {
            btnSignOut.setOnClickListener(v -> {
                SharedPreferences prefs = getSharedPreferences("auth_pref", MODE_PRIVATE);
                prefs.edit().clear().apply();
                FPrefs.with(this).write("USER", "");
                LoginActivity.goLogin(this);
                finish();
            });
        }

        View btnClearLogin = findViewById(R.id.btnClearLogin);
        if (btnClearLogin != null) {
            btnClearLogin.setOnClickListener(v -> {
                SharedPreferences prefs = getSharedPreferences("auth_pref", MODE_PRIVATE);
                prefs.edit().clear().apply();
                FPrefs.with(this).write("USER", "");
                Toast.makeText(this, "Login Cleared", Toast.LENGTH_SHORT).show();
                LoginActivity.goLogin(this);
                finish();
            });
        }

        checkAuthAndStart();
        
        // Request Storage Permissions for OBB Copy
        checkStoragePermissions();
    }

    private void checkStoragePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                ManageFiles(); // ActivityCompat method
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            // Standard storage permission for older Android
            requestPermissions(new String[]{
                android.Manifest.permission.READ_EXTERNAL_STORAGE,
                android.Manifest.permission.WRITE_EXTERNAL_STORAGE
            }, 101);
        }
    }

    private void checkAuthAndStart() {
        SharedPreferences prefs = getSharedPreferences("auth_pref", MODE_PRIVATE);
        boolean isVerified = prefs.getBoolean("verified", false);
        long expiry = prefs.getLong("expiry", 0);

        if (isVerified && expiry > System.currentTimeMillis() / 1000) {
            verified = true;
            expiryTimeMillis = expiry * 1000;
            doInitRecycler();
            startTimer();
        } else {
            createVerifyDialog();
        }
    }

    private void startTimer() {
        if (timerRunnable != null) timerHandler.removeCallbacks(timerRunnable);
        
        timerRunnable = new Runnable() {
            @Override
            public void run() {
                long currentTime = System.currentTimeMillis();
                long diff = expiryTimeMillis - currentTime;

                if (diff <= 0) {
                    txtDay.setText("00");
                    txtHour.setText("00");
                    txtMin.setText("00");
                    txtSec.setText("00");
                    return;
                }

                int seconds = (int) (diff / 1000);
                int minutes = seconds / 60;
                int hours = minutes / 60;
                int days = hours / 24;

                seconds = seconds % 60;
                minutes = minutes % 60;
                hours = hours % 24;

                txtDay.setText(String.format(Locale.getDefault(), "%02d", days));
                txtHour.setText(String.format(Locale.getDefault(), "%02d", hours));
                txtMin.setText(String.format(Locale.getDefault(), "%02d", minutes));
                txtSec.setText(String.format(Locale.getDefault(), "%02d", seconds));

                timerHandler.postDelayed(this, 1000);
            }
        };
        timerHandler.postDelayed(timerRunnable, 0);
    }

    public void doInitRecycler() {
        ArrayList<Integer> imageValues = new ArrayList<>();
        ArrayList<String> titleValues = new ArrayList<>();
        ArrayList<String> versionValues = new ArrayList<>();
        ArrayList<String> statusValues = new ArrayList<>();
        ArrayList<String> packageValues = new ArrayList<>();
        ArrayList<String> genreValues = new ArrayList<>();
        ArrayList<String> regionValues = new ArrayList<>();

        // 1. BGMI
        imageValues.add(GAME_LIST_ICON[0]);
        titleValues.add("BGMI");
        versionValues.add("4.4.0");
        statusValues.add("Online");
        packageValues.add("com.pubg.imobile");
        genreValues.add("Action");
        regionValues.add("INDIA");

        // 2. Global
        imageValues.add(GAME_LIST_ICON[1]);
        titleValues.add("Global");
        versionValues.add("4.4.0");
        statusValues.add("Online");
        packageValues.add("com.tencent.ig");
        genreValues.add("Action");
        regionValues.add("GLOBAL");

        // 3. Korea
        imageValues.add(GAME_LIST_ICON[2]);
        titleValues.add("Korea");
        versionValues.add("4.4.0");
        statusValues.add("Online");
        packageValues.add("com.pubg.krmobile");
        genreValues.add("Action");
        regionValues.add("KOREA");

        // 4. Vietnam
        imageValues.add(GAME_LIST_ICON[3]);
        titleValues.add("Vietnam");
        versionValues.add("4.4.0");
        statusValues.add("Online");
        packageValues.add("com.vng.pubgmobile");
        genreValues.add("Action");
        regionValues.add("VIETNAM");

        // 5. Taiwan
        imageValues.add(GAME_LIST_ICON[4]);
        titleValues.add("Taiwan");
        versionValues.add("4.4.0");
        statusValues.add("Online");
        packageValues.add("com.rekoo.pubgm");
        genreValues.add("Action");
        regionValues.add("TAIWAN");

        recyclerView.setLayoutManager(new GridLayoutManager(this, 5));
        adapter = new RecyclerViewAdapter(this, imageValues, titleValues,
                versionValues, statusValues, packageValues, genreValues, regionValues);
        recyclerView.setAdapter(adapter);
    }

    public void launchGame(String packageName) {
        try {
            if (ApkEnv.getInstance().isInstalled(packageName)) {
                ApkEnv.getInstance().launchApk(packageName);
                Toast.makeText(this, "Launching BGMI...", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Game not installed in BlackBox", Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Launch Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    public void startPatcher() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.canDrawOverlays(this)) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivityForResult(intent, 123);
            } else {
                startService(new Intent(this, FloatLogo.class));
                loadAssets();
            }
        } else {
            startService(new Intent(this, FloatLogo.class));
            loadAssets();
        }
    }

    public void loadAssets() {
        daemonPath = getFilesDir().toString() + "/sock64";
        socket = Shell.rootAccess() ? "su -c " + daemonPath : daemonPath;
        try { Runtime.getRuntime().exec("chmod 777 " + daemonPath); } catch (IOException ignored) {}
    }

    private void createVerifyDialog() {
        try {
            verifyDialog = new Dialog(this, android.R.style.Theme_Translucent_NoTitleBar);
            verifyDialog.setCancelable(false);
            View dialogView = getLayoutInflater().inflate(R.layout.dialog_verify, null);
            verifyDialog.setContentView(dialogView);
            
            Window window = verifyDialog.getWindow();
            if (window != null) {
                window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            }
            verifyDialog.show();
            
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (verifyDialog != null && verifyDialog.isShowing()) {
                    verifyDialog.dismiss();
                    checkAuthAndStart();
                }
            }, 2000);
        } catch (Exception e) {
            LoginActivity.goLogin(this);
            finish();
        }
    }

    public LinearProgressIndicator getProgresBar() { return progress; }
    public void doShowProgress(boolean indeterminate) {
        if (progress != null) {
            runOnUiThread(() -> {
                progress.setVisibility(View.VISIBLE);
                progress.setIndeterminate(indeterminate);
            });
        }
    }
    public void doHideProgress() {
        if (progress != null) {
            runOnUiThread(() -> progress.setVisibility(View.GONE));
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timerHandler != null && timerRunnable != null) timerHandler.removeCallbacks(timerRunnable);
    }
}
