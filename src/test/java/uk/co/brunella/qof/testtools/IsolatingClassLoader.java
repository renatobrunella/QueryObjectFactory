package uk.co.brunella.qof.testtools;

import java.io.IOException;
import java.io.InputStream;

/**
 * Simulates an application class loader: loads the nested classes of an owner class itself (child first),
 * everything else - including QOF - comes from the parent class loader.
 */
public final class IsolatingClassLoader extends ClassLoader {

    private final String prefix;

    public IsolatingClassLoader(Class<?> owner) {
        super(owner.getClassLoader());
        this.prefix = owner.getName() + "$";
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        if (!name.startsWith(prefix)) {
            return super.loadClass(name, resolve);
        }
        synchronized (getClassLoadingLock(name)) {
            Class<?> clazz = findLoadedClass(name);
            if (clazz == null) {
                try (InputStream in = getParent().getResourceAsStream(name.replace('.', '/') + ".class")) {
                    if (in == null) {
                        throw new ClassNotFoundException(name);
                    }
                    byte[] byteCode = in.readAllBytes();
                    clazz = defineClass(name, byteCode, 0, byteCode.length);
                } catch (IOException e) {
                    throw new ClassNotFoundException(name, e);
                }
            }
            if (resolve) {
                resolveClass(clazz);
            }
            return clazz;
        }
    }
}
