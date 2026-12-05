package top.niunaijun.blackbox.fake.delegate;

import android.app.IServiceConnection;
import android.content.ComponentName;
import android.content.Intent;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.RemoteException;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

import black.android.app.BRIServiceConnectionO;
import top.niunaijun.blackbox.utils.compat.BuildCompat;

public class ServiceConnectionDelegate extends IServiceConnection.Stub {
    private static final String DESCRIPTOR = "android.app.IServiceConnection";
    private static final Map<IBinder, ServiceConnectionDelegate> sServiceConnectDelegate = new HashMap<>();
    private static final Method sMethodConnected4;
    private static final Class<?> sSessionParamType;

    static {
        Method m4 = null;
        Class<?> sessionType = null;
        for (Method m : IServiceConnection.class.getMethods()) {
            if ("connected".equals(m.getName()) && m.getParameterCount() == 4) {
                m4 = m;
                sessionType = m.getParameterTypes()[2];
                break;
            }
        }
        sMethodConnected4 = m4;
        sSessionParamType = sessionType;
    }

    private final IServiceConnection mConn;
    private final ComponentName mComponentName;

    private ServiceConnectionDelegate(IServiceConnection mConn, ComponentName targetComponent) {
        this.mConn = mConn;
        this.mComponentName = targetComponent;
    }

    public static ServiceConnectionDelegate getDelegate(IBinder iBinder) {
        return sServiceConnectDelegate.get(iBinder);
    }

    public static IServiceConnection createProxy(IServiceConnection base, Intent intent) {
        final IBinder iBinder = base.asBinder();
        ServiceConnectionDelegate delegate = sServiceConnectDelegate.get(iBinder);
        if (delegate == null) {
            try {
                iBinder.linkToDeath(new IBinder.DeathRecipient() {
                    @Override
                    public void binderDied() {
                        sServiceConnectDelegate.remove(iBinder);
                        iBinder.unlinkToDeath(this, 0);
                    }
                }, 0);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
            delegate = new ServiceConnectionDelegate(base, intent.getComponent());
            sServiceConnectDelegate.put(iBinder, delegate);
        }
        return delegate;
    }

    @Override
    public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
        if (code == IBinder.FIRST_CALL_TRANSACTION) {
            data.enforceInterface(DESCRIPTOR);
            ComponentName name = (data.readInt() != 0)
                    ? ComponentName.CREATOR.createFromParcel(data) : null;
            IBinder service = data.readStrongBinder();
            Object session = null;
            boolean dead = false;
            if (sMethodConnected4 != null && sSessionParamType != null) {
                session = readSessionArg(data, sSessionParamType);
                dead = data.readInt() != 0;
            } else if (data.dataAvail() > 0) {
                dead = data.readInt() != 0;
            }
            dispatchConnected(name, service, session, dead);
            return true;
        }
        if (code == IBinder.INTERFACE_TRANSACTION) {
            if (reply != null) {
                reply.writeString(DESCRIPTOR);
            }
            return true;
        }
        return super.onTransact(code, data, reply, flags);
    }

    private static Object readSessionArg(Parcel data, Class<?> type) {
        try {
            if (IInterface.class.isAssignableFrom(type)) {
                IBinder binder = data.readStrongBinder();
                if (binder == null) return null;
                Class<?> stub = Class.forName(type.getName() + "$Stub");
                Method asInterface = stub.getMethod("asInterface", IBinder.class);
                return asInterface.invoke(null, binder);
            }
            if (Parcelable.class.isAssignableFrom(type)) {
                if (data.readInt() != 0) {
                    Field creatorField = type.getField("CREATOR");
                    @SuppressWarnings("unchecked")
                    Parcelable.Creator<?> creator = (Parcelable.Creator<?>) creatorField.get(null);
                    if (creator != null) {
                        return creator.createFromParcel(data);
                    }
                }
                return null;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private void dispatchConnected(ComponentName name, IBinder service, Object session, boolean dead) throws RemoteException {
        ComponentName target = mComponentName != null ? mComponentName : name;
        if (sMethodConnected4 != null) {
            try {
                sMethodConnected4.invoke(mConn, target, service, session, dead);
                return;
            } catch (Throwable ignored) {
            }
        }
        connected(target, service, dead);
    }

    @Override
    public void connected(ComponentName name, IBinder service) throws RemoteException {
        connected(name, service, false);
    }

    public void connected(ComponentName name, IBinder service, boolean dead) throws RemoteException {
        ComponentName target = mComponentName != null ? mComponentName : name;
        if (BuildCompat.isOreo()) {
            BRIServiceConnectionO.get(mConn).connected(target, service, dead);
        } else {
            mConn.connected(target, service);
        }
    }
}
