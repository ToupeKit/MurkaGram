/*
 * This is the source code of MurkaGram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 */

package com.exteragram.messenger.plugins.utils;

import com.chaquo.python.Reflector;

import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * The app supports Android 6, so D8 turns a default method of an interface into an abstract one and adds a synthetic method
 * with its code to the classes. Chaquopy skips synthetic methods, finds only the abstract one and refuses to call it
 * (for example getUrl() of a bot button). Called from _chaquopy_compat.py for every Java class that Python gets to know.
 */
public final class ChaquopyReflection {

    private static final Set<Class<?>> done = Collections.synchronizedSet(new HashSet<>());
    private static Method loadMethod;

    private ChaquopyReflection() {
    }

    public static void addDefaultMethods(Class<?> klass) throws ReflectiveOperationException {
        // classes of Android itself are not processed by D8
        if (klass.isInterface() || klass.isArray() || klass.isPrimitive() || klass.getClassLoader() == Object.class.getClassLoader()) {
            return;
        }
        if (!done.add(klass)) {
            return;
        }
        final Method[] methods;
        try {
            methods = klass.getDeclaredMethods();
        } catch (NoClassDefFoundError e) {
            return; // the class mentions something this Android version does not have
        }
        for (Method method : methods) {
            if (!method.isSynthetic() || method.isBridge() || !Modifier.isPublic(method.getModifiers()) ||
                Modifier.isStatic(method.getModifiers()) || method.getName().indexOf('$') >= 0) {
                continue;
            }
            final Reflector reflector = Reflector.getInstance(klass);
            synchronized (reflector) {
                reflector.getMethods(method.getName()); // loads the usual methods first
                loadMethod().invoke(reflector, method, method.getName());
            }
        }
    }

    private static synchronized Method loadMethod() throws ReflectiveOperationException {
        if (loadMethod == null) {
            loadMethod = Reflector.class.getDeclaredMethod("loadMethod", Member.class, String.class);
            loadMethod.setAccessible(true);
        }
        return loadMethod;
    }
}
