package com.mervyn.applieddemonology.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import net.neoforged.fml.ModList;

public final class IrisCompat {
    private static final boolean IRIS_LOADED = ModList.get().isLoaded("iris");
    private static Object irisApiInstance;
    private static MethodHandle isShaderPackInUseHandle;
    private static MethodHandle isRenderingShadowPassHandle;
    private static boolean initialized = false;

    private IrisCompat() {
    }

    private static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        if (!IRIS_LOADED) {
            return;
        }
        try {
            Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            MethodHandle getInstance = lookup.findStatic(apiClass, "getInstance", MethodType.methodType(apiClass));
            irisApiInstance = getInstance.invoke();
            isShaderPackInUseHandle = lookup.findVirtual(apiClass, "isShaderPackInUse", MethodType.methodType(boolean.class));
            isRenderingShadowPassHandle = lookup.findVirtual(apiClass, "isRenderingShadowPass", MethodType.methodType(boolean.class));
        } catch (Throwable ignored) {
            irisApiInstance = null;
            isShaderPackInUseHandle = null;
            isRenderingShadowPassHandle = null;
        }
    }

    public static boolean isShaderPackInUse() {
        if (!IRIS_LOADED) {
            return false;
        }
        init();
        if (irisApiInstance == null || isShaderPackInUseHandle == null) {
            return false;
        }
        try {
            return (boolean) isShaderPackInUseHandle.invoke(irisApiInstance);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isRenderingShadowPass() {
        if (!IRIS_LOADED) {
            return false;
        }
        init();
        if (irisApiInstance == null || isRenderingShadowPassHandle == null) {
            return false;
        }
        try {
            return (boolean) isRenderingShadowPassHandle.invoke(irisApiInstance);
        } catch (Throwable ignored) {
            return false;
        }
    }
}
