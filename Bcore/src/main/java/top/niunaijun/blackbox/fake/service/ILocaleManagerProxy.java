package top.niunaijun.blackbox.fake.service;

import android.os.Build;
import android.os.IBinder;
import android.os.LocaleList;

import java.lang.reflect.Method;

import black.android.os.BRServiceManager;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.fake.hook.BinderInvocationStub;
import top.niunaijun.blackbox.fake.hook.MethodHook;
import top.niunaijun.blackbox.fake.hook.ProxyMethod;
import top.niunaijun.blackbox.utils.MethodParameterUtils;
import top.niunaijun.blackbox.utils.Slog;

/**
 * Proxies {@code Context.LOCALE_SERVICE} ("locale") on Android 13+ so apps querying
 * {@code LocaleManager.getApplicationLocales()} do not crash with
 * {@code SecurityException: READ_APP_SPECIFIC_LOCALES}.
 */
public class ILocaleManagerProxy extends BinderInvocationStub {
    public static final String TAG = "ILocaleManagerProxy";
    private static final String SERVICE_NAME = "locale";

    public ILocaleManagerProxy() {
        super(BRServiceManager.get().getService(SERVICE_NAME));
    }

    @Override
    protected Object getWho() {
        try {
            IBinder binder = BRServiceManager.get().getService(SERVICE_NAME);
            if (binder == null) return null;
            Class<?> stubClass = Class.forName("android.app.ILocaleManager$Stub");
            Method asInterface = stubClass.getMethod("asInterface", IBinder.class);
            return asInterface.invoke(null, binder);
        } catch (Throwable t) {
            Slog.w(TAG, "Failed to resolve ILocaleManager$Stub: " + t.getMessage());
            return null;
        }
    }

    @Override
    protected void inject(Object baseInvocation, Object proxyInvocation) {
        replaceSystemService(SERVICE_NAME);
    }

    @Override
    public boolean isBadEnv() {
        return false;
    }

    @ProxyMethod("getApplicationLocales")
    public static class GetApplicationLocales extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            MethodParameterUtils.replaceFirstAppPkg(args);
            try {
                Object result = method.invoke(who, args);
                if (result != null) return result;
            } catch (Throwable t) {
                Slog.w(TAG, "getApplicationLocales fallback: " + t.getMessage());
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                return LocaleList.getEmptyLocaleList();
            }
            return null;
        }
    }

    @ProxyMethod("setApplicationLocales")
    public static class SetApplicationLocales extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            MethodParameterUtils.replaceFirstAppPkg(args);
            try {
                return method.invoke(who, args);
            } catch (Throwable t) {
                Slog.w(TAG, "setApplicationLocales suppressed: " + t.getMessage());
                return null;
            }
        }
    }

    @ProxyMethod("getOverrideLocaleConfig")
    public static class GetOverrideLocaleConfig extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            MethodParameterUtils.replaceFirstAppPkg(args);
            try {
                return method.invoke(who, args);
            } catch (Throwable t) {
                Slog.w(TAG, "getOverrideLocaleConfig suppressed: " + t.getMessage());
                return null;
            }
        }
    }

    @ProxyMethod("setOverrideLocaleConfig")
    public static class SetOverrideLocaleConfig extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            MethodParameterUtils.replaceFirstAppPkg(args);
            try {
                return method.invoke(who, args);
            } catch (Throwable t) {
                Slog.w(TAG, "setOverrideLocaleConfig suppressed: " + t.getMessage());
                return null;
            }
        }
    }
}
