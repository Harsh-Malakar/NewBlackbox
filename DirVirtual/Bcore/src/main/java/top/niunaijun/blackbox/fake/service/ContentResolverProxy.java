package top.niunaijun.blackbox.fake.service;

import android.net.Uri;

import java.lang.reflect.Method;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.fake.hook.MethodHook;
import top.niunaijun.blackbox.fake.hook.ProxyMethod;
import top.niunaijun.blackbox.fake.service.context.providers.VirtualProviderMask;
import top.niunaijun.blackbox.utils.Slog;
import top.niunaijun.blackbox.fake.hook.ClassInvocationStub;


public class ContentResolverProxy extends ClassInvocationStub {
    public static final String TAG = "ContentResolverProxy";

    public ContentResolverProxy() {
        super();
    }

    @Override
    protected Object getWho() {
        
        return BlackBoxCore.getContext().getContentResolver();
    }

    @Override
    protected void inject(Object baseInvocation, Object proxyInvocation) {
        
    }

    @Override
    public boolean isBadEnv() {
        return false;
    }

    
    @ProxyMethod("query")
    public static class Query extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (VirtualProviderMask.isMaskedArgs(args)) {
                return VirtualProviderMask.handleMaskedCall(method, args);
            }
            return method.invoke(who, args);
        }
    }

    
    @ProxyMethod("insert")
    public static class Insert extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (VirtualProviderMask.isMaskedArgs(args)) {
                return VirtualProviderMask.handleMaskedCall(method, args);
            }
            return method.invoke(who, args);
        }
    }

    
    @ProxyMethod("update")
    public static class Update extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (VirtualProviderMask.isMaskedArgs(args)) {
                return VirtualProviderMask.handleMaskedCall(method, args);
            }
            return method.invoke(who, args);
        }
    }

    
    @ProxyMethod("delete")
    public static class Delete extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (VirtualProviderMask.isMaskedArgs(args)) {
                return VirtualProviderMask.handleMaskedCall(method, args);
            }
            return method.invoke(who, args);
        }
    }
}
