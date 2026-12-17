package pdgf.util.concurrent;

import java.util.Collection;
import java.util.Iterator;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import pdgf.common.NumberUtils;

public class RingBufferBlockingQueue<E> implements BlockingQueue<E> {
   private int size;
   private long sizeMask;
   private Object[] buckets;
   private WaitStrategy[] barrier;
   private Sequence putIndex;
   private Sequence takeIndex;
   private String desc;

   public RingBufferBlockingQueue(
      int capacity,
      Class<? extends WaitStrategy> waitStrat,
      Class<? extends Sequence> sequenceStrategy,
      RingBufferBlockingQueue.InitialEntryFactory<E> bucketfactory
   ) {
      if (Integer.bitCount(capacity) != 1) {
         capacity = NumberUtils.ceilingNextPowerOfTwo(capacity);
      }

      if (Integer.bitCount(capacity) != 1) {
         throw new IllegalArgumentException("capacity '" + capacity + "' must be a power of two!");
      } else if (capacity >= Integer.MAX_VALUE) {
         throw new IllegalArgumentException("capacity '" + capacity + "' must be < " + Integer.MAX_VALUE);
      } else {
         this.size = capacity;
         this.sizeMask = capacity - 1;

         try {
            this.putIndex = sequenceStrategy.newInstance();
            this.takeIndex = sequenceStrategy.newInstance();
         } catch (InstantiationException var6) {
            var6.printStackTrace();
         } catch (IllegalAccessException var7) {
            var7.printStackTrace();
         }

         this.initBuffer(this.size, waitStrat, sequenceStrategy, bucketfactory);
         this.desc = "size:" + this.size + " WaitStrat: " + waitStrat.getSimpleName() + " SequenceStrat: " + sequenceStrategy.getSimpleName();
      }
   }

   @Override
   public String toString() {
      return this.desc;
   }

   private void initBuffer(
      int size2,
      Class<? extends WaitStrategy> waitStrat,
      Class<? extends Sequence> sequenceStrategy,
      RingBufferBlockingQueue.InitialEntryFactory<E> bucketfactory
   ) {
      Object[] tmpBuckets = new Object[size2];
      WaitStrategy[] tmpWaiters = new WaitStrategy[size2];

      for (int i = 0; i < tmpBuckets.length; i++) {
         try {
            E e = bucketfactory == null ? null : bucketfactory.newEntryValue();
            tmpBuckets[i] = e;
            WaitStrategy ws = waitStrat.newInstance();
            Sequence s = sequenceStrategy.newInstance();
            s.set(i);
            ws.initialize(s, size2);
            tmpWaiters[i] = ws;
         } catch (InstantiationException var11) {
            var11.printStackTrace();
         } catch (IllegalAccessException var12) {
            var12.printStackTrace();
         }
      }

      this.buckets = tmpBuckets;
      this.barrier = tmpWaiters;
   }

   private E getBucket(int idx) {
      return (E)this.buckets[idx];
   }

   private WaitStrategy getBarrier(int idx) {
      return this.barrier[idx];
   }

   private int getBucketIndex(long seq) {
      return (int)(seq & this.sizeMask);
   }

   @Override
   public void put(E e) throws InterruptedException {
      long seq = this.putIndex.getAndIncrement();
      int ringIdx = this.getBucketIndex(seq);
      WaitStrategy waiter = this.getBarrier(ringIdx);
      waiter.waitForPut(seq);
      this.buckets[ringIdx] = e;
      waiter.notifyTakeWaiters();
   }

   @Override
   public E take() throws InterruptedException {
      long seq = this.takeIndex.getAndIncrement();
      int ringIdx = this.getBucketIndex(seq);
      WaitStrategy waiter = this.getBarrier(ringIdx);
      waiter.waitForTake(seq);
      E e = this.getBucket(ringIdx);
      waiter.notifyPutWaiters();
      return e;
   }

