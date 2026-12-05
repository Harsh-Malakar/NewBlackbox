package top.niunaijun.blackbox.core.env;

import android.text.TextUtils;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.Properties;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.utils.FileUtils;

/**
 * Multi-process synchronized runtime configuration for sandbox features
 * (GameGuardian memory support, GSM/carrier identity, Termux support, root hiding, FLAG_SECURE).
 */
public class BoxRuntimeConfig {
    private static final BoxRuntimeConfig sInstance = new BoxRuntimeConfig();

    public static final String PROFILE_AUTO = "auto";
    public static final String PROFILE_TMOBILE_US = "tmobile_us";
    public static final String PROFILE_ATT_US = "att_us";
    public static final String PROFILE_VODAFONE_UK = "vodafone_uk";
    public static final String PROFILE_JIO_IN = "jio_in";
    public static final String PROFILE_AIRTEL_IN = "airtel_in";
    public static final String PROFILE_CMCC_CN = "cmcc_cn";

    private static final String KEY_GG_SUPPORT = "support_game_guardian";
    private static final String KEY_GSM_SPOOF = "gsm_spoof_enabled";
    private static final String KEY_GSM_PROFILE = "gsm_carrier_profile";
    private static final String KEY_TERMUX_SUPPORT = "termux_support";
    private static final String KEY_HIDE_ROOT = "hide_root";
    private static final String KEY_DISABLE_FLAG_SECURE = "disable_flag_secure";
    private static final String KEY_STRICT_ISOLATION = "strict_isolation";
    private static final String KEY_MASK_REAL_DATA = "mask_real_data";
    private static final String KEY_FLOATING_NAV_BAR = "floating_nav_bar";

    private long mLastLoadedMtime = -1L;
    private boolean mSupportGameGuardian = false;
    private boolean mGsmSpoofEnabled = true;
    private String mGsmCarrierProfile = PROFILE_AUTO;
    private boolean mTermuxSupportEnabled = true;
    private boolean mHideRoot = false;
    private boolean mDisableFlagSecure = false;
    private boolean mStrictIsolation = true;
    private boolean mMaskRealData = true;
    private boolean mFloatingNavBar = true;

    public static BoxRuntimeConfig get() {
        return sInstance;
    }

    private synchronized void reloadIfChanged() {
        try {
            File conf = BEnvironment.getRuntimeConfigConf();
            if (!conf.exists()) {
                return;
            }
            long mtime = conf.lastModified();
            if (mtime == mLastLoadedMtime) {
                return;
            }
            Properties props = new Properties();
            try (FileInputStream fis = new FileInputStream(conf)) {
                props.load(fis);
            }
            mSupportGameGuardian = Boolean.parseBoolean(props.getProperty(KEY_GG_SUPPORT, "false"));
            mGsmSpoofEnabled = Boolean.parseBoolean(props.getProperty(KEY_GSM_SPOOF, "true"));
            mGsmCarrierProfile = props.getProperty(KEY_GSM_PROFILE, PROFILE_AUTO);
            mTermuxSupportEnabled = Boolean.parseBoolean(props.getProperty(KEY_TERMUX_SUPPORT, "true"));
            mHideRoot = Boolean.parseBoolean(props.getProperty(KEY_HIDE_ROOT, "false"));
            mDisableFlagSecure = Boolean.parseBoolean(props.getProperty(KEY_DISABLE_FLAG_SECURE, "false"));
            mStrictIsolation = Boolean.parseBoolean(props.getProperty(KEY_STRICT_ISOLATION, "true"));
            mMaskRealData = Boolean.parseBoolean(props.getProperty(KEY_MASK_REAL_DATA, "true"));
            mFloatingNavBar = Boolean.parseBoolean(props.getProperty(KEY_FLOATING_NAV_BAR, "true"));
            mLastLoadedMtime = mtime;
        } catch (Throwable ignored) {
        }
    }

    public synchronized void save(boolean supportGameGuardian,
                                  boolean gsmSpoofEnabled,
                                  String gsmCarrierProfile,
                                  boolean termuxSupportEnabled,
                                  boolean hideRoot,
                                  boolean disableFlagSecure) {
        save(supportGameGuardian, gsmSpoofEnabled, gsmCarrierProfile, termuxSupportEnabled,
                hideRoot, disableFlagSecure, mStrictIsolation, mMaskRealData);
    }

