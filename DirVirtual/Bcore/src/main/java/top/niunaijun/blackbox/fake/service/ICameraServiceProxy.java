package top.niunaijun.blackbox.fake.service;

import android.os.IBinder;

import java.lang.reflect.Array;
import java.lang.reflect.Method;

import black.android.os.BRServiceManager;
import top.niunaijun.blackbox.core.env.BoxRuntimeConfig;
import top.niunaijun.blackbox.fake.hook.BinderInvocationStub;
import top.niunaijun.blackbox.utils.Slog;

/**
 * Masks the system Camera service (media.camera) when real-device data masking is enabled,
 * returning 0 cameras safely without requiring host CAMERA permission.
 */
public class ICameraServiceProxy extends BinderInvocationStub {
    public static final String TAG = "ICameraServiceProxy";
    private static final String SERVICE_NAME = "media.camera";

    public ICameraServiceProxy() {
        super(BRServiceManager.get().getService(SERVICE_NAME));
    }

    @Override
    protected Object getWho() {
        IBinder binder = BRServiceManager.get().getService(SERVICE_NAME);
        if (binder == null) return null;
        try {
            Class<?> stub = Class.forName("android.hardware.ICameraService$Stub");
            Method asInterface = stub.getMethod("asInterface", IBinder.class);
            return asInterface.invoke(null, binder);
        } catch (Throwable t) {
            Slog.w(TAG, "Unable to resolve ICameraService: " + t.getMessage());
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

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        if (BoxRuntimeConfig.get().isMaskRealData()) {
            String name = method.getName();
            Class<?> ret = method.getReturnType();
            if ("getNumberOfCameras".equals(name)) {
                return 0;
            }
            if (name.startsWith("addListener")) {
                if (ret.isArray() && ret.getComponentType() != null) {
                    return Array.newInstance(ret.getComponentType(), 0);
                }
                return null;
            }
            if ("removeListener".equals(name)) {
                return null;
            }
            if ("getCameraCharacteristics".equals(name) || "getCameraInfo".equals(name)) {
                return null;
            }
            if ("connectDevice".equals(name) || "connect".equals(name)) {
                throw new SecurityException("Camera masked by BlackBox sandbox");
            }
        }
        return super.invoke(proxy, method, args);
    }
}
