package br.com.rda.agenda
import android.app.*
import android.content.*
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
class AlarmReceiver:BroadcastReceiver(){
 override fun onReceive(context:Context,intent:Intent){
  val title=intent.getStringExtra("title")?:"Compromisso RDA";val note=intent.getStringExtra("note")?:""
  if(Build.VERSION.SDK_INT>=26){val channel=NotificationChannel("rda_alarm","Alarmes RDA Agenda",NotificationManager.IMPORTANCE_HIGH).apply{enableVibration(true);setSound(Settings.System.DEFAULT_ALARM_ALERT_URI,AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())};context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)}
  val open=PendingIntent.getActivity(context,0,Intent(context,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
  val n=NotificationCompat.Builder(context,"rda_alarm").setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("RDA AGENDA • LEMBRETE").setContentText(title).setStyle(NotificationCompat.BigTextStyle().bigText(title+if(note.isBlank())"" else "\n"+note)).setPriority(NotificationCompat.PRIORITY_MAX).setCategory(NotificationCompat.CATEGORY_ALARM).setAutoCancel(true).setContentIntent(open).build()
  context.getSystemService(NotificationManager::class.java).notify(intent.getLongExtra("id",System.currentTimeMillis()).toInt(),n)
 }
}