    public synchronized void save(boolean supportGameGuardian,
                                  boolean gsmSpoofEnabled,
                                  String gsmCarrierProfile,
                                  boolean termuxSupportEnabled,
                                  boolean hideRoot,
                                  boolean disableFlagSecure,
                                  boolean strictIsolation,
                                  boolean maskRealData) {
        save(supportGameGuardian, gsmSpoofEnabled, gsmCarrierProfile, termuxSupportEnabled,
                hideRoot, disableFlagSecure, strictIsolation, maskRealData, mFloatingNavBar);
    }

    public synchronized void save(boolean supportGameGuardian,
                                  boolean gsmSpoofEnabled,
                                  String gsmCarrierProfile,
                                  boolean termuxSupportEnabled,
                                  boolean hideRoot,
                                  boolean disableFlagSecure,
                                  boolean strictIsolation,
                                  boolean maskRealData,
                                  boolean floatingNavBar) {
        mSupportGameGuardian = supportGameGuardian;
        mGsmSpoofEnabled = gsmSpoofEnabled;
        mGsmCarrierProfile = TextUtils.isEmpty(gsmCarrierProfile) ? PROFILE_AUTO : gsmCarrierProfile;
        mTermuxSupportEnabled = termuxSupportEnabled;
        mHideRoot = hideRoot;
        mDisableFlagSecure = disableFlagSecure;
        mStrictIsolation = strictIsolation;
        mMaskRealData = maskRealData;
        mFloatingNavBar = floatingNavBar;

        try {
            File sysDir = BEnvironment.getSystemDir();
            if (!sysDir.exists()) {
                FileUtils.mkdirs(sysDir);
            }
            File conf = BEnvironment.getRuntimeConfigConf();
            Properties props = new Properties();
            props.setProperty(KEY_GG_SUPPORT, Boolean.toString(mSupportGameGuardian));
            props.setProperty(KEY_GSM_SPOOF, Boolean.toString(mGsmSpoofEnabled));
            props.setProperty(KEY_GSM_PROFILE, mGsmCarrierProfile);
            props.setProperty(KEY_TERMUX_SUPPORT, Boolean.toString(mTermuxSupportEnabled));
            props.setProperty(KEY_HIDE_ROOT, Boolean.toString(mHideRoot));
            props.setProperty(KEY_DISABLE_FLAG_SECURE, Boolean.toString(mDisableFlagSecure));
            props.setProperty(KEY_STRICT_ISOLATION, Boolean.toString(mStrictIsolation));
            props.setProperty(KEY_MASK_REAL_DATA, Boolean.toString(mMaskRealData));
            props.setProperty(KEY_FLOATING_NAV_BAR, Boolean.toString(mFloatingNavBar));
            try (FileOutputStream fos = new FileOutputStream(conf)) {
                props.store(fos, "BlackBox Runtime Configuration");
            }
            mLastLoadedMtime = conf.lastModified();
        } catch (Throwable ignored) {
        }
    }

    public boolean isFloatingNavBar() {
        reloadIfChanged();
        return mFloatingNavBar;
    }

    public boolean isStrictIsolation() {
        reloadIfChanged();
        return mStrictIsolation;
    }

    public boolean isMaskRealData() {
        reloadIfChanged();
        return mMaskRealData;
    }

    public boolean isSupportGameGuardian() {
        reloadIfChanged();
        return mSupportGameGuardian || BlackBoxCore.get().isSupportGameGuardian();
    }

    public boolean isGsmSpoofEnabled() {
        reloadIfChanged();
        return mGsmSpoofEnabled;
    }

    public String getGsmCarrierProfile() {
        reloadIfChanged();
        return mGsmCarrierProfile;
    }

    public boolean isTermuxSupportEnabled() {
        reloadIfChanged();
        return mTermuxSupportEnabled;
    }

    public boolean isHideRoot() {
        reloadIfChanged();
        return mHideRoot || BlackBoxCore.get().isHideRoot();
    }

    public boolean isDisableFlagSecure() {
        reloadIfChanged();
        return mDisableFlagSecure || BlackBoxCore.get().isDisableFlagSecure();
    }

    // -----------------------------------------------------------------
    // Deterministic GSM Identity Generators
    // -----------------------------------------------------------------

