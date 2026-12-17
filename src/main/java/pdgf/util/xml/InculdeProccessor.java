package pdgf.util.xml;

import java.util.Scanner;

public class InculdeProccessor {
   public static void main(String[] args) {
      new InculdeProccessor().proccess("<foo>\n<bar>/<include href=\"config/tpc-di-Audit/StatusType-Audit.xml\"/></foo>");
   }

   private void proccess(String source) {
      Scanner s = new Scanner(source);

      while (s.hasNext("<include")) {
         String foo = s.next("<include");
         System.out.println(foo);
      }
   }
}
