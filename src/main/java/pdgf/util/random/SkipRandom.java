package pdgf.util.random;

public interface SkipRandom {
   void setSeed(long var1);

   void skip();

   void autoSkip(boolean var1);

   void setAutoSkipStep(long var1);

   void skip(long var1);

   boolean nextBoolean(long var1);

   int nextInt(int var1, long var2);

   int nextIntSkip(long var1);

   float nextFloat(long var1);

   double nextDouble(long var1);

   long nextLong(long var1);
}
