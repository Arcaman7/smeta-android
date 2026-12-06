package app.smeta.ledger;
import java.time.*;
import java.util.*;

public final class BookTest {
 static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception{
  check(Book.parse("2 500,25 ₽")==250025,"grouped amount");
  check(Book.parse("2\u00a0500,25 ₽")==250025,"non-breaking space");
  check(Book.parse("0,05")==5,"kopecks");
  for(String x:new String[]{"-500","−500","1e3","9/12","0","5000000000","1,222","2 50","1..2",""})check(Book.parse(x)==0,"rejected "+x);
  Book b=Book.fresh();
  LocalDate december=LocalDate.of(2026,12,6);
  b.list.add(new Book.Entry("one","food",false,200050,december,"",1));
  b.list.add(new Book.Entry("two","health",false,100025,december,"",2));
  b.list.add(new Book.Entry("income","salary",true,10000000,december,"",3));
  b.list.add(new Book.Entry("prev","food",false,800,december.minusMonths(1),"",4));
  YearMonth m=YearMonth.from(december);
  check(Book.sum(b.filter(m,null,null,null),false)==300075,"month expenses");
  check(Book.sum(b.filter(m,null,null,null),true)==10000000,"monthly income");
  check(Book.sum(b.filter(m.minusMonths(1),null,null,null),false)==800,"previous month");
  check(Book.percent(200050,300075).equals("66,7%"),"share");
  check(b.filter(m,null,"food",false).size()==1,"drill-down");
  b.limits.put("day",250000L);b.get("food").archived=true;
  Book restored=Book.decode(b.encode().toString());
  check(restored.list.size()==4&&restored.get("food").archived&&restored.limits.get("day")==250000L,"restore");
  try{Book.decode(b.encode().toString().replace("\"cents\":200050","\"cents\":0"));throw new AssertionError("corrupt accepted");}catch(org.json.JSONException expected){}
  System.out.println("PASS: native ledger decimal parsing, previous/selected month, categories, percentages, limits, data roundtrip and corruption handling.");
 }
}
