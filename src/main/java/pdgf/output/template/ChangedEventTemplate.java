package pdgf.output.template;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.output.StatisticsOutput;

public interface ChangedEventTemplate {
   void changedEvent(int var1, int var2, Table var3, Project var4, AtomicLong[] var5, ConcurrentHashMap var6, StatisticsOutput var7);
}
