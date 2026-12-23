package de.nativeisland.diag;

import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import android.graphics.PointF;
import android.graphics.RectF;
import android.content.Context;

/** Lookup only. No constructor, instance method or class initializer is invoked. */
final class Signatures {
    static final String ROOT="com.android.quickstep.";
    private final ClassLoader loader;
    final Class<?> launcher, icon, widget, fallback, missing;
    final Method target;

    private Class<?> type(String suffix) throws ClassNotFoundException {
        return Class.forName(ROOT+suffix,false,loader);
    }
    private Class<?> variant(boolean portable,String standard,String alternate) throws ClassNotFoundException {
        if (portable) {
            try { return type(alternate); }
            catch (ClassNotFoundException absent) { /* Check the anonymous Quickstep implementation. */ }
        }
        return type(standard);
    }
    static Method require(Class<?> cls, String name, Class<?> returns, Class<?>... args)
            throws ReflectiveOperationException {
        Method m=cls.getDeclaredMethod(name,args);
        int flags=m.getModifiers();
        if (m.getDeclaringClass()!=cls || m.getReturnType()!=returns || Modifier.isStatic(flags)
            || Modifier.isAbstract(flags) || Modifier.isNative(flags) || !Modifier.isPublic(flags))
            throw new NoSuchMethodException(name);
        return m;
    }
    // DeviceProfile is a class in the verified launcher APK, not a platform hidden API.
    @android.annotation.SuppressLint("PrivateApi")
    Signatures(ClassLoader classLoader,boolean portable) throws ReflectiveOperationException {
        loader=classLoader;
        Class<?> base=type("SwipeUpAnimationLogic");
        Class<?> abs=type("AbsSwipeUpHandler");
        launcher=variant(portable,"LauncherSwipeHandlerV2","LauncherSwipeHandler");
        String prefix=launcher.getSimpleName()+"$";
        if (!base.isAssignableFrom(abs) || !abs.isAssignableFrom(launcher))
            throw new NoSuchMethodException("hierarchy");
        Class<?> factory=type("SwipeUpAnimationLogic$HomeAnimationFactory");
        icon=variant(portable,prefix+"3",prefix+"FloatingIconHomeAnimationFactory");
        widget=variant(portable,prefix+"4",prefix+"FloatingWidgetHomeAnimationFactory");
        fallback=variant(portable,prefix+"2",prefix+"DefaultHomeAnimationFactory");
        missing=variant(portable,prefix+"1",prefix+"FallbackHomeAnimationFactory");
        for (Class<?> f : new Class<?>[]{factory,icon,widget}) {
            if (!factory.isAssignableFrom(f)) throw new NoSuchMethodException("factory");
            require(f,"getWindowTargetRect",RectF.class);
        }
        if (portable && (!factory.isAssignableFrom(fallback) ||
                fallback.getMethod("getWindowTargetRect").getDeclaringClass()!=factory ||
                fallback.getMethod("getWindowAlpha",float.class).getDeclaringClass()!=factory))
            throw new NoSuchMethodException("default factory");
        Class<?> rect=type("util.RectFSpringAnim");
        Class<?> array=Array.newInstance(rect,0).getClass();
        require(abs,"onGestureEnded",void.class,float.class,PointF.class,boolean.class);
        require(abs,"createWindowAnimationToHome",array,float.class,factory);
        require(rect,"start",void.class,Context.class,
                Class.forName("com.android.launcher3.DeviceProfile",false,loader),PointF.class);
        require(type("SwipeUpAnimationLogic$SpringAnimationRunner"),"onUpdate",
                void.class,RectF.class,float.class);
        target=require(base,"createWindowAnimationToHome",array,float.class,factory);
    }
    int classify(Object arg) {
        if (icon.isInstance(arg)) return Protocol.ICON;
        if (widget.isInstance(arg)) return Protocol.WIDGET;
        if (fallback.isInstance(arg)||missing.isInstance(arg)) return Protocol.STANDARD;
        return Protocol.OTHER;
    }
}
