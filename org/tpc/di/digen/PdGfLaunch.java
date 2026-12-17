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
    private static volatile Class<?> controllerClass;

    public static void main(String[] args) throws Exception {
        launch(new File(".").getAbsoluteFile(), args);
    }

    /**
     * Loads the shaded jar that defined this class, plus {@code home/plugins},
     * and calls {@code pdgf.Controller.main}. That call uses {@code System.exit}
     * when generation finishes. {@code pdgf.home} is the directory PDGF uses
     * for config and dicts, so the jar itself can live under {@code target/}.
     */
    public static void launch(File home, String[] args) throws Exception {
        System.setProperty("pdgf.home", home.getAbsolutePath());
        List<URL> urls = new ArrayList<URL>();
        addCodeSource(urls);
        addJars(urls, new File(home, "plugins"));
        // Skip the application loader. java -jar puts the same jar there, and
        // parent-first lookup would define PDGF on a loader that is not a URLClassLoader.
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
        controllerClass = Class.forName("pdgf.Controller", true, loader);
        Method main = controllerClass.getMethod("main", String[].class);
        main.invoke(null, new Object[] {args});
    }

    static Integer exitCode() {
        try {
            if (controllerClass == null) {
                return null;
            }
            Object instance = controllerClass.getMethod("getInstance").invoke(null);
            return (Integer) controllerClass.getMethod("getExitCode").invoke(instance);
        } catch (Throwable t) {
            return null;
        }
    }

    private static void addCodeSource(List<URL> urls) throws Exception {
        URL url = PdGfLaunch.class.getProtectionDomain().getCodeSource().getLocation();
        if (url != null) {
            urls.add(url);
        }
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
