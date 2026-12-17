package test;

/** Compile stand-in for the optional object-size agent used by a Markov test main. */
public final class ObjectSizeAgent {
    private ObjectSizeAgent() {
    }

    public static long deepSizeOf(Object object) {
        return 0L;
    }
}
