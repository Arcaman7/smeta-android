package app.smeta.ledger;
import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.DashPathEffect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.text.InputType;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class Main extends Activity {
 static final int PAPER=0xfff9f5ee, INK=0xff191514, MUTE=0xff665951, RED=0xffa43b28, SOFT=0xffefe7dc, GREEN=0xff32614b;
 static final String[] TABS={"Сегодня","Операции","Отчёт","Лимиты"};
 Book book; boolean corrupt=false,income=false,dayReport=false,drilled=false,details=false;
 String digits="",cat=null,note="",historyCat=null,notice="";
 Boolean historyType=null; LocalDate today,draftDay,historyDay; YearMonth reportMonth,historyMonth;
 int page=0; Book.Entry undo; Handler handler=new Handler(Looper.getMainLooper());
 LinearLayout root, body, dock;
 DateTimeFormatter md=DateTimeFormatter.ofPattern("LLLL yyyy",Book.RU), dd=DateTimeFormatter.ofPattern("d MMMM",Book.RU);
 @Override public void onCreate(Bundle b){
  super.onCreate(b);today=LocalDate.now();draftDay=today;reportMonth=historyMonth=YearMonth.from(today);
  try{book=Book.decode(getPreferences(0).getString("book",null));}
  catch(Exception e){book=Book.fresh();corrupt=true;notice="Не удалось прочитать записи. Данные не перезаписаны.";}
  if(b!=null){page=b.getInt("p");digits=b.getString("digits","");cat=b.getString("cat");income=b.getBoolean("in");note=b.getString("note","");try{draftDay=LocalDate.parse(b.getString("date"));reportMonth=YearMonth.parse(b.getString("report"));}catch(Exception ignored){}}
  getWindow().setStatusBarColor(PAPER);getWindow().setNavigationBarColor(PAPER);getWindow().getDecorView().setSystemUiVisibility(8192|16);
  draw();
 }
 @Override public void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("p",page);b.putString("digits",digits);b.putString("cat",cat);b.putString("note",note);b.putBoolean("in",income);b.putString("date",draftDay.toString());b.putString("report",reportMonth.toString());}
 @Override public void onResume(){super.onResume();LocalDate d=LocalDate.now();if(today!=null&&!today.equals(d)){if(draftDay.equals(today))draftDay=d;if(reportMonth.equals(YearMonth.from(today)))reportMonth=YearMonth.from(d);if(historyMonth.equals(YearMonth.from(today)))historyMonth=YearMonth.from(d);today=d;draw();}}
 @Override public void onBackPressed(){if(page==1&&drilled){page=2;drilled=false;draw();}else if(page!=0){page=0;draw();}else if(details){details=false;draw();}else super.onBackPressed();}
 int d(float n){return Math.round(getResources().getDisplayMetrics().density*n);}
 GradientDrawable bg(int c){GradientDrawable b=new GradientDrawable();b.setColor(c);b.setCornerRadius(d(11));return b;}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 void add(LinearLayout x,View child){x.addView(child,new LinearLayout.LayoutParams(-1,-2));}
 void weight(LinearLayout x,View child){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(d(2),d(2),d(2),d(2));x.addView(child,lp);}
 TextView label(String t,float fs,int color,boolean bold){TextView v=new TextView(this);v.setText(t);v.setTextSize(fs);v.setTextColor(color);v.setPadding(d(1),d(3),d(1),d(3));if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;}
 void title(String s){TextView v=label(s,34,INK,true);v.setTypeface(Typeface.SERIF,Typeface.BOLD);add(body,v);}
 void head(String t){TextView v=label(t,19,INK,true);v.setPadding(d(1),d(12),d(1),d(5));add(body,v);}
 void p(String s){add(body,label(s,15,MUTE,false));}
 Button button(String text,int c,int fg,Runnable r){
  Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextColor(fg);b.setTextSize(15);b.setMinHeight(d(48));b.setMinimumHeight(d(48));b.setPadding(d(7),d(3),d(7),d(3));b.setBackground(bg(c));b.setOnClickListener(v->r.run());return b;
 }
 void spacer(int h){View v=new View(this);body.addView(v,new LinearLayout.LayoutParams(1,d(h)));}
 boolean write(){
  if(!corrupt)try{if(getPreferences(0).edit().putString("book",book.encode().toString()).commit())return true;}catch(Exception ignored){}
  Toast.makeText(this,"Не удалось сохранить запись",Toast.LENGTH_LONG).show();return false;
 }
 void draw(){
  root=col();root.setBackgroundColor(PAPER);
  if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());v.setPadding(a.left,a.top,a.right,a.bottom);return WindowInsets.CONSUMED;});
  setContentView(root);root.requestApplyInsets();
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);body=col();body.setPadding(d(16),d(12),d(16),d(8));scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  if(page==0)home();else if(page==1)operations();else if(page==2)report();else limits();
  dock=col();dock.setPadding(d(16),d(3),d(16),d(5));
  if(page==0){
   if(!notice.isEmpty())add(dock,label(notice,14,notice.startsWith("Записано")?GREEN:RED,false));
   if(undo!=null)add(dock,button("Отменить запись",SOFT,INK,()->undo()));
   add(dock,button(income?"Записать доход":"Записать расход",RED,Color.WHITE,()->save()));
   add(root,dock);
  }
  LinearLayout nav=row();nav.setPadding(d(4),d(2),d(4),d(3));
  for(int j=0;j<4;j++){final int k=j;Button b=button(TABS[j],page==j?0xfff0e2d5:PAPER,page==j?RED:INK,()->{page=k;drilled=false;draw();});b.setTextSize(12);b.setSelected(page==j);weight(nav,b);}
  add(root,nav);
 }
 void home(){
  title("Смета");
  long spent=Book.sum(book.filter(null,today,null,false),false);Long limit=book.limits.get("day");
  p(limit==null?"Сегодня потрачено "+Book.money(spent):limitText(limit,spent)+" сегодня");
  LinearLayout seg=row();weight(seg,button("Расход",income?SOFT:RED,income?INK:Color.WHITE,()->{if(income){income=false;cat=null;notice="";draw();}}));
  weight(seg,button("Доход",income?RED:SOFT,income?Color.WHITE:INK,()->{if(!income){income=true;cat=null;notice="";draw();}}));add(body,seg);
  TextView amount=label((digits.isEmpty()?"0":digits)+" ₽",digits.length()>9?37:53,INK,true);amount.setTypeface(Typeface.SERIF,Typeface.BOLD);amount.setGravity(Gravity.CENTER);amount.setContentDescription("Сумма "+amount.getText());add(body,amount);
  ArrayList<Book.Cat> quick=new ArrayList<>();
  for(Book.Cat c:book.cats)if(c.income==income&&!c.archived&&quick.size()<5)quick.add(c);
  Book.Cat selected=cat==null?null:book.get(cat);
  if(selected!=null&&!quick.contains(selected)&&!selected.archived){if(quick.size()==5)quick.set(4,selected);else quick.add(selected);}
  LinearLayout group=row();int j=0;
  for(Book.Cat c:quick){weight(group,button((c.key.equals(cat)?"✓ ":"")+c.label,c.key.equals(cat)?0xfff4d0c4:c.color,INK,()->{cat=c.key;notice="";draw();}));if(++j%3==0){add(body,group);group=row();}}
  weight(group,button("Ещё",SOFT,INK,()->chooseQuick()));if(j%3!=2){for(int k=(j%3)+1;k<3;k++)weight(group,new View(this));}add(body,group);
  String[] keys={"1","2","3","4","5","6","7","8","9",",","0","⌫"};
  for(int k=0;k<4;k++){LinearLayout keysRow=row();for(int n=0;n<3;n++){final String s=keys[k*3+n];Button key=button(s,SOFT,INK,()->{if(enter(s)){amount.setText((digits.isEmpty()?"0":digits)+" ₽");amount.setTextSize(digits.length()>9?37:53);amount.setContentDescription("Сумма "+amount.getText());}});key.setTextSize(21);if(s.equals("⌫"))key.setContentDescription("Удалить последнюю цифру");weight(keysRow,key);}add(body,keysRow);}
  add(body,button(details?"Скрыть дату и заметку":"Дата и заметка",PAPER,MUTE,()->{details=!details;draw();}));
  if(details){add(body,button(dd.format(draftDay),SOFT,INK,()->pickDate(draftDay,x->{draftDay=x;draw();})));add(body,button(note.isEmpty()?"Добавить заметку":note,SOFT,INK,()->editText("Заметка",note,false,x->{note=x;draw();})));}
 }
 boolean enter(String key){
  notice="";
  if(key.equals("⌫")){if(!digits.isEmpty())digits=digits.substring(0,digits.length()-1);return true;}
  if(key.equals(",")){if(!digits.contains(","))digits=(digits.isEmpty()?"0":digits)+",";return true;}
  int comma=digits.indexOf(',');if(comma<0&&digits.length()<9||comma>=0&&digits.length()-comma<3)digits=digits.equals("0")?key:digits+key;return true;
 }
 void chooseQuick(){
  ArrayList<Book.Cat> cs=new ArrayList<>();for(Book.Cat c:book.cats)if(c.income==income&&!c.archived)cs.add(c);
  ArrayList<String> l=new ArrayList<>();for(Book.Cat c:cs)l.add(c.label);l.add("+ Новая категория");
  new AlertDialog.Builder(this).setTitle("Категории").setItems(l.toArray(new String[0]),(d,n)->{if(n==cs.size())editCategory(null,income,true);else{cat=cs.get(n).key;notice="";draw();}}).show();
 }
 void save(){
  long money=Book.parse(digits);Book.Cat c=cat==null?null:book.get(cat);
  if(money==0||c==null||c.archived||c.income!=income){notice=money==0?"Введите положительную сумму.":"Выберите категорию.";draw();return;}
  Book.Entry e=new Book.Entry(UUID.randomUUID().toString(),cat,income,money,draftDay,note,System.currentTimeMillis());
  book.list.add(e);if(!write()){book.list.remove(e);return;}
  undo=e;notice="Записано "+Book.money(money);digits="";cat=null;note="";draftDay=today;details=false;draw();
  handler.postDelayed(()->{if(undo==e){undo=null;notice="";if(page==0)draw();}},7000);
 }
 void undo(){Book.Entry e=undo;if(e==null)return;if(book.list.remove(e)){if(!write()){book.list.add(e);return;}}undo=null;notice="Запись отменена";draw();}
 String period(YearMonth m){String t=md.format(m.atDay(1));return t.substring(0,1).toUpperCase(Book.RU)+t.substring(1);}
 void months(final boolean report){
  YearMonth m=report?reportMonth:historyMonth;
  LinearLayout line=row();weight(line,button("‹",SOFT,INK,()->{if(m.getYear()<=1900&&m.getMonthValue()==1)return;if(report)reportMonth=m.minusMonths(1);else{historyMonth=m.minusMonths(1);historyDay=null;}draw();}));
  TextView month=label(period(m),17,INK,true);month.setGravity(Gravity.CENTER);line.addView(month,new LinearLayout.LayoutParams(0,-2,3));
  Button next=button("›",SOFT,INK,()->{if(report)reportMonth=m.plusMonths(1);else{historyMonth=m.plusMonths(1);historyDay=null;}draw();});next.setEnabled(m.isBefore(YearMonth.from(today)));weight(line,next);add(body,line);
 }
 void report(){
  title("Отчёт");
  LinearLayout seg=row();weight(seg,button("Месяц",dayReport?SOFT:RED,dayReport?INK:Color.WHITE,()->{dayReport=false;draw();}));weight(seg,button("Сегодня",dayReport?RED:SOFT,dayReport?Color.WHITE:INK,()->{dayReport=true;draw();}));add(body,seg);
  if(!dayReport)months(true);else p(dd.format(today));
  java.util.List<Book.Entry> rows=book.filter(dayReport?null:reportMonth,dayReport?today:null,null,null);
  long out=Book.sum(rows,false), in=Book.sum(rows,true);
  p(dayReport?"Расходы сегодня":"Расходы за месяц");TextView total=label(Book.money(out),39,INK,true);total.setTypeface(Typeface.SERIF,Typeface.BOLD);add(body,total);
  p("Доходы "+Book.money(in));p("Доходы минус расходы: "+Book.money(in-out));
  head("На что ушли деньги");
  HashMap<String,Long> sums=new HashMap<>();
  for(Book.Entry e:rows)if(!e.income)sums.put(e.cat,sums.getOrDefault(e.cat,0L)+e.cents);
  ArrayList<String> keys=new ArrayList<>(sums.keySet());keys.sort((a,b)->{int c=Long.compare(sums.get(b),sums.get(a));return c!=0?c:a.compareTo(b);});
  if(keys.isEmpty()){p("За этот период пока нет расходов.");return;}
  for(String k:keys){Book.Cat c=book.get(k);long amount=sums.get(k);String pct=Book.percent(amount,out);
   Button b=button(c.label+"  "+Book.money(amount)+" · "+pct+" от расходов",c.color,INK,()->{historyMonth=dayReport?YearMonth.from(today):reportMonth;historyDay=dayReport?today:null;historyCat=k;historyType=false;page=1;drilled=true;draw();});
   add(body,b);ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(1000);progress.setProgress((int)(amount*1000d/out));progress.setProgressTintList(android.content.res.ColorStateList.valueOf(RED));add(body,progress);spacer(3);
  }
  p("Больше всего ушло на «"+book.get(keys.get(0)).label+"»: "+Book.percent(sums.get(keys.get(0)),out)+".");
  if(!dayReport) trend(rows,out);
 }
 void trend(java.util.List<Book.Entry> rows,long out){
  head("Темп трат");
  final int days=reportMonth.lengthOfMonth();
  final int visible=reportMonth.equals(YearMonth.from(today))?today.getDayOfMonth():days;
  final long[] p=new long[days+1];for(Book.Entry e:rows)if(!e.income)p[e.date.getDayOfMonth()]+=e.cents;
  for(int j=1;j<=days;j++)p[j]+=p[j-1];
  final Long cap=book.limits.get("month");final long max=Math.max(out,cap==null?0:cap);
  View chart=new View(this){
   final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
   @Override public void onDraw(Canvas c){
    super.onDraw(c);float l=d(6),r=getWidth()-d(6),t=d(5),b=getHeight()-d(7);float w=r-l,h=b-t;
    paint.setColor(SOFT);paint.setStrokeWidth(d(1));for(int j=0;j<=4;j++)c.drawLine(l,t+h*j/4,r,t+h*j/4,paint);
    if(cap!=null){paint.setColor(MUTE);paint.setPathEffect(new DashPathEffect(new float[]{d(5),d(4)},0));c.drawLine(l,b,r,b-h*cap/max,paint);paint.setPathEffect(null);}
    paint.setColor(RED);paint.setStrokeWidth(d(2.5f));for(int j=1;j<=visible;j++)c.drawLine(l+w*(j-1)/days,b-h*p[j-1]/max,l+w*j/days,b-h*p[j]/max,paint);
   }
  };
  chart.setContentDescription("Фактические расходы нарастающим итогом: "+Book.money(out));
  body.addView(chart,new LinearLayout.LayoutParams(-1,d(105)));
  p(cap==null?"Фактические траты нарастающим итогом":"Красная линия — фактические траты. Пунктир — темп текущего месячного лимита.");
 }
 void operations(){
  title("Операции");months(false);
  if(drilled)add(body,button("← Вернуться к отчёту",SOFT,INK,()->{page=2;drilled=false;draw();}));
  if(historyDay!=null)p(dd.format(historyDay));
  String f=historyType==null?"Все операции":historyType?"Доходы":"Расходы";
  if(historyCat!=null&&book.get(historyCat)!=null)f+=" · "+book.get(historyCat).label;
  add(body,button(f+" · фильтр",SOFT,INK,()->filters()));
  java.util.List<Book.Entry> rows=book.filter(historyMonth,historyDay,historyCat,historyType);
  if(rows.isEmpty()){p("Нет операций с этими фильтрами.");return;}
  LocalDate prev=null;
  for(Book.Entry e:rows){
   if(!e.date.equals(prev)){prev=e.date;head(dd.format(e.date));}
   Book.Cat c=book.get(e.cat);
   add(body,button((e.income?"+":"−")+Book.money(e.cents)+" · "+c.label+(e.note.isEmpty()?"":"\n"+e.note),PAPER,e.income?GREEN:INK,()->editEntry(e)));
  }
 }
 void filters(){String[] names={"Все операции","Расходы","Доходы","Выбрать категорию","Весь месяц"};
  new AlertDialog.Builder(this).setTitle("Фильтры").setItems(names,(di,n)->{
   if(n==3){ArrayList<String> cs=new ArrayList<>();for(Book.Cat c:book.cats)cs.add(c.label);
    new AlertDialog.Builder(this).setTitle("Категория").setItems(cs.toArray(new String[0]),(x,i)->{Book.Cat c=book.cats.get(i);historyCat=c.key;historyType=c.income;draw();}).show();}
   else {if(n==4)historyDay=null;else {historyType=n==0?null:n==2;historyCat=null;}draw();}
  }).show();
 }
 interface Filtered {void on(String v);} interface SelectedDate {void on(LocalDate v);}
 void editText(String title,String value,boolean amount,Filtered event){
  EditText field=new EditText(this);field.setSingleLine(true);field.setInputType(amount?InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS:InputType.TYPE_CLASS_TEXT);field.setText(value);field.setSelection(value.length());
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle(title).setView(field).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",null).create();
  dialog.setOnShowListener(x->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(y->{String typed=field.getText().toString().trim();if(amount&&Book.parse(typed)==0){field.setError("Проверьте сумму");return;}event.on(typed);dialog.dismiss();}));dialog.show();
 }
 void pickDate(LocalDate d0,SelectedDate cb){DatePickerDialog picker=new DatePickerDialog(this,(x,y,m,d)->cb.on(LocalDate.of(y,m+1,d)),d0.getYear(),d0.getMonthValue()-1,d0.getDayOfMonth());picker.getDatePicker().setMaxDate(System.currentTimeMillis());picker.show();}
 void editEntry(Book.Entry e){String[] choices={"Сумма","Категория","Дата","Заметка","Удалить"};
  new AlertDialog.Builder(this).setTitle("Изменить операцию").setItems(choices,(x,k)->{
   if(k==0)editText("Сумма, ₽",Book.raw(e.cents),true,n->{long old=e.cents;e.cents=Book.parse(n);if(!write())e.cents=old;draw();});
   if(k==1){ArrayList<Book.Cat> a=new ArrayList<>();ArrayList<String> names=new ArrayList<>();for(Book.Cat c:book.cats)if(c.income==e.income&&!c.archived){a.add(c);names.add(c.label);}
    new AlertDialog.Builder(this).setTitle("Категория").setItems(names.toArray(new String[0]),(di,n)->{String old=e.cat;e.cat=a.get(n).key;if(!write())e.cat=old;draw();}).show();}
   if(k==2)pickDate(e.date,n->{LocalDate old=e.date;e.date=n;if(!write())e.date=old;draw();});
   if(k==3)editText("Заметка",e.note,false,n->{String old=e.note;e.note=n.length()>160?n.substring(0,160):n;if(!write())e.note=old;draw();});
   if(k==4)new AlertDialog.Builder(this).setTitle("Удалить операцию?").setNegativeButton("Отмена",null).setPositiveButton("Удалить",(di,n)->{int old=book.list.indexOf(e);if(old>=0){book.list.remove(old);if(!write())book.list.add(old,e);else if(undo==e)undo=null;}draw();}).show();
  }).show();
 }
 String limitText(long target,long spent){long x=target-spent;if(x<0)return "Превышено на "+Book.money(-x);if(x==0)return "Лимит исчерпан";return "Осталось "+Book.money(x);}
 void limitRow(String key,String text,long spent){Long max=book.limits.get(key);
  add(body,button(text+" · "+(max==null?"Задать":Book.money(max)),SOFT,INK,()->editLimit(key,text)));
  if(max!=null){ProgressBar b=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);b.setMax(1000);b.setProgress((int)Math.min(1000,spent*1000d/max));b.setProgressTintList(android.content.res.ColorStateList.valueOf(spent>=max?RED:GREEN));add(body,b);}
  p("Потрачено "+Book.money(spent)+(max==null?"":". "+limitText(max,spent)+(spent<max&&spent/(double)max>=.8?" · Близко к лимиту":"")));spacer(6);
 }
 void limits(){
  title("Лимиты");p("Они не блокируют запись расходов.");head("Общие");
  limitRow("day","На день",Book.sum(book.filter(null,today,null,false),false));YearMonth m=YearMonth.from(today);
  limitRow("month","На месяц",Book.sum(book.filter(m,null,null,false),false));head("Категории · месяц");
  for(Book.Cat c:book.cats)if(!c.income&&(!c.archived||book.limits.containsKey(c.key)))limitRow(c.key,c.label,Book.sum(book.filter(m,null,c.key,false),false));
  add(body,button("Управление категориями",SOFT,INK,()->categories()));
  p("Данные на устройстве. Удаление приложения может стереть записи.");
 }
 void editLimit(String key,String title){
  Long max=book.limits.get(key);
  if(max==null){inputLimit(key,title,null);return;}
  new AlertDialog.Builder(this).setTitle(title).setItems(new String[]{"Изменить","Отключить"},(x,n)->{if(n==0)inputLimit(key,title,max);else{book.limits.remove(key);if(!write())book.limits.put(key,max);draw();}}).show();
 }
 void inputLimit(String key,String title,Long prev){editText(title+" · лимит в ₽",prev==null?"":Book.raw(prev),true,x->{book.limits.put(key,Book.parse(x));if(!write()){if(prev==null)book.limits.remove(key);else book.limits.put(key,prev);}draw();});}
 void categories(){
  ArrayList<String> names=new ArrayList<>();for(Book.Cat c:book.cats)names.add(c.label+(c.income?" · доход":" · расход")+(c.archived?" · архив":""));names.add("+ Категория расходов");names.add("+ Категория доходов");
  new AlertDialog.Builder(this).setTitle("Категории").setItems(names.toArray(new String[0]),(x,j)->{if(j>=book.cats.size()){editCategory(null,j==book.cats.size()+1,false);return;}Book.Cat c=book.cats.get(j);new AlertDialog.Builder(this).setTitle(c.label).setItems(new String[]{"Переименовать",c.archived?"Вернуть из архива":"В архив"},(d,n)->{if(n==0)editCategory(c,c.income,false);else{c.archived=!c.archived;if(!write())c.archived=!c.archived;if(c.archived&&c.key.equals(cat))cat=null;draw();}}).show();}).show();
 }
 void editCategory(Book.Cat old,boolean in,boolean quick){editText("Название категории",old==null?"":old.label,false,n->{
  if(n.isEmpty()||n.length()>32){Toast.makeText(this,"Название должно содержать 1–32 символа",Toast.LENGTH_LONG).show();return;}
  for(Book.Cat c:book.cats)if(c!=old&&c.income==in&&c.label.equalsIgnoreCase(n)){Toast.makeText(this,"Категория с таким названием уже есть",Toast.LENGTH_LONG).show();return;}
  if(old!=null){String prev=old.label;old.label=n;if(!write())old.label=prev;}
  else {Book.Cat e=new Book.Cat(UUID.randomUUID().toString(),n,in,0xffeadacb);book.cats.add(e);if(!write())book.cats.remove(e);else if(quick)cat=e.key;}draw();
 });}
}