    public static String getOperatorNumeric(String profile) {
        if (profile == null) return "310260";
        switch (profile) {
            case PROFILE_TMOBILE_US:
                return "310260";
            case PROFILE_ATT_US:
                return "310410";
            case PROFILE_VODAFONE_UK:
                return "23415";
            case PROFILE_JIO_IN:
                return "405840";
            case PROFILE_AIRTEL_IN:
                return "40445";
            case PROFILE_CMCC_CN:
                return "46000";
            case PROFILE_AUTO:
            default:
                return "310260";
        }
    }

    public static String getOperatorName(String profile) {
        if (profile == null) return "T-Mobile";
        switch (profile) {
            case PROFILE_TMOBILE_US:
                return "T-Mobile";
            case PROFILE_ATT_US:
                return "AT&T";
            case PROFILE_VODAFONE_UK:
                return "Vodafone UK";
            case PROFILE_JIO_IN:
                return "Jio 4G";
            case PROFILE_AIRTEL_IN:
                return "airtel";
            case PROFILE_CMCC_CN:
                return "China Mobile";
            case PROFILE_AUTO:
            default:
                return "T-Mobile";
        }
    }

    public static String getCountryIso(String profile) {
        if (profile == null) return "us";
        switch (profile) {
            case PROFILE_VODAFONE_UK:
                return "gb";
            case PROFILE_JIO_IN:
            case PROFILE_AIRTEL_IN:
                return "in";
            case PROFILE_CMCC_CN:
                return "cn";
            case PROFILE_TMOBILE_US:
            case PROFILE_ATT_US:
            case PROFILE_AUTO:
            default:
                return "us";
        }
    }

    public static String getVirtualImei(String seedPkg, int userId, int slotIndex) {
        byte[] digest = sha256((seedPkg == null ? "blackbox" : seedPkg) + ":" + userId + ":imei:" + slotIndex);
        StringBuilder sb = new StringBuilder(15);
        // Valid TAC prefix (35...)
        sb.append('3').append('5');
        for (int i = 0; i < 12; i++) {
            sb.append((digest[i] & 0xFF) % 10);
        }
        sb.append(computeLuhnCheckDigit(sb.toString()));
        return sb.toString();
    }

    public static String getVirtualMeid(String seedPkg, int userId) {
        byte[] digest = sha256((seedPkg == null ? "blackbox" : seedPkg) + ":" + userId + ":meid");
        StringBuilder sb = new StringBuilder(14);
        sb.append("A0");
        for (int i = 0; i < 6; i++) {
            sb.append(String.format(Locale.US, "%02X", digest[i] & 0xFF));
        }
        return sb.substring(0, 14);
    }

    public static String getVirtualImsi(String seedPkg, int userId, String profile) {
        String mccmnc = getOperatorNumeric(profile);
        byte[] digest = sha256((seedPkg == null ? "blackbox" : seedPkg) + ":" + userId + ":imsi");
        StringBuilder sb = new StringBuilder(15);
        sb.append(mccmnc);
        int idx = 0;
        while (sb.length() < 15) {
            sb.append((digest[idx++ % digest.length] & 0xFF) % 10);
        }
        return sb.substring(0, 15);
    }

    public static String getVirtualIccid(String seedPkg, int userId, String profile) {
        String country = getCountryIso(profile);
        String ccDigits = "1";
        if ("gb".equals(country)) ccDigits = "44";
        else if ("in".equals(country)) ccDigits = "91";
        else if ("cn".equals(country)) ccDigits = "86";

        byte[] digest = sha256((seedPkg == null ? "blackbox" : seedPkg) + ":" + userId + ":iccid");
        StringBuilder sb = new StringBuilder(20);
        sb.append("89").append(ccDigits);
        int idx = 0;
        while (sb.length() < 19) {
            sb.append((digest[idx++ % digest.length] & 0xFF) % 10);
        }
        sb.append(computeLuhnCheckDigit(sb.toString()));
        return sb.toString();
    }

    private static char computeLuhnCheckDigit(String digits) {
        int sum = 0;
        boolean alt = true;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (alt) {
                d *= 2;
                if (d > 9) d -= 9;
            }
            sum += d;
            alt = !alt;
        }
        int check = (10 - (sum % 10)) % 10;
        return (char) ('0' + check);
    }

    private static byte[] sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return md.digest(input.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            byte[] fallback = new byte[32];
            byte[] src = input.getBytes(StandardCharsets.UTF_8);
            for (int i = 0; i < fallback.length; i++) {
                fallback[i] = src[i % src.length];
            }
            return fallback;
        }
    }
}
