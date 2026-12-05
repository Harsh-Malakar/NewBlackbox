package top.niunaijun.blackbox.utils.compat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import black.android.content.pm.BRParceledListSlice;

public class ParceledListSliceCompat {

	public static boolean isReturnParceledListSlice(Method method) {
		return method != null && method.getReturnType() == BRParceledListSlice.getRealClass();
	}

	public static boolean isParceledListSlice(Object obj) {
		return obj != null && obj.getClass() == BRParceledListSlice.getRealClass();
	}

	public static Object create(List<?> list) {
		if (list == null) {
			list = Collections.emptyList();
		}
		Object slice = BRParceledListSlice.get()._new(list);
		if (slice != null) {
			return slice;
		} else {
			slice = BRParceledListSlice.get()._new();
		}
		for (Object item : list) {
			BRParceledListSlice.get(slice).append(item);
		}
		BRParceledListSlice.get(slice).setLastSlice(true);
		return slice;
	}

	public static Object create(Method method, List<?> list) {
		if (list == null) {
			list = Collections.emptyList();
		}
		if (method != null) {
			Class<?> retType = method.getReturnType();
			if (retType != null && retType != Object.class
					&& retType != BRParceledListSlice.getRealClass()
					&& !List.class.isAssignableFrom(retType)) {
				try {
					Constructor<?> ctor = retType.getDeclaredConstructor(List.class);
					ctor.setAccessible(true);
					return ctor.newInstance(list);
				} catch (Throwable ignored) {
				}
				try {
					Constructor<?> ctor = retType.getDeclaredConstructor();
					ctor.setAccessible(true);
					Object instance = ctor.newInstance();
					if (!setListField(retType, instance, list)) {
						Method append = retType.getMethod("append", Object.class);
						for (Object item : list) {
							append.invoke(instance, item);
						}
						try {
							retType.getMethod("setLastSlice", boolean.class).invoke(instance, true);
						} catch (Throwable ignored) {
						}
					}
					return instance;
				} catch (Throwable ignored) {
				}
			}
		}
		return create(list);
	}

	private static boolean setListField(Class<?> cls, Object instance, List<?> list) {
		for (Class<?> cur = cls; cur != null && cur != Object.class; cur = cur.getSuperclass()) {
			try {
				Field f = cur.getDeclaredField("mList");
				f.setAccessible(true);
				f.set(instance, new ArrayList<>(list));
				return true;
			} catch (NoSuchFieldException ignored) {
			} catch (Throwable t) {
				return false;
			}
		}
		return false;
	}
}
