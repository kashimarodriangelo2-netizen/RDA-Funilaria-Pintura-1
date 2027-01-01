package br.com.rda.agenda
import android.app.*
import android.content.*
import android.os.Build
import org.json.JSONArray
import java.util.Calendar
class BootReceiver:BroadcastReceiver(){
 override fun onReceive(context:Context,intent:Intent){
  val p=context.getSharedPreferences("rda_agenda_local",Context.MODE_PRIVATE);val a=try{JSONArray(p.getString("events","[]"))}catch(_:Exception){JSONArray()};val am=context.getSystemService(AlarmManager::class.java)
  if(Build.VERSION.SDK_INT>=31&&!am.canScheduleExactAlarms())return
  for(x in 0 until a.length()){val o=a.optJSONObject(x)?:continue;val lead=o.optInt("lead");if(lead==0)continue
   val c=Calendar.getInstance();c.timeInMillis=o.optLong("day");c.set(Calendar.HOUR_OF_DAY,o.optInt("h"));c.set(Calendar.MINUTE,o.optInt("m"));c.set(Calendar.SECOND,0)
   val base=c.timeInMillis;val at=when{lead == -1->base;lead < -1->base+lead.toLong()*60000L;else->base-lead.toLong()*3600000L};if(at<=System.currentTimeMillis())continue
   val i=Intent(context,AlarmReceiver::class.java).putExtra("title",o.optString("title")).putExtra("note",o.optString("note")).putExtra("id",o.optLong("id"))
   val pi=PendingIntent.getBroadcast(context,o.optLong("id").toInt(),i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE);am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi)
  }
 }
}