   @Override
   public E remove() {
      throw new UnsupportedOperationException();
   }

   @Override
   public E poll() {
      throw new UnsupportedOperationException();
   }

   @Override
   public E element() {
      throw new UnsupportedOperationException();
   }

   @Override
   public E peek() {
      throw new UnsupportedOperationException();
   }

   @Override
   public int size() {
      return this.size;
   }

   @Override
   public boolean isEmpty() {
      throw new UnsupportedOperationException();
   }

   @Override
   public Iterator<E> iterator() {
      throw new UnsupportedOperationException();
   }

   @Override
   public Object[] toArray() {
      throw new UnsupportedOperationException();
   }

   @Override
   public <T> T[] toArray(T[] a) {
      throw new UnsupportedOperationException();
   }

   @Override
   public boolean containsAll(Collection<?> c) {
      throw new UnsupportedOperationException();
   }

   @Override
   public boolean addAll(Collection<? extends E> c) {
      throw new UnsupportedOperationException();
   }

   @Override
   public boolean removeAll(Collection<?> c) {
      throw new UnsupportedOperationException();
   }

   @Override
   public boolean retainAll(Collection<?> c) {
      throw new UnsupportedOperationException();
   }

   @Override
   public void clear() {
      throw new UnsupportedOperationException();
   }

   @Override
   public boolean add(E e) {
      throw new UnsupportedOperationException();
   }

   @Override
   public boolean offer(E e) {
      throw new UnsupportedOperationException();
   }

   @Override
   public boolean offer(E e, long timeout, TimeUnit unit) throws InterruptedException {
      throw new UnsupportedOperationException();
   }

   @Override
   public E poll(long timeout, TimeUnit unit) throws InterruptedException {
      throw new UnsupportedOperationException();
   }

   @Override
   public int remainingCapacity() {
      throw new UnsupportedOperationException();
   }

   @Override
   public boolean remove(Object o) {
      throw new UnsupportedOperationException();
   }

   @Override
   public boolean contains(Object o) {
      throw new UnsupportedOperationException();
   }

   @Override
   public int drainTo(Collection<? super E> c) {
      throw new UnsupportedOperationException();
   }

   @Override
   public int drainTo(Collection<? super E> c, int maxElements) {
      throw new UnsupportedOperationException();
   }

   private static void testSinglePublisherNConsumersQueue(
      final BlockingQueue<Number> queue, final int threads, final int messagesToSend, final int workload, final int producerWorkload
   ) throws Exception {
      Thread.sleep(500L);
      System.gc();
      final CountDownLatch latch = new CountDownLatch(threads);
      new AtomicLong(0L);
      Thread[] runThreads = new Thread[threads];
      final long[] results = new long[threads];

      for (int i = 0; i < threads; i++) {
         final int idx = i;
         runThreads[i] = new Thread(new Runnable() {
            @Override
            public void run() {
               long v = 234623534523452345L;

               while (true) {
                  try {
                     Number ix = queue.take();
                     if (ix instanceof RingBufferBlockingQueue.PoisonPill) {
                        latch.countDown();
                        return;
                     }

                     v = this.doWork(v, ix.intValue());
                  } catch (InterruptedException var4) {
                     results[idx] = v;
                     return;
                  }
               }
            }

            public long doWork(long v, Integer ix) {
               for (int j = 0; j < workload; j++) {
                  v += ix.intValue();
                  v ^= v >>> 15;
                  v ^= v << 35;
                  v ^= v >>> 4;
                  v *= 4768777513237032739L;
                  v ^= v << 17;
                  v ^= v >>> 31;
                  v ^= v << 8;
               }

               return v;
            }
         }, "worker_" + i + "#wl:" + workload);
         runThreads[i].start();
      }

      Thread.sleep(500L);
      Thread producer = new Thread(new Runnable() {
         @Override
         public void run() {
            try {
               long v = 234623534523452345L;

               for (int i = 0; i < messagesToSend; i++) {
                  queue.put((int)this.doWork(v, i));
               }

               for (int i = 0; i < threads; i++) {
                  queue.put(new RingBufferBlockingQueue.PoisonPill());
               }
            } catch (InterruptedException var4) {
               var4.printStackTrace();
            }
         }

         public long doWork(long v, int i) {
            for (int j = 0; j < producerWorkload; j++) {
               v += i;
               v ^= v >>> 15;
               v ^= v << 35;
               v ^= v >>> 4;
               v *= 4768777513237032739L;
               v ^= v << 17;
               v ^= v >>> 31;
               v ^= v << 8;
            }

            return v;
         }
      }, "producer#wl:" + producerWorkload + "#" + queue.getClass().getSimpleName() + "#" + queue);
      long start = System.nanoTime();
      producer.start();
      latch.await();
      long deltaNano = System.nanoTime() - start;
      long sum = 0L;

      for (int i = 0; i < threads; i++) {
         runThreads[i].interrupt();
         runThreads[i].join();
         sum += results[i];
      }

      long opsPerSecond = 1000000000L / (deltaNano / messagesToSend);
      System.out
         .println(
            "producerWorkLoad:"
               + producerWorkload
               + "\t consumer workload: "
               + workload
               + "\t Operations/sec  = "
               + opsPerSecond
               + "\t for "
               + queue.getClass().getSimpleName()
               + " "
               + queue
               + "\t "
               + sum % 10L
         );
   }

