package com.pubgm.activity;

import android.app.Dialog;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.pubgm.Login;
import com.pubgm.R;
import com.pubgm.license.EliteResetPage;
import com.pubgm.utils.ActivityCompat;
import com.pubgm.utils.FLog;
import com.pubgm.utils.FPrefs;

import org.lsposed.lsparanoid.Obfuscate;
import org.json.JSONObject;

@Obfuscate
public class LoginActivity extends ActivityCompat {

    public static String USERKEY;
    private Button btnSignIn;
    private TextView versionNameTv;
    private RelativeLayout webViewLayout;
    private EditText textUsername;
    private ImageView visPwd;
    private ImageView pasteBtn;
    private EliteResetPage sboxResetPage;
    private Dialog customProgressDialog;

    public static void goLogin(Context context) {
        Intent intent = new Intent(context, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        initializeUI();
        loadSavedKey();
    }

    private void initializeUI() {
        btnSignIn = findViewById(R.id.btnSignIn);
        textUsername = findViewById(R.id.textUsername);
        // visPwd = findViewById(R.id.vis_pwd); // Removed from UI
        // pasteBtn = findViewById(R.id.paste); // Removed from UI
        // versionNameTv = findViewById(R.id.VERSION_NAME); // Removed from UI
        // webViewLayout = findViewById(R.id.webViewLayout); // Removed from UI

        // setVersionName(); // Removed from UI

        btnSignIn.setOnClickListener(v -> handleLoginClick());
        // pasteBtn.setOnClickListener(v -> pasteFromClipboard());
        // visPwd.setOnClickListener(v -> togglePasswordVisibility());
        
        View showWebView = findViewById(R.id.ShowWebView);
        if (showWebView != null) {
            showWebView.setOnClickListener(v -> {
                // Default action for "Buy Now" - maybe open a telegram link or website
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/"));
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(this, "Buy Now Clicked", Toast.LENGTH_SHORT).show();
                }
            });
        }
        
        // findViewById(R.id.close_button).setOnClickListener(v -> hideWebView());
    }

    private void setVersionName() {
        try {
            PackageInfo pInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            versionNameTv.setText("Version " + pInfo.versionName);
        } catch (Exception e) {
            versionNameTv.setText("Version 1.0.0");
        }
    }

    private void loadSavedKey() {
        String savedKey = FPrefs.with(this).read("USER", "");
        if (!savedKey.isEmpty()) {
            textUsername.setText(savedKey);
        }
    }

    private void handleLoginClick() {
        String userKey = textUsername.getText().toString().trim();
        if (userKey.isEmpty()) {
            Toast.makeText(this, "Please enter license key", Toast.LENGTH_SHORT).show();
            return;
        }
        performLogin(userKey);
    }

    private void pasteFromClipboard() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (clipboard != null && clipboard.hasPrimaryClip()) {
            textUsername.setText(clipboard.getPrimaryClip().getItemAt(0).getText().toString());
        }
    }

    private boolean isPasswordVisible = false;
    private void togglePasswordVisibility() {
        isPasswordVisible = !isPasswordVisible;
        if (isPasswordVisible) {
            textUsername.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
            visPwd.setColorFilter(Color.parseColor("#0057FF"));
        } else {
            textUsername.setTransformationMethod(PasswordTransformationMethod.getInstance());
            visPwd.setColorFilter(Color.parseColor("#BBBBBB"));
        }
        textUsername.setSelection(textUsername.getText().length());
    }

    private void showResetLicensePage() {
        webViewLayout.setVisibility(View.VISIBLE);
    }

    private void hideWebView() {
        webViewLayout.setVisibility(View.GONE);
    }

    private void performLogin(String userKey) {
        showProgress();
        new Thread(() -> {
            String result = Login.check(this, userKey);
            runOnUiThread(() -> {
                dismissProgress();
                if ("OK".equals(result)) {
                    // SAVE AUTH DATA
                    SharedPreferences prefs = getSharedPreferences("auth_pref", MODE_PRIVATE);
                    SharedPreferences.Editor editor = prefs.edit();
                    editor.putBoolean("verified", true);
                    
                    // Parse expiry from Login.java state
                    String expStr = Login.getExpire();
                    long expiryTime = 0;
                    try {
                        if (expStr != null && !expStr.isEmpty()) {
                            if (expStr.contains("-") || expStr.contains("/")) {
                                // It's a date string like "2024-12-31" or "31/12/2024"
                                java.text.SimpleDateFormat sdf;
                                if (expStr.contains("-")) {
                                    if (expStr.split("-").length == 3 && expStr.split("-")[0].length() == 4)
                                        sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US);
                                    else
                                        sdf = new java.text.SimpleDateFormat("dd-MM-yyyy HH:mm:ss", java.util.Locale.US);
                                } else {
                                    sdf = new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss", java.util.Locale.US);
                                }
                                sdf.setLenient(true);
                                // Try parsing with time first, then without
                                try {
                                    java.util.Date date = sdf.parse(expStr);
                                    if (date != null) expiryTime = date.getTime() / 1000;
                                } catch (Exception e) {
                                    if (expStr.contains("-")) {
                                        if (expStr.split("-").length == 3 && expStr.split("-")[0].length() == 4)
                                            sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
                                        else
                                            sdf = new java.text.SimpleDateFormat("dd-MM-yyyy", java.util.Locale.US);
                                    } else {
                                        sdf = new java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US);
                                    }
                                    java.util.Date date = sdf.parse(expStr);
                                    if (date != null) expiryTime = date.getTime() / 1000;
                                }
                                java.util.Date date = sdf.parse(expStr);
                                if (date != null) expiryTime = date.getTime() / 1000;
                            } else {
                                // It's likely a timestamp
                                expiryTime = Long.parseLong(expStr);
                                // If it's in milliseconds, convert to seconds
                                if (expiryTime > 9999999999L) expiryTime /= 1000;
                            }
                        }
                    } catch (Exception e) {
                        FLog.error("Expiry parse error: " + e.getMessage());
                    }
                    
                    if (expiryTime == 0) {
                        expiryTime = (System.currentTimeMillis() / 1000) + 86400 * 30; // 30 day fallback if real data missing
                    }
                    
                    editor.putLong("expiry", expiryTime);
                    editor.apply();
                    
                    FPrefs.with(this).write("USER", userKey);
                    USERKEY = userKey;
                    
                    MainActivity.goMain(this);
                    finish();
                } else {
                    Toast.makeText(this, result, Toast.LENGTH_LONG).show();
                }
            });
        }).start();
    }

    private void showProgress() {
        View progressView = LayoutInflater.from(this).inflate(R.layout.dialog_progress, null);
        customProgressDialog = new MaterialAlertDialogBuilder(this)
                .setView(progressView)
                .setCancelable(false)
                .create();
        if (customProgressDialog.getWindow() != null) {
            customProgressDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        customProgressDialog.show();
    }

    private void dismissProgress() {
        if (customProgressDialog != null) customProgressDialog.dismiss();
    }
}
