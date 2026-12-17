package sun.misc;

/**
 * Compile-time stand-in. {@code --release 8} on a current JDK does not expose
 * {@code sun.misc.Unsafe}. The built jar does not contain this class; the JDK supplies it at runtime.
 */
public class Unsafe {
    public static final Unsafe theUnsafe = null;

    public long getLongVolatile(Object object, long offset) {
        return 0L;
    }

    public void putOrderedLong(Object object, long offset, long value) {
    }

    public boolean compareAndSwapLong(Object object, long offset, long expected, long value) {
        return false;
    }

    public int arrayBaseOffset(Class<?> arrayClass) {
        return 0;
    }

    public int arrayIndexScale(Class<?> arrayClass) {
        return 0;
    }
}