   public static void main(String[] args) throws Exception {
      int threads = Runtime.getRuntime().availableProcessors();
      int perThreadSize = 16;

      for (int j = 0; j < 5; j++) {
         perThreadSize *= 2;
         int size = perThreadSize * threads;
         int events = size * args.length < 1 ? 10000000 : Integer.parseInt(args[0]);
         System.out.println("Threads         = " + threads);
         System.out.println("Bufs per thread = " + perThreadSize);
         System.out.println("QueueSize       = " + size);
         System.out.println("Events          = " + events);
         int[] producerWorkload = new int[]{1, 10, 100};
         int[] workload = new int[]{10, 100, 1000, 10000};

         for (int i = 0; i < workload.length; i++) {
            for (int k = 0; k < producerWorkload.length; k++) {
               BlockingQueue[] queues = new BlockingQueue[]{
                  new RingBufferBlockingQueue(size, WaitStrategy.LockingWaitStrategy.class, Sequence.AtomicLongSequence.class, null),
                  new RingBufferBlockingQueue(size, WaitStrategy.ParkWaitStrategy.class, Sequence.AtomicLongSequence.class, null),
                  new RingBufferBlockingQueue(size, WaitStrategy.SleepingWaitStrategy.class, Sequence.AtomicLongSequence.class, null),
                  new RingBufferBlockingQueue(size, WaitStrategy.YieldingWaitStrategy.class, Sequence.AtomicLongSequence.class, null),
                  new ArrayBlockingQueue(size),
                  new LinkedBlockingQueue(size),
                  new BoundedConcurrentLinkedQueue(size, new WaitStrategy.YieldingWaitStrategy()),
                  new BoundedConcurrentLinkedQueue(size, new WaitStrategy.SleepingWaitStrategy()),
                  new BoundedConcurrentLinkedQueue(size, new WaitStrategy.ParkWaitStrategy())
               };

               for (int l = 0; l < queues.length; l++) {
                  testSinglePublisherNConsumersQueue(queues[l], threads, events, workload[i], producerWorkload[k]);
               }
            }
         }
      }
   }

   public interface InitialEntryFactory<E> {
      E newEntryValue();
   }

   static class PoisonPill extends Number {
      @Override
      public int intValue() {
         return 0;
      }

      @Override
      public long longValue() {
         return 0L;
      }

      @Override
      public float floatValue() {
         return 0.0F;
      }

      @Override
      public double doubleValue() {
         return 0.0;
      }
   }
}
