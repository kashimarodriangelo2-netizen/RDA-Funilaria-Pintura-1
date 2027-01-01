package br.com.rda.agenda
import android.Manifest
import android.app.*
import android.content.*
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

data class Event(val id:Long,val day:Long,val hour:Int,val minute:Int,val title:String,val note:String,val lead:Int)
class MainActivity:Activity(){
 private val prefs by lazy{getSharedPreferences("rda_agenda_local",MODE_PRIVATE)}
 private var day=midnight(System.currentTimeMillis()); private var editing:Long?=null
 private lateinit var title:EditText; private lateinit var note:EditText; private lateinit var clock:TimePicker; private lateinit var lead:Spinner; private lateinit var dayText:TextView; private lateinit var list:LinearLayout
 private val labels=listOf("Sem alarme","Na hora","15 min antes","30 min antes","1 hora antes","2 horas antes","3 horas antes","4 horas antes","5 horas antes","6 horas antes","12 horas antes","24 horas antes","Personalizar (horas)")
 private val values=listOf(0,-1,-15,-30,1,2,3,4,5,6,12,24,-999)
 private var customHours=12
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);window.statusBarColor=Color.BLACK;window.navigationBarColor=Color.BLACK;channel();if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=0)requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),10);ui();refresh()}
 override fun onResume(){super.onResume();if(::list.isInitialized){val am=getSystemService(AlarmManager::class.java);if(Build.VERSION.SDK_INT<31||am.canScheduleExactAlarms())events().forEach{if(it.lead!=0)schedule(it)}}}
 private fun ui(){
  val root=LinearLayout(this).apply{orientation=1;setBackgroundColor(Color.rgb(16,17,20))}
  val header=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;padding(10);setBackgroundColor(Color.rgb(5,6,7))}
  val logo=ImageView(this).apply{try{val bytes=assets.open("rda-logo.jpg.b64").bufferedReader().use{it.readText()};val raw=android.util.Base64.decode(bytes,android.util.Base64.DEFAULT);setImageBitmap(android.graphics.BitmapFactory.decodeByteArray(raw,0,raw.size))}catch(_:Exception){};adjustViewBounds=true;scaleType=ImageView.ScaleType.FIT_CENTER}
  header.addView(logo,LinearLayout.LayoutParams(230,110))
  header.addView(TextView(this).apply{text="AGENDA DE COMPROMISSOS";textSize=12f;setTextColor(Color.WHITE);gravity=Gravity.CENTER})
  root.addView(header)
  val scroll=ScrollView(this);val body=LinearLayout(this).apply{orientation=1;padding(14)}
  dayText=txt("",18,Color.rgb(255,87,40),true);body.addView(panel(dayText))
  val cal=CalendarView(this).apply{date=day;setOnDateChangeListener{_,y,m,d->val c=Calendar.getInstance();c.set(y,m,d,0,0,0);c.set(Calendar.MILLISECOND,0);day=c.timeInMillis;editing=null;title.setText("");note.setText("");refresh()}}
  body.addView(panel(cal))
  val form=LinearLayout(this).apply{orientation=1;padding(14);background=shape(Color.rgb(27,29,34))}
  form.addView(txt("ANOTAR COMPROMISSO",16,Color.rgb(255,87,40),true))
  form.addView(txt("Compromisso",12,Color.LTGRAY,false))
  title=EditText(this).apply{hint="Ex.: reunião com fornecedor";setTextColor(Color.WHITE);setHintTextColor(Color.GRAY);setSingleLine(true);background=shape(Color.rgb(16,17,20))}
  form.addView(title)
  form.addView(txt("Detalhes (opcional)",12,Color.LTGRAY,false))
  note=EditText(this).apply{hint="Escreva como em um bloco de anotações...";setTextColor(Color.WHITE);setHintTextColor(Color.GRAY);minLines=2;gravity=Gravity.TOP;background=shape(Color.rgb(16,17,20))}
  form.addView(note)
  form.addView(txt("Horário",12,Color.LTGRAY,false));clock=TimePicker(this).apply{setIs24HourView(true)};form.addView(clock)
  form.addView(txt("Avisar antes",12,Color.LTGRAY,false))
  lead=Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,labels)}
  form.addView(lead)
  lead.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{override fun onNothingSelected(p:AdapterView<*>?){};override fun onItemSelected(p:AdapterView<*>?,v:android.view.View?,pos:Int,id:Long){if(values[pos]==-999)customHoursDialog()}}
  form.addView(Button(this).apply{text="SALVAR COMPROMISSO";setTextColor(Color.BLACK);setBackgroundColor(Color.rgb(255,87,40));setOnClickListener{save()}})
  form.addView(Button(this).apply{text="LIMPAR";setOnClickListener{editing=null;title.setText("");note.setText("")}})
  body.addView(form);body.addView(txt("COMPROMISSOS DO DIA",16,Color.rgb(255,87,40),true))
  list=LinearLayout(this).apply{orientation=1};body.addView(list);scroll.addView(body);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));setContentView(root);updateDay()
 }
 private fun save(){
  val t=title.text.toString().trim();if(t.isEmpty()){Toast.makeText(this,"Escreva o compromisso.",Toast.LENGTH_SHORT).show();return}
  val pos=lead.selectedItemPosition;val raw=values[pos];val hours=when(raw){-999->customHours;-1->-1;-15->-15;-30->-30;else->raw}
  val minutesBefore=when(raw){-15->15;-30->30;else->0}
  val h=if(Build.VERSION.SDK_INT>=23)clock.hour else clock.currentHour;val m=if(Build.VERSION.SDK_INT>=23)clock.minute else clock.currentMinute
  val id=editing?:System.currentTimeMillis();val ev=Event(id,day,h,m,t,note.text.toString(),if(minutesBefore>0)-minutesBefore else hours)
  val all=events().filterNot{it.id==id}.toMutableList();all.add(ev);store(all);if(ev.lead==0)cancel(ev.id) else schedule(ev);editing=null;title.setText("");note.setText("");refresh();Toast.makeText(this,"Salvo neste celular.",Toast.LENGTH_SHORT).show()
 }
 private fun schedule(e:Event){
  val base=at(e.day,e.hour,e.minute);val whenAt=when{e.lead==-1->base;e.lead< -1->base+e.lead.toLong()*60000L;else->base-e.lead.toLong()*3600000L}
  if(e.lead==0)return
  if(whenAt<=System.currentTimeMillis()){Toast.makeText(this,"O horário do lembrete já passou.",Toast.LENGTH_LONG).show();return}
  val am=getSystemService(AlarmManager::class.java)
  if(Build.VERSION.SDK_INT>=31&&!am.canScheduleExactAlarms()){startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+packageName)));Toast.makeText(this,"Autorize alarmes exatos nas configurações.",Toast.LENGTH_LONG).show();return}
  val i=Intent(this,AlarmReceiver::class.java).putExtra("title",e.title).putExtra("note",e.note).putExtra("id",e.id)
  val pi=PendingIntent.getBroadcast(this,e.id.toInt(),i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
  am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,whenAt,pi)
 }
 private fun refresh(){if(!::list.isInitialized)return;updateDay();list.removeAllViews();val today=events().filter{midnight(it.day)==day}.sortedBy{it.hour*60+it.minute};if(today.isEmpty()){list.addView(panel(txt("Nenhuma anotação para este dia.",13,Color.LTGRAY,false)));return};today.forEach{e->
  val box=LinearLayout(this).apply{orientation=1;padding(12);background=shape(Color.rgb(27,29,34))}
  box.addView(txt(String.format(Locale("pt","BR"),"%02d:%02d  •  %s",e.hour,e.minute,e.title),15,Color.WHITE,true))
  if(e.note.isNotBlank())box.addView(txt(e.note,13,Color.LTGRAY,false))
  box.addView(txt(if(e.lead==0)"Sem alarme" else if(e.lead==-1)"Alarme: na hora" else if(e.lead<0)"Alarme: "+(-e.lead)+" minutos antes" else "Alarme: "+e.lead+" hora(s) antes",12,Color.rgb(255,160,90),false))
  val row=LinearLayout(this).apply{orientation=0}
  row.addView(Button(this@MainActivity).apply{text="EDITAR";setOnClickListener{editing=e.id;title.setText(e.title);note.setText(e.note);if(Build.VERSION.SDK_INT>=23){clock.hour=e.hour;clock.minute=e.minute};val idx=values.indexOf(e.lead).let{if(it<0)10 else it};lead.setSelection(idx)}},LinearLayout.LayoutParams(0,-2,1f))
  row.addView(Button(this@MainActivity).apply{text="APAGAR";setOnClickListener{cancel(e.id);store(events().filterNot{it.id==e.id});refresh()}},LinearLayout.LayoutParams(0,-2,1f));box.addView(row)
  list.addView(box,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=8})
 }}
 private fun customHoursDialog(){val input=EditText(this).apply{inputType=2;setText(customHours.toString())};AlertDialog.Builder(this).setTitle("Quantas horas antes?").setView(input).setNegativeButton("Cancelar",null).setPositiveButton("OK"){_,_->customHours=(input.text.toString().toIntOrNull()?:12).coerceIn(1,720)}.show()}
 private fun events():List<Event> = try{val a=JSONArray(prefs.getString("events","[]"));(0 until a.length()).map{val o=a.getJSONObject(it);Event(o.getLong("id"),o.getLong("day"),o.getInt("h"),o.getInt("m"),o.getString("title"),o.optString("note"),o.optInt("lead"))}}catch(_:Exception){emptyList()}
 private fun store(es:List<Event>){val a=JSONArray();es.forEach{a.put(JSONObject().put("id",it.id).put("day",it.day).put("h",it.hour).put("m",it.minute).put("title",it.title).put("note",it.note).put("lead",it.lead))};prefs.edit().putString("events",a.toString()).apply()}
 private fun cancel(id:Long){val pi=PendingIntent.getBroadcast(this,id.toInt(),Intent(this,AlarmReceiver::class.java),PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE);if(pi!=null)getSystemService(AlarmManager::class.java).cancel(pi)}
 private fun channel(){if(Build.VERSION.SDK_INT>=26){val c=NotificationChannel("rda_alarm","Alarmes RDA Agenda",NotificationManager.IMPORTANCE_HIGH).apply{enableVibration(true);setSound(android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI,android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_ALARM).build())};getSystemService(NotificationManager::class.java).createNotificationChannel(c)}}
 private fun updateDay(){if(::dayText.isInitialized)dayText.text="📅  "+SimpleDateFormat("EEEE, dd 'de' MMMM 'de' yyyy",Locale("pt","BR")).format(Date(day)).replaceFirstChar{it.uppercase()}}
 private fun txt(s:String,size:Int,color:Int,bold:Boolean)=TextView(this).apply{text=s;textSize=size.toFloat();setTextColor(color);if(bold)setTypeface(null,Typeface.BOLD);setPadding(3,7,3,7)}
 private fun shape(c:Int)=GradientDrawable().apply{setColor(c);cornerRadius=14f;setStroke(1,Color.rgb(58,62,72))}
 private fun panel(v:android.view.View)=LinearLayout(this).apply{padding(9);background=shape(Color.rgb(27,29,34));addView(v)}.also{it.layoutParams=LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=9}}
 private fun LinearLayout.padding(p:Int){setPadding(p,p,p,p)}
 companion object{fun midnight(t:Long):Long{val c=Calendar.getInstance();c.timeInMillis=t;c.set(Calendar.HOUR_OF_DAY,0);c.set(Calendar.MINUTE,0);c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);return c.timeInMillis};fun at(d:Long,h:Int,m:Int):Long{val c=Calendar.getInstance();c.timeInMillis=d;c.set(Calendar.HOUR_OF_DAY,h);c.set(Calendar.MINUTE,m);c.set(Calendar.SECOND,0);return c.timeInMillis}}
}
