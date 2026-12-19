package ir.karnegar;
import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.widget.*;
import android.view.*;
import org.json.*;
import java.util.*;

public class Main extends Activity {
 JSONArray tasks;
 LinearLayout list,root;
 int blue=0xff2459c9;

 static JSONArray load(Context c){
  try{
   return new JSONArray(c.getSharedPreferences("data",0).getString("tasks","[]"));
  }catch(Exception e){return new JSONArray();}
 }

 static void save(Context c,JSONArray a){
  c.getSharedPreferences("data",0).edit().putString("tasks",a.toString()).apply();
 }

 static PendingIntent pi(Context c,int id){
  return PendingIntent.getBroadcast(c,id,new Intent(c,Reminder.class).putExtra("id",id),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
 }

 static void schedule(Context c,JSONObject t){
  AlarmManager a=c.getSystemService(AlarmManager.class);
  long time=t.optLong("time");
  if(t.optBoolean("done")||time<=System.currentTimeMillis())return;
  if(Build.VERSION.SDK_INT<31||a.canScheduleExactAlarms())
   a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,time,pi(c,t.optInt("id")));
  else
   a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,time,pi(c,t.optInt("id")));
 }

 static String date(long t){
  android.icu.text.SimpleDateFormat f=new android.icu.text.SimpleDateFormat("yyyy/MM/dd  HH:mm",new android.icu.util.ULocale("fa_IR@calendar=persian"));
  return f.format(new Date(t));
 }

 public void onCreate(Bundle b){
  super.onCreate(b);
  tasks=load(this);
  Reminder.channel(this);
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)
   requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
  render();
 }

 TextView text(String s,int size){
  TextView v=new TextView(this);
  v.setText(s);
  v.setTextSize(size);
  v.setTextColor(0xff17243c);
  v.setPadding(12,12,12,12);
  return v;
 }

 Button button(String s,Runnable r){
  Button b=new Button(this);
  b.setText(s);
  b.setOnClickListener(v->r.run());
  return b;
 }

 void render(){
  root=new LinearLayout(this);
  root.setOrientation(1);
  root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  root.setPadding(28,32,28,20);
  root.setBackgroundColor(0xfff1f5fb);
  setContentView(root);
  root.addView(text("کارنگار  |  کارهای من",26));
  root.addView(text(date(System.currentTimeMillis()),14));
  root.addView(button("＋ ثبت کار جدید",()->edit(-1)));

  if(Build.VERSION.SDK_INT>=31&&!getSystemService(AlarmManager.class).canScheduleExactAlarms())
   root.addView(button("فعال‌سازی هشدار دقیق",()->startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,android.net.Uri.parse("package:"+getPackageName())))));

  ScrollView sc=new ScrollView(this);
  list=new LinearLayout(this);
  list.setOrientation(1);
  sc.addView(list);
  root.addView(sc);

  for(int i=0;i<tasks.length();i++){
   final int ix=i;
   JSONObject t=tasks.optJSONObject(i);
   if(t==null)continue;

   LinearLayout card=new LinearLayout(this);
   card.setOrientation(1);
   card.setPadding(16,12,16,12);
   card.setBackgroundColor(Color.WHITE);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
   lp.setMargins(0,8,0,8);
   list.addView(card,lp);

   CheckBox cb=new CheckBox(this);
   cb.setText(t.optString("title"));
   cb.setTextSize(19);
   cb.setChecked(t.optBoolean("done"));
   card.addView(cb);

   cb.setOnCheckedChangeListener((v,checked)->{
    try{
     t.put("done",checked);
     save(this,tasks);
     getSystemService(AlarmManager.class).cancel(pi(this,t.optInt("id")));
     if(!checked)schedule(this,t);
    }catch(Exception e){}
    render();
   });

   card.addView(text(t.optString("note")+"\nیادآوری: "+date(t.optLong("time")),14));

   LinearLayout row=new LinearLayout(this);
   row.addView(button("ویرایش",()->edit(ix)));

   row.addView(button("حذف",()->new AlertDialog.Builder(this)
    .setMessage("کار حذف شود؟")
    .setPositiveButton("حذف",(d,w)->{
     getSystemService(AlarmManager.class).cancel(pi(this,t.optInt("id")));
     tasks.remove(ix);
     save(this,tasks);
     render();
    })
    .setNegativeButton("انصراف",null).show()));

   card.addView(row);
  }
 }

 void edit(int ix){
  JSONObject old=ix<0?new JSONObject():tasks.optJSONObject(ix);
  LinearLayout form=new LinearLayout(this);
  form.setOrientation(1);
  form.setPadding(24,12,24,12);
  form.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

  EditText title=new EditText(this),note=new EditText(this);
  title.setHint("عنوان کار");
  note.setHint("توضیحات");
  title.setText(old.optString("title"));
  note.setText(old.optString("note"));
  form.addView(title);
  form.addView(note);

  long[] time={old.optLong("time",System.currentTimeMillis()+3600000)};
  TextView when=text(date(time[0]),18);
  form.addView(when);

  String[] names={"یک ساعت دیگر","فردا","یک هفته دیگر"};
  long[] offsets={3600000,86400000,604800000};

  for(int j=0;j<3;j++){
   final int k=j;
   form.addView(button(names[j],()->{
    time[0]=System.currentTimeMillis()+offsets[k];
    when.setText(date(time[0]));
   }));
  }

  form.addView(button("تاریخ و ساعت شمسی دلخواه",()->{
   android.icu.util.Calendar cal=android.icu.util.Calendar.getInstance(new android.icu.util.ULocale("fa_IR@calendar=persian"));
   cal.setTimeInMillis(time[0]);
   EditText input=new EditText(this);
   input.setHint("1405/10/05 09:00");
   input.setText(new android.icu.text.SimpleDateFormat("yyyy/MM/dd HH:mm",new android.icu.util.ULocale("en_US@calendar=persian")).format(new Date(time[0])));

   new AlertDialog.Builder(this)
    .setTitle("سال/ماه/روز ساعت:دقیقه")
    .setView(input)
    .setPositiveButton("تایید",(d,w)->{
     try{
      android.icu.text.SimpleDateFormat f=new android.icu.text.SimpleDateFormat("yyyy/MM/dd HH:mm",new android.icu.util.ULocale("en_US@calendar=persian"));
      f.setLenient(false);
      time[0]=f.parse(input.getText().toString()).getTime();
      when.setText(date(time[0]));
     }catch(Exception e){
      Toast.makeText(this,"تاریخ نامعتبر",0).show();
     }
    }).show();
  }));

  AlertDialog dialog=new AlertDialog.Builder(this)
   .setTitle("ثبت کار")
   .setView(form)
   .setPositiveButton("ذخیره",null)
   .setNegativeButton("انصراف",null).create();

  dialog.show();

  dialog.getButton(-1).setOnClickListener(v->{
   if(title.getText().toString().trim().isEmpty()||time[0]<=System.currentTimeMillis()){
    Toast.makeText(this,"عنوان و زمان آینده را وارد کنید",0).show();
    return;
   }

   try{
    int id=old.optInt("id",(int)(System.currentTimeMillis()&0x7fffffff));
    old.put("id",id)
     .put("title",title.getText().toString())
     .put("note",note.getText().toString())
     .put("time",time[0])
     .put("done",false);

    if(ix<0)tasks.put(old);
    save(this,tasks);
    schedule(this,old);
    dialog.dismiss();
    render();
   }catch(Exception e){}
  });
 }
}
