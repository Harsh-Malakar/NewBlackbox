package top.niunaijun.blackbox.fake.service.context.providers;

import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Bundle;

import java.io.FileNotFoundException;
import java.lang.reflect.Method;

import top.niunaijun.blackbox.core.env.BoxRuntimeConfig;

/**
 * Masks sensitive host ContentProviders (Contacts, Call Logs, SMS/MMS, Calendar, MediaStore)
 * so sandboxed apps think access is granted while seeing an isolated empty device state.
 */
public final class VirtualProviderMask {
    private VirtualProviderMask() {
    }

    public static boolean isMaskedAuthority(String authority) {
        if (authority == null || !BoxRuntimeConfig.get().isMaskRealData()) {
            return false;
        }
        return authority.equals("contacts")
                || authority.equals("com.android.contacts")
                || authority.equals("call_log")
                || authority.equals("call_log_shadow")
                || authority.equals("sms")
                || authority.equals("mms")
                || authority.equals("mms-sms")
                || authority.equals("com.android.calendar")
                || authority.equals("media")
                || authority.equals("downloads");
    }

    public static boolean isMaskedUri(Uri uri) {
        if (uri == null) return false;
        return isMaskedAuthority(uri.getAuthority());
    }

    public static boolean isMaskedArgs(Object[] args) {
        if (args == null || !BoxRuntimeConfig.get().isMaskRealData()) {
            return false;
        }
        for (Object arg : args) {
            if (arg instanceof Uri && isMaskedUri((Uri) arg)) {
                return true;
            }
        }
        return false;
    }

    public static Object handleMaskedCall(Method method, Object[] args) throws FileNotFoundException {
        String name = method.getName();
        switch (name) {
            case "query": {
                String[] projection = findProjection(args);
                if (projection == null || projection.length == 0) {
                    projection = new String[]{"_id"};
                }
                return new MatrixCursor(projection);
            }
            case "insert":
                return findFirstUri(args);
            case "update":
            case "delete":
            case "bulkInsert":
                return 0;
            case "applyBatch":
                return new android.content.ContentProviderResult[0];
            case "call":
                return new Bundle();
            case "getType":
                return null;
            case "openFile":
            case "openAssetFile":
            case "openTypedAssetFile":
                throw new FileNotFoundException("Isolated by BlackBox sandbox");
            default:
                return null;
        }
    }

    private static String[] findProjection(Object[] args) {
        if (args == null) return null;
        for (Object arg : args) {
            if (arg instanceof String[]) {
                return (String[]) arg;
            }
        }
        return null;
    }

    private static Uri findFirstUri(Object[] args) {
        if (args == null) return null;
        for (Object arg : args) {
            if (arg instanceof Uri) {
                return (Uri) arg;
            }
        }
        return null;
    }
}
