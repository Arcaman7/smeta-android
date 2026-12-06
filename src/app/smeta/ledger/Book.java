package app.smeta.ledger;
import org.json.*;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
import java.text.NumberFormat;

final class Book {
 static final Locale RU=new Locale("ru","RU");
 static final class Cat {String key,label; boolean income,archived;int color;
  Cat(String k,String l,boolean i,int c){key=k;label=l;income=i;color=c;} }
 static final class Entry {String id,cat,note; LocalDate date; boolean income; long cents,at;
  Entry(String i,String k,boolean b,long x,LocalDate d,String n,long t){id=i;cat=k;income=b;cents=x;date=d;note=n;at=t;}}
 final ArrayList<Cat> cats=new ArrayList<>(); final ArrayList<Entry> list=new ArrayList<>();
 final LinkedHashMap<String,Long> limits=new LinkedHashMap<>();
 static Book fresh() {
  Book b=new Book();
  String[] keys={"food","cafe","transport","home","health","fun","shops","other","salary","extra","gift","other-in"};
  String[] labels={"Продукты","Кафе","Проезд","Жильё","Здоровье","Досуг","Покупки","Другое","Зарплата","Подработка","Подарок","Другой доход"};
  int[] colors={0xfff0ccbc,0xffeee0c2,0xffcfdee8,0xffd8e5ce,0xfff2d4d9,0xffe6d9eb,0xffefdcd1,0xffe2ded1};
  for(int j=0;j<keys.length;j++)b.cats.add(new Cat(keys[j],labels[j],j>=8,colors[j%colors.length]));
  return b;
 }
 static long parse(String raw){
  String t=raw.trim().replaceAll("(?:[\\u0020\\u00a0\\u202f]*₽)$","").replace(',', '.');
  if(t.matches("\\d{1,9}(?:\\.\\d{1,2})?")||t.matches("\\d{1,9}[.]")){}
  else if(t.matches("\\d{1,3}(?:[ \\u00a0\\u202f]\\d{3}){1,2}(?:\\.\\d{1,2})?"))
    t=t.replaceAll("[ \\u00a0\\u202f]","");
  else return 0;
  try {return new BigDecimal(t).movePointRight(2).longValueExact();}catch(RuntimeException e){return 0;}
 }
 static String money(long c){NumberFormat n=NumberFormat.getNumberInstance(RU);n.setMaximumFractionDigits(2);return n.format(BigDecimal.valueOf(c,2))+" ₽";}
 static String raw(long c){return BigDecimal.valueOf(c,2).stripTrailingZeros().toPlainString().replace('.',',');}
 static String percent(long part,long total){NumberFormat n=NumberFormat.getNumberInstance(RU);n.setMaximumFractionDigits(1);return n.format(total==0?0:100d*part/total)+"%";}
 Cat get(String k){for(Cat c:cats)if(c.key.equals(k))return c;return null;}
 List<Entry> filter(YearMonth m,LocalDate d,String cat,Boolean in){
  ArrayList<Entry> ans=new ArrayList<>();
  for(Entry e:list)if((m==null||YearMonth.from(e.date).equals(m))&&(d==null||e.date.equals(d))&&(cat==null||cat.equals(e.cat))&&(in==null||in==e.income))ans.add(e);
  ans.sort((a,b)->{int v=b.date.compareTo(a.date);return v==0?Long.compare(b.at,a.at):v;});return ans;
 }
 static long sum(List<Entry> rows,boolean in){long n=0;for(Entry e:rows)if(e.income==in)n+=e.cents;return n;}
 JSONObject encode() throws JSONException{
  JSONObject o=new JSONObject();JSONArray c=new JSONArray(),n=new JSONArray();
  for(Cat x:cats)c.put(new JSONObject().put("key",x.key).put("name",x.label).put("in",x.income).put("archived",x.archived).put("color",x.color));
  for(Entry x:list)n.put(new JSONObject().put("id",x.id).put("cat",x.cat).put("note",x.note).put("in",x.income).put("cents",x.cents).put("at",x.at).put("day",x.date.toString()));
  return o.put("version",1).put("cats",c).put("items",n).put("limits",new JSONObject(limits));
 }
 static Book decode(String raw) throws JSONException{
  if(raw==null)return fresh();
  Book b=new Book();JSONObject o=new JSONObject(raw);if(o.getInt("version")!=1)throw new JSONException("schema");
  JSONArray c=o.getJSONArray("cats"),n=o.getJSONArray("items");
  for(int j=0;j<c.length();j++){JSONObject x=c.getJSONObject(j);Cat e=new Cat(x.getString("key"),x.getString("name"),x.getBoolean("in"),x.getInt("color"));e.archived=x.getBoolean("archived");b.cats.add(e);}
  for(int j=0;j<n.length();j++){JSONObject x=n.getJSONObject(j);long cents=x.getLong("cents");String k=x.getString("cat");boolean in=x.getBoolean("in");
    if(cents<=0||cents>99999999999L||b.get(k)==null||b.get(k).income!=in)throw new JSONException("invalid entry");
    b.list.add(new Entry(x.getString("id"),k,in,cents,LocalDate.parse(x.getString("day")),x.getString("note"),x.getLong("at")));}
  JSONObject l=o.getJSONObject("limits");Iterator<String> ks=l.keys();while(ks.hasNext()){String k=ks.next();long v=l.getLong(k);if(v<=0||v>99999999999L)throw new JSONException("invalid limit");b.limits.put(k,v);}
  return b;
 }
}
