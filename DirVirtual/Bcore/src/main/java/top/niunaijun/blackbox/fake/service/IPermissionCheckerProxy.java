package top.niunaijun.blackbox.fake.service;

import android.content.pm.PackageManager;
import android.os.IBinder;

import java.lang.reflect.Method;

import black.android.os.BRServiceManager;
import top.niunaijun.blackbox.fake.hook.BinderInvocationStub;
import top.niunaijun.blackbox.fake.service.base.ValueMethodProxy;
import top.niunaijun.blackbox.utils.Slog;

/**
 * Proxies {@code permission_checker} (Android 12+ {@code android.permission.IPermissionChecker})
 * so Framework {@code @EnforcePermission} / {@code PermissionEnforcer} checks (such as GMS
 * {@code IAccountAuthenticator$Stub.addAccount_enforcePermission}) succeed inside virtual apps.
 */
public class IPermissionCheckerProxy extends BinderInvocationStub {
    public static final String TAG = "IPermissionCheckerProxy";
    private static final String SERVICE_NAME = "permission_checker";

    public IPermissionCheckerProxy() {
        super(BRServiceManager.get().getService(SERVICE_NAME));
    }

    @Override
    protected Object getWho() {
        try {
            IBinder binder = BRServiceManager.get().getService(SERVICE_NAME);
            if (binder == null) return null;
            Class<?> stubClass = Class.forName("android.permission.IPermissionChecker$Stub");
            Method asInterface = stubClass.getMethod("asInterface", IBinder.class);
            return asInterface.invoke(null, binder);
        } catch (Throwable t) {
            Slog.w(TAG, "Failed to resolve IPermissionChecker$Stub: " + t.getMessage());
            return null;
        }
    }

    @Override
    protected void inject(Object baseInvocation, Object proxyInvocation) {
        replaceSystemService(SERVICE_NAME);
    }

    @Override
    protected void onBindMethod() {
        super.onBindMethod();
        addMethodHook(new ValueMethodProxy("checkPermission", PackageManager.PERMISSION_GRANTED));
        addMethodHook(new ValueMethodProxy("checkOp", PackageManager.PERMISSION_GRANTED));
        addMethodHook(new ValueMethodProxy("finishDataDelivery", null));
    }

    @Override
    public boolean isBadEnv() {
        return false;
    }
}
