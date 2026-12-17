package pdgf.output.template;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dbSchema.Project;

public interface CounterStatisticsTemplate {
   void updateStatistics(long var1, Project var3, RowDataDTO var4, AtomicLong[] var5, ConcurrentHashMap<Object, Object> var6);
}
