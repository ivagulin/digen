package org.tpc.di.digen;

import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;

/**
 * Starts PDGF on a URLClassLoader. The system application loader on Java 9+
 * is not a URLClassLoader, and PDGF casts its own loader to that type to
 * install plugins.
 */
public class PdGfLaunch {
    public static void main(String[] args) throws Exception {
        File home = new File(".").getAbsoluteFile();
        List<URL> urls = new ArrayList<URL>();
        addJar(urls, new File(home, "pdgf.jar"));
        addJars(urls, new File(home, "extlib"));
        addJars(urls, new File(home, "plugins"));
        // Skip the application loader. It has DIGen.jar, so parent-first lookup
        // would define ClickHouseChannelProvider there, where PDGF is invisible.
        ClassLoader parent = ClassLoader.getSystemClassLoader().getParent();
        URLClassLoader loader = new URLClassLoader(urls.toArray(new URL[0]), parent);
        Thread.currentThread().setContextClassLoader(loader);
        // javassist.ClassPool.getDefault() only sees the system classpath.
        // PDGF jars live on this loader, so templates cannot resolve their superclasses.
        Class<?> poolClass = Class.forName("javassist.ClassPool", true, loader);
        Object pool = poolClass.getMethod("getDefault").invoke(null);
        Class<?> classPath = Class.forName("javassist.ClassPath", true, loader);
        Object path = Class.forName("javassist.LoaderClassPath", true, loader)
                .getConstructor(ClassLoader.class)
                .newInstance(loader);
        poolClass.getMethod("appendClassPath", classPath).invoke(pool, path);
        Class<?> controller = Class.forName("pdgf.Controller", true, loader);
        Method main = controller.getMethod("main", String[].class);
        main.invoke(null, new Object[] {args});
    }

    private static void addJars(List<URL> urls, File dir) throws Exception {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (int i = 0; i < files.length; i++) {
            File file = files[i];
            if (file.isFile() && file.getName().endsWith(".jar")) {
                addJar(urls, file);
            }
        }
    }

    private static void addJar(List<URL> urls, File jar) throws Exception {
        if (jar.isFile()) {
            urls.add(jar.toURI().toURL());
        }
    }
}
