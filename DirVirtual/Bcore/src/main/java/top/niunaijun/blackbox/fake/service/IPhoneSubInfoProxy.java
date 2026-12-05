package top.niunaijun.blackbox.fake.service;

import java.lang.reflect.Method;

import black.android.telephony.BRTelephonyManager;
import top.niunaijun.blackbox.app.BActivityThread;
import top.niunaijun.blackbox.core.env.BoxRuntimeConfig;
import top.niunaijun.blackbox.fake.hook.ClassInvocationStub;
import top.niunaijun.blackbox.fake.hook.MethodHook;
import top.niunaijun.blackbox.fake.hook.ProxyMethod;
import top.niunaijun.blackbox.utils.MethodParameterUtils;


public class IPhoneSubInfoProxy extends ClassInvocationStub {
    public static final String TAG = "IPhoneSubInfoProxy";

    public IPhoneSubInfoProxy() {
        if (BRTelephonyManager.get()._check_sServiceHandleCacheEnabled() != null) {
            BRTelephonyManager.get()._set_sServiceHandleCacheEnabled(true);
        }
        if (BRTelephonyManager.get()._check_getSubscriberInfoService() != null) {
            BRTelephonyManager.get().getSubscriberInfoService();
        }
    }

    @Override
    protected Object getWho() {
        return BRTelephonyManager.get().sIPhoneSubInfo();
    }

    @Override
    protected void inject(Object baseInvocation, Object proxyInvocation) {
        BRTelephonyManager.get()._set_sIPhoneSubInfo(proxyInvocation);
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        MethodParameterUtils.replaceFirstAppPkg(args);
        return super.invoke(proxy, method, args);
    }

    @Override
    public boolean isBadEnv() {
        return false;
    }

    private static String activePkg() {
        String pkg = BActivityThread.getAppPackageName();
        return pkg != null ? pkg : "blackbox";
    }

    @ProxyMethod("getLine1NumberForSubscriber")
    public static class getLine1NumberForSubscriber extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return null;
        }
    }

    @ProxyMethod("getDeviceIdForPhone")
    public static class GetDeviceIdForPhone extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (BoxRuntimeConfig.get().isGsmSpoofEnabled()) {
                int slot = (args != null && args.length > 0 && args[0] instanceof Integer) ? (Integer) args[0] : 0;
                return BoxRuntimeConfig.getVirtualImei(activePkg(), BActivityThread.getUserId(), slot);
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("getImeiForSubscriber")
    public static class GetImeiForSubscriber extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (BoxRuntimeConfig.get().isGsmSpoofEnabled()) {
                return BoxRuntimeConfig.getVirtualImei(activePkg(), BActivityThread.getUserId(), 0);
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("getSubscriberIdForSubscriber")
    public static class GetSubscriberIdForSubscriber extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            BoxRuntimeConfig cfg = BoxRuntimeConfig.get();
            if (cfg.isGsmSpoofEnabled()) {
                return BoxRuntimeConfig.getVirtualImsi(activePkg(), BActivityThread.getUserId(), cfg.getGsmCarrierProfile());
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("getIccSerialNumberForSubscriber")
    public static class GetIccSerialNumberForSubscriber extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            BoxRuntimeConfig cfg = BoxRuntimeConfig.get();
            if (cfg.isGsmSpoofEnabled()) {
                return BoxRuntimeConfig.getVirtualIccid(activePkg(), BActivityThread.getUserId(), cfg.getGsmCarrierProfile());
            }
            return method.invoke(who, args);
        }
    }
}
