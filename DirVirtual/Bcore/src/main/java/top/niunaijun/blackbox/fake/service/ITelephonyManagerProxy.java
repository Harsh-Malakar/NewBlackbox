package top.niunaijun.blackbox.fake.service;

import android.content.Context;
import android.os.IBinder;
import android.telephony.TelephonyManager;
import android.util.Log;

import java.lang.reflect.Method;
import java.util.List;

import black.android.os.BRServiceManager;
import black.com.android.internal.telephony.BRITelephonyStub;
import top.niunaijun.blackbox.app.BActivityThread;
import top.niunaijun.blackbox.core.env.BoxRuntimeConfig;
import top.niunaijun.blackbox.entity.location.BCell;
import top.niunaijun.blackbox.fake.frameworks.BLocationManager;
import top.niunaijun.blackbox.fake.hook.BinderInvocationStub;
import top.niunaijun.blackbox.fake.hook.MethodHook;
import top.niunaijun.blackbox.fake.hook.ProxyMethod;


public class ITelephonyManagerProxy extends BinderInvocationStub {
    public static final String TAG = "ITelephonyManagerProxy";

    public ITelephonyManagerProxy() {
        super(BRServiceManager.get().getService(Context.TELEPHONY_SERVICE));
    }

    @Override
    protected Object getWho() {
        IBinder telephony = BRServiceManager.get().getService(Context.TELEPHONY_SERVICE);
        return BRITelephonyStub.get().asInterface(telephony);
    }

    @Override
    protected void inject(Object baseInvocation, Object proxyInvocation) {
        replaceSystemService(Context.TELEPHONY_SERVICE);
    }

    @Override
    public boolean isBadEnv() {
        return false;
    }

    private static String activePkg() {
        String pkg = BActivityThread.getAppPackageName();
        return pkg != null ? pkg : "blackbox";
    }

    @ProxyMethod("getDeviceId")
    public static class GetDeviceId extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (BoxRuntimeConfig.get().isGsmSpoofEnabled()) {
                return BoxRuntimeConfig.getVirtualImei(activePkg(), BActivityThread.getUserId(), 0);
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("getImeiForSlot")
    public static class getImeiForSlot extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (BoxRuntimeConfig.get().isGsmSpoofEnabled()) {
                int slot = (args != null && args.length > 0 && args[0] instanceof Integer) ? (Integer) args[0] : 0;
                return BoxRuntimeConfig.getVirtualImei(activePkg(), BActivityThread.getUserId(), slot);
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("getMeidForSlot")
    public static class GetMeidForSlot extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (BoxRuntimeConfig.get().isGsmSpoofEnabled()) {
                return BoxRuntimeConfig.getVirtualMeid(activePkg(), BActivityThread.getUserId());
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("isUserDataEnabled")
    public static class IsUserDataEnabled extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return true;
        }
    }

