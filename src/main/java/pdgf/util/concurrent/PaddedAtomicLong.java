package pdgf.util.concurrent;

import java.util.concurrent.atomic.AtomicLong;

public class PaddedAtomicLong extends AtomicLong {
   private long p1;
   private long p2;
   private long p3;
   private long p4;
   private long p5;
   private long p6 = 7L;

   public PaddedAtomicLong(long l) {
      super(l);
   }

   public long sumPaddingToPreventOptimisation() {
      return this.p1 + this.p2 + this.p3 + this.p4 + this.p5 + this.p6;
   }
}
