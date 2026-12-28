package de.neokit.launcher.optifine;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;

public class LaunchWrapperPatcher {
    public static void main(String[] args) throws Exception {
        String cp = System.getProperty("java.class.path");
        String[] entries = cp.split(File.pathSeparator);
        URL[] urls = new URL[entries.length];
        for (int i = 0; i < entries.length; i++) {
            urls[i] = new File(entries[i]).toURI().toURL();
        }
        URLClassLoader bridge = new URLClassLoader(urls, getPlatformClassLoader()) {
            @Override
            public Class<?> loadClass(String name) throws ClassNotFoundException {
                Class<?> loaded = findLoadedClass(name);
                if (loaded != null) return loaded;
                try {
                    return findClass(name);
                } catch (ClassNotFoundException e) {
                    return super.loadClass(name);
                }
            }
        };
        try {
            Field scl = ClassLoader.class.getDeclaredField("scl");
            scl.setAccessible(true);
            scl.set(null, bridge);
        } catch (Exception e) {
            System.err.println("[LaunchWrapperPatcher] Could not set system classloader: " + e);
        }
        Thread.currentThread().setContextClassLoader(bridge);
        Class<?> launchClass = Class.forName("net.minecraft.launchwrapper.Launch", true, bridge);
        Method mainMethod = launchClass.getMethod("main", String[].class);
        mainMethod.invoke(null, (Object) args);
    }

    private static ClassLoader getPlatformClassLoader() {
        try {
            Method m = ClassLoader.class.getMethod("getPlatformClassLoader");
            return (ClassLoader) m.invoke(null);
        } catch (Exception e) {
            return null;
        }
    }
}