    @ProxyMethod("getLine1NumberForDisplay")
    public static class getLine1NumberForDisplay extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return null;
        }
    }

    @ProxyMethod("getSubscriberId")
    public static class GetSubscriberId extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            BoxRuntimeConfig cfg = BoxRuntimeConfig.get();
            if (cfg.isGsmSpoofEnabled()) {
                return BoxRuntimeConfig.getVirtualImsi(activePkg(), BActivityThread.getUserId(), cfg.getGsmCarrierProfile());
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("getDeviceIdWithFeature")
    public static class GetDeviceIdWithFeature extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (BoxRuntimeConfig.get().isGsmSpoofEnabled()) {
                return BoxRuntimeConfig.getVirtualImei(activePkg(), BActivityThread.getUserId(), 0);
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("getSimSerialNumber")
    public static class GetSimSerialNumber extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            BoxRuntimeConfig cfg = BoxRuntimeConfig.get();
            if (cfg.isGsmSpoofEnabled()) {
                return BoxRuntimeConfig.getVirtualIccid(activePkg(), BActivityThread.getUserId(), cfg.getGsmCarrierProfile());
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("getCellLocation")
    public static class GetCellLocation extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (BLocationManager.isFakeLocationEnable()) {
                BCell cell = BLocationManager.get().getCell(BActivityThread.getUserId(), BActivityThread.getAppPackageName());
                if (cell != null) {
                    return null;
                }
            }
            try {
                return method.invoke(who, args);
            } catch (Throwable e) {
                return null;
            }
        }
    }

    @ProxyMethod("getAllCellInfo")
    public static class GetAllCellInfo extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (BLocationManager.isFakeLocationEnable()) {
                List<BCell> cell = BLocationManager.get().getAllCell(BActivityThread.getUserId(), BActivityThread.getAppPackageName());
                return cell;
            }
            try {
                return method.invoke(who, args);
            } catch (Throwable e) {
                return null;
            }
        }
    }

    @ProxyMethod("getNetworkOperator")
    public static class GetNetworkOperator extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            BoxRuntimeConfig cfg = BoxRuntimeConfig.get();
            if (cfg.isGsmSpoofEnabled()) {
                return BoxRuntimeConfig.getOperatorNumeric(cfg.getGsmCarrierProfile());
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("getNetworkOperatorName")
    public static class GetNetworkOperatorName extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            BoxRuntimeConfig cfg = BoxRuntimeConfig.get();
            if (cfg.isGsmSpoofEnabled()) {
                return BoxRuntimeConfig.getOperatorName(cfg.getGsmCarrierProfile());
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("getSimOperatorNumericForPhone")
    public static class GetSimOperatorNumericForPhone extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            BoxRuntimeConfig cfg = BoxRuntimeConfig.get();
            if (cfg.isGsmSpoofEnabled()) {
                return BoxRuntimeConfig.getOperatorNumeric(cfg.getGsmCarrierProfile());
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("getSimOperatorNameForPhone")
    public static class GetSimOperatorNameForPhone extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            BoxRuntimeConfig cfg = BoxRuntimeConfig.get();
            if (cfg.isGsmSpoofEnabled()) {
                return BoxRuntimeConfig.getOperatorName(cfg.getGsmCarrierProfile());
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("getNetworkCountryIsoForPhone")
    public static class GetNetworkCountryIsoForPhone extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            BoxRuntimeConfig cfg = BoxRuntimeConfig.get();
            if (cfg.isGsmSpoofEnabled()) {
                return BoxRuntimeConfig.getCountryIso(cfg.getGsmCarrierProfile());
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("getSimStateForSlotIndex")
    public static class GetSimStateForSlotIndex extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (BoxRuntimeConfig.get().isGsmSpoofEnabled()) {
                return TelephonyManager.SIM_STATE_READY;
            }
            try {
                return method.invoke(who, args);
            } catch (Throwable e) {
                return TelephonyManager.SIM_STATE_READY;
            }
        }
    }

    @ProxyMethod("getActivePhoneTypeForSlot")
    public static class GetActivePhoneTypeForSlot extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (BoxRuntimeConfig.get().isGsmSpoofEnabled()) {
                return TelephonyManager.PHONE_TYPE_GSM;
            }
            try {
                return method.invoke(who, args);
            } catch (Throwable e) {
                return TelephonyManager.PHONE_TYPE_GSM;
            }
        }
    }

    @ProxyMethod("getNetworkTypeForSubscriber")
    public static class GetNetworkTypeForSubscriber extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (BoxRuntimeConfig.get().isGsmSpoofEnabled()) {
                return TelephonyManager.NETWORK_TYPE_LTE;
            }
            try {
                return method.invoke(who, args);
            } catch (Throwable e) {
                return TelephonyManager.NETWORK_TYPE_LTE;
            }
        }
    }

    @ProxyMethod("getDataNetworkTypeForSubscriber")
    public static class GetDataNetworkTypeForSubscriber extends GetNetworkTypeForSubscriber {
    }

    @ProxyMethod("getNeighboringCellInfo")
    public static class GetNeighboringCellInfo extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (BLocationManager.isFakeLocationEnable()) {
                return null;
            }
            try {
                return method.invoke(who, args);
            } catch (Throwable e) {
                Log.w(TAG, "getNeighboringCellInfo failed: " + e.getMessage());
                return null;
            }
        }
    }
}
