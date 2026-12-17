package pdgf.util.math;

import java.util.concurrent.atomic.AtomicLong;

public class GrowingCrossProductValidateWraper extends GrowingCrossProduct {
   private GrowingCrossProduct gcp_a;
   private GrowingCrossProduct gcp_b;
   AtomicLong validGetGeneration = new AtomicLong();

   GrowingCrossProductValidateWraper(GrowingCrossProduct a, GrowingCrossProduct b) {
      super(0L, 0L, 0L, 0L, 0L);
      this.gcp_a = a;
      this.gcp_b = b;
      System.out.println("GrowingCrossProductValidateWraper " + a.getClass().getName() + " <-->" + b.getClass().getName() + " active!");
   }

   @Override
   public GrowingCrossProduct.Pair getPair(long id) {
      GrowingCrossProduct.Pair a = null;

      try {
         long gen = this.getGeneration(id);
         a = this.gcp_a.getPair(id);
         GrowingCrossProduct.Pair b = this.gcp_b.getPair(id);
         if (!a.equals(b)) {
            this.validateError("getPair", a, b);
         }

         return a;
      } catch (Exception var7) {
         throw new RuntimeException("Validation wrapper\nLong:\n================\n" + this.gcp_a + "\nBig:\n================\n" + this.gcp_b, var7);
      }
   }

   private void validateError(String name, Object a, Object b) {
      throw new Error(
         "Validation miss match in: "
            + name
            + " \n"
            + this.gcp_a.getClass().getName()
            + " value: "
            + a
            + "\n"
            + this.gcp_b.getClass().getName()
            + " value: "
            + b
            + "\n\nParameters:\nLong:\n================"
            + this.gcp_a
            + "\nBig:\n================"
            + this.gcp_b
      );
   }

   @Override
   public long getGeneration(long id) {
      long a;
      try {
         a = this.gcp_a.getGeneration(id);
         long b = this.gcp_b.getGeneration(id);
         if (a != b) {
            this.validateError("getGeneration (valid since now:" + this.validGetGeneration.get() + ")", a, b);
         }
      } catch (Exception var7) {
         throw new RuntimeException(
            "(valid since now:"
               + this.validGetGeneration.get()
               + ")Validation wrapper\nLong:\n================"
               + this.gcp_a
               + "\nBig:\n================"
               + this.gcp_b,
            var7
         );
      }

      this.validGetGeneration.incrementAndGet();
      return a;
   }

   @Override
   public long getLeftSize(long generation) {
      try {
         long a = this.gcp_a.getLeftSize(generation);
         long b = this.gcp_b.getLeftSize(generation);
         if (a != b) {
            this.validateError("getLeftSize", a, b);
         }

         return a;
      } catch (Exception var7) {
         throw new RuntimeException("Validation wrapper\nLong:\n================\n" + this.gcp_a + "\nBig:\n================\n" + this.gcp_b, var7);
      }
   }

   @Override
   public long getRightSize(long generation) {
      try {
         long a = this.gcp_a.getRightSize(generation);
         long b = this.gcp_b.getRightSize(generation);
         if (a != b) {
            this.validateError("getRightSize", a, b);
         }

         return a;
      } catch (Exception var7) {
         throw new RuntimeException("Validation wrapper\nLong:\n================\n" + this.gcp_a + "\nBig:\n================\n" + this.gcp_b, var7);
      }
   }

   @Override
   public long getTotalSize(long generation) {
      try {
         long a = this.gcp_a.getTotalSize(generation);
         long b = this.gcp_b.getTotalSize(generation);
         if (a != b) {
            this.validateError("getTotalSize", a, b);
         }

         return a;
      } catch (Exception var7) {
         throw new RuntimeException("Validation wrapper\nLong:\n================\n" + this.gcp_a + "\nBig:\n================\n" + this.gcp_b, var7);
      }
   }
}
