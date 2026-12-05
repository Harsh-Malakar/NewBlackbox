package top.niunaijun.blackbox.fake.service;

import android.os.Build;
import android.os.IInterface;
import android.view.WindowManager;

import java.lang.reflect.Method;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.core.env.BoxRuntimeConfig;
import top.niunaijun.blackbox.fake.hook.BinderInvocationStub;
import top.niunaijun.blackbox.fake.hook.MethodHook;
import top.niunaijun.blackbox.fake.hook.ProxyMethod;


public class IWindowSessionProxy extends BinderInvocationStub {
    public static final String TAG = "WindowSessionStub";

    private final IInterface mSession;

    public IWindowSessionProxy(IInterface session) {
        super(session.asBinder());
        mSession = session;
    }

    @Override
    protected Object getWho() {
        return mSession;
    }

    @Override
    protected void inject(Object baseInvocation, Object proxyInvocation) {
    }

    @Override
    public boolean isBadEnv() {
        return false;
    }

    @Override
    public Object getProxyInvocation() {
        return super.getProxyInvocation();
    }

    @SuppressWarnings("deprecation")
    private static void sanitizeLayoutParams(Object[] args, boolean normalizeType) {
        if (args == null) return;
        boolean disableSecure = BoxRuntimeConfig.get().isDisableFlagSecure()
                || BlackBoxCore.get().isDisableFlagSecure();
        for (Object arg : args) {
            if (arg instanceof WindowManager.LayoutParams) {
                WindowManager.LayoutParams lp = (WindowManager.LayoutParams) arg;
                lp.packageName = BlackBoxCore.getHostPkg();
                if (disableSecure) {
                    lp.flags &= ~WindowManager.LayoutParams.FLAG_SECURE;
                }
                if (normalizeType && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    if (lp.type == WindowManager.LayoutParams.TYPE_PHONE
                            || lp.type == WindowManager.LayoutParams.TYPE_PRIORITY_PHONE
                            || lp.type == WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
                            || lp.type == WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY
                            || lp.type == WindowManager.LayoutParams.TYPE_TOAST) {
                        lp.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
                    }
                }
            }
        }
    }

    @ProxyMethod("addToDisplay")
    public static class AddToDisplay extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            sanitizeLayoutParams(args, true);
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("addToDisplayAsUser")
    public static class AddToDisplayAsUser extends AddToDisplay {
    }

    @ProxyMethod("addToDisplayWithoutInputChannel")
    public static class AddToDisplayWithoutInputChannel extends AddToDisplay {
    }

    @ProxyMethod("relayout")
    public static class Relayout extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            sanitizeLayoutParams(args, false);
            return method.invoke(who, args);
        }
    }
}
