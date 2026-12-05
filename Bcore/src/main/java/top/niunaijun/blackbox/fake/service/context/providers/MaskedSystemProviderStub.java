package top.niunaijun.blackbox.fake.service.context.providers;

import android.os.IInterface;

import java.lang.reflect.Method;

/**
 * Wraps a ContentProviderHolder's IContentProvider for a masked authority
 * (Contacts, CallLog, SMS/MMS, Calendar, MediaStore) so every query/insert/update/delete/call
 * returns an isolated empty sandbox response without ever reaching real device data.
 */
public class MaskedSystemProviderStub extends SystemProviderStub {
    private IInterface mBase;
    private String mAuthority;

    public IInterface wrapperMasked(IInterface contentProviderProxy, String authority) {
        mBase = contentProviderProxy;
        mAuthority = authority;
        return super.wrapper(contentProviderProxy, authority);
    }

    @Override
    protected Object getWho() {
        return mBase;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        if ("asBinder".equals(method.getName())) {
            return method.invoke(mBase, args);
        }
        if (VirtualProviderMask.isMaskedAuthority(mAuthority) || VirtualProviderMask.isMaskedArgs(args)) {
            return VirtualProviderMask.handleMaskedCall(method, args);
        }
        return super.invoke(proxy, method, args);
    }
}
