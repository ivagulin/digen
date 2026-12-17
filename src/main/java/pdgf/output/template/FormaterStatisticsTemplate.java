package pdgf.output.template;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import pdgf.core.dbSchema.Project;
import pdgf.output.StatisticsOutput;

public interface FormaterStatisticsTemplate {
   StringBuilder format(int var1, int var2, Project var3, AtomicLong[] var4, ConcurrentHashMap<Object, Object> var5, StatisticsOutput var6, char var7) throws Exception;
}
