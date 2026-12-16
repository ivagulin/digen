import javassist.ClassPool;
import javassist.CtClass;
import javassist.CtMethod;

/** Encode a sorted bucket only while its lock is held, so the writer cannot observe a flip. */
public class PatchReleaseLock {
    public static void main(String[] args) throws Exception {
        ClassPool pool = ClassPool.getDefault();
        pool.insertClassPath(args[0]);
        CtClass cc = pool.get("pdgf.util.caching.LockingEncodingAppendableCacheImpl");
        CtMethod m = cc.getDeclaredMethod("release");
        m.setBody(
                "{ this.lock.lock();"
                        + " try {"
                        + "  this.encodeToByteBuffer();"
                        + "  if (!this.open) {"
                        + "    throw new IllegalAccessError(\"Buffer closed! Acquire not allowed. \" + pdgf.util.StaticHelper.toString_(this));"
                        + "  }"
                        + "  this.currentID = this.nextExpectedID;"
                        + "  this.nextExpectedID += this.ID_incr_step;"
                        + "  this.isFull = true;"
                        + "  this.notEmpty.signalAll();"
                        + " } finally { this.lock.unlock(); } }");
        cc.writeFile(args[1]);
    }
}
