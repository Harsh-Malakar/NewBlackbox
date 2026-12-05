package top.niunaijun.blackbox.proxy;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.utils.Slog;

/**
 * Isolated in-sandbox browser activity for OAuth / CustomTabs / Social logins
 * (Google, Facebook, Instagram, Twitter/X, etc.) when no virtual browser is installed.
 * Intercepts custom scheme / OAuth redirect URIs and routes them back inside the sandbox.
 */
public class SandboxBrowserActivity extends Activity {
    private static final String TAG = "SandboxBrowser";
    public static final String EXTRA_URL = "_B_|_oauth_url_";
    public static final String EXTRA_USER_ID = "_B_|_user_id_";
    public static final String EXTRA_CALLING_PKG = "_B_|_calling_pkg_";

    private WebView mWebView;
    private ProgressBar mProgressBar;
    private TextView mTitleView;
    private int mUserId = 0;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mUserId = getIntent().getIntExtra(EXTRA_USER_ID, 0);
        String initialUrl = getIntent().getStringExtra(EXTRA_URL);
        if (TextUtils.isEmpty(initialUrl) && getIntent().getData() != null) {
            initialUrl = getIntent().getDataString();
        }
        if (TextUtils.isEmpty(initialUrl)) {
            finish();
            return;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#111318"));
        root.setFitsSystemWindows(true);

        // Clean Material top bar
        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setBackgroundColor(Color.parseColor("#1B1F27"));
        int padH = dp(12);
        int padV = dp(10);
        toolbar.setPadding(padH, padV, padH, padV);

        TextView closeBtn = makeActionText("✕", v -> finish());
        toolbar.addView(closeBtn);

        TextView backBtn = makeActionText("‹", v -> {
            if (mWebView != null && mWebView.canGoBack()) {
                mWebView.goBack();
            } else {
                finish();
            }
        });
        toolbar.addView(backBtn);

        mTitleView = new TextView(this);
        mTitleView.setTextColor(Color.parseColor("#E3E7EF"));
        mTitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        mTitleView.setTypeface(Typeface.DEFAULT_BOLD);
        mTitleView.setSingleLine(true);
        mTitleView.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleLp.setMargins(dp(8), 0, dp(8), 0);
        mTitleView.setLayoutParams(titleLp);
        mTitleView.setText(extractHost(initialUrl));
        toolbar.addView(mTitleView);

        TextView reloadBtn = makeActionText("↻", v -> {
            if (mWebView != null) {
                mWebView.reload();
            }
        });
        toolbar.addView(reloadBtn);

        root.addView(toolbar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        mProgressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        mProgressBar.setMax(100);
        mProgressBar.setVisibility(View.VISIBLE);
        root.addView(mProgressBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));

        mWebView = new WebView(this);
        configureWebView(mWebView);
        root.addView(mWebView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        mWebView.loadUrl(initialUrl);
    }

    private TextView makeActionText(String label, View.OnClickListener listener) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(Color.parseColor("#D0D7E3"));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(10), dp(4), dp(10), dp(4));
        tv.setOnClickListener(listener);
        return tv;
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void configureWebView(WebView webView) {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setSupportMultipleWindows(false);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        // Strip "; wv" token so Google/Facebook/Twitter OAuth allow in-sandbox sign-in
        String ua = settings.getUserAgentString();
        if (ua != null) {
            settings.setUserAgentString(ua.replace("; wv)", ")"));
        }

        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(webView, true);

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (mProgressBar != null) {
                    mProgressBar.setProgress(newProgress);
                    mProgressBar.setVisibility(newProgress >= 100 ? View.GONE : View.VISIBLE);
                }
            }

            @Override
            public void onReceivedTitle(WebView view, String title) {
                if (mTitleView != null && !TextUtils.isEmpty(title)) {
                    mTitleView.setText(title);
                }
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request != null ? request.getUrl() : null;
                return handleUri(uri);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleUri(url != null ? Uri.parse(url) : null);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                CookieManager.getInstance().flush();
            }
        });
    }

    private boolean handleUri(Uri uri) {
        if (uri == null) return false;
        String scheme = uri.getScheme();
        if (scheme == null) return false;
        String lower = scheme.toLowerCase();

        // Standard web URLs stay inside the sandbox WebView unless a virtual app handles app links
        if ("http".equals(lower) || "https".equals(lower)) {
            if (mTitleView != null && uri.getHost() != null) {
                mTitleView.setText(uri.getHost());
            }
            return false;
        }

        // Custom OAuth redirect schemes (fb*, fbconnect, instagram, twitter, twittersdk, com.googleusercontent, etc.)
        try {
            Intent callbackIntent;
            if ("intent".equals(lower)) {
                callbackIntent = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME);
            } else {
                callbackIntent = new Intent(Intent.ACTION_VIEW, uri);
            }
            callbackIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ResolveInfo resolved = BlackBoxCore.getBPackageManager()
                    .resolveIntent(callbackIntent, null, 0, mUserId);
            if (resolved != null && resolved.activityInfo != null) {
                callbackIntent.setClassName(resolved.activityInfo.packageName, resolved.activityInfo.name);
                BlackBoxCore.getBActivityManager().startActivity(callbackIntent, mUserId);
                finish();
                return true;
            }
            // Also check intent:// fallback URL if target virtual app isn't installed
            if ("intent".equals(lower)) {
                String fallbackUrl = callbackIntent.getStringExtra("browser_fallback_url");
                if (!TextUtils.isEmpty(fallbackUrl) && mWebView != null) {
                    mWebView.loadUrl(fallbackUrl);
                    return true;
                }
            }
        } catch (Throwable t) {
            Slog.w(TAG, "Failed handling OAuth redirect URI " + uri + ": " + t.getMessage());
        }
        return true;
    }

    private String extractHost(String url) {
        try {
            String host = Uri.parse(url).getHost();
            return !TextUtils.isEmpty(host) ? host : url;
        } catch (Throwable t) {
            return "Sandbox Browser";
        }
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }

    @Override
    public void onBackPressed() {
        if (mWebView != null && mWebView.canGoBack()) {
            mWebView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (mWebView != null) {
            mWebView.destroy();
            mWebView = null;
        }
        super.onDestroy();
    }
}
