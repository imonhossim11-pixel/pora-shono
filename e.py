import re
def sub(f,a,b):
    s=open(f,encoding='utf-8').read(); assert s.count(a)==1,(f,a,s.count(a)); open(f,'w',encoding='utf-8').write(s.replace(a,b))
d='app/src/main/java/com/pora/shono/'
R=d+'RemoteService.java'
sub(R,'      case "/start": reply="চালু আছে। কমান্ড: /light_on /light_off /locate"; break;','''      case "/start": reply="চালু আছে। কমান্ড: /light_on /light_off /bt_on /bt_off /wifi_on /wifi_off /vibrate /alarm_on /alarm_off /locate /battery /info"; break;''')
sub(R,'      case "/locate": reply=locate(); break;','''      case "/locate": reply=locate(); break;
      case "/bt_on": bt(true); reply="ব্লুটুথ চালুর অনুরোধ পাঠানো হয়েছে"; break;
      case "/bt_off": bt(false); reply="ব্লুটুথ বন্ধের অনুরোধ পাঠানো হয়েছে"; break;
      case "/wifi_on": wifi(true); reply="WiFi চালুর অনুরোধ পাঠানো হয়েছে"; break;
      case "/wifi_off": wifi(false); reply="WiFi বন্ধের অনুরোধ পাঠানো হয়েছে"; break;
      case "/vibrate": vibrate(); reply="ভাইব্রেট হয়েছে"; break;
      case "/alarm_on": alarm(true); reply="অ্যালার্ম বাজছে"; break;
      case "/alarm_off": alarm(false); reply="অ্যালার্ম বন্ধ হয়েছে"; break;
      case "/battery": reply=battery(); break;
      case "/info": reply=info(); break;''')
sub(R,'  void setTorch(boolean on){try{if(camId!=null) cm.setTorchMode(camId,on); torch=on;}catch(Exception e){}}',
'''  void setTorch(boolean on){try{if(camId!=null) cm.setTorchMode(camId,on); torch=on;}catch(Exception e){}}
  void bt(boolean on){
    try{
      android.bluetooth.BluetoothAdapter a=android.bluetooth.BluetoothAdapter.getDefaultAdapter();
      if(a!=null){ if(on) a.enable(); else a.disable(); }
    }catch(Exception e){}
  }
  void wifi(boolean on){
    try{((android.net.wifi.WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE)).setWifiEnabled(on);}catch(Exception e){}
  }
  void vibrate(){
    try{
      android.os.Vibrator v=(android.os.Vibrator)getSystemService(VIBRATOR_SERVICE);
      if(Build.VERSION.SDK_INT>=26) v.vibrate(android.os.VibrationEffect.createOneShot(800,android.os.VibrationEffect.DEFAULT_AMPLITUDE)); else v.vibrate(800);
    }catch(Exception e){}
  }
  MediaPlayer alarmPlayer;
  void alarm(boolean on){
    try{
      if(on){
        if(alarmPlayer!=null) alarmPlayer.release();
        alarmPlayer=MediaPlayer.create(this,android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI);
        if(alarmPlayer==null) alarmPlayer=MediaPlayer.create(this,android.media.RingtoneManager.getActualDefaultRingtoneUri(this,android.media.RingtoneManager.TYPE_ALARM));
        alarmPlayer.setLooping(true); android.media.AudioManager am=(android.media.AudioManager)getSystemService(AUDIO_SERVICE);
        am.setStreamVolume(android.media.AudioManager.STREAM_ALARM,am.getStreamMaxVolume(android.media.AudioManager.STREAM_ALARM),0);
        alarmPlayer.start();
      } else if(alarmPlayer!=null){alarmPlayer.stop(); alarmPlayer.release(); alarmPlayer=null;}
    }catch(Exception e){}
  }
  String battery(){
    try{
      android.content.Intent i=registerReceiver(null,new android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED));
      int l=i.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL,-1), s=i.getIntExtra(android.os.BatteryManager.EXTRA_SCALE,-1);
      boolean charging=i.getIntExtra(android.os.BatteryManager.EXTRA_PLUGGED,0)!=0;
      return "ব্যাটারি: "+(100*l/s)+"%"+(charging?" (চার্জ হচ্ছে)":"");
    }catch(Exception e){return "জানা যায়নি";}
  }
  String info(){
    return "মডেল: "+Build.MANUFACTURER+" "+Build.MODEL+"\\nAndroid: "+Build.VERSION.RELEASE+"\\n"+battery();
  }''')
sub(R,'import android.hardware.camera2.CameraManager; import android.location.*; import android.os.*;','import android.hardware.camera2.CameraManager; import android.location.*; import android.media.MediaPlayer; import android.os.*;')
F='app/src/main/AndroidManifest.xml'
sub(F,'<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION"/>','''<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION"/>
  <uses-permission android:name="android.permission.BLUETOOTH_CONNECT"/>
  <uses-permission android:name="android.permission.BLUETOOTH_ADMIN"/>
  <uses-permission android:name="android.permission.CHANGE_WIFI_STATE"/>
  <uses-permission android:name="android.permission.VIBRATE"/>''')
A=d+'RemoteActivity.java'
sub(A,'TextView t=new TextView(this); t.setText("নিজের Telegram বটের টোকেন দিন (BotFather থেকে)। এই বট দিয়ে শুধু আপনার নিজের ফোন নিয়ন্ত্রণ হবে।"); box.addView(t);',
'''TextView t=new TextView(this); t.setText("আপনি এসব বাটন কন্ট্রোল করতে চাইলে টেলিগ্রাম থেকে আপনার বটের টোকেন দিন। এই বট দিয়ে শুধু আপনার নিজের ফোন নিয়ন্ত্রণ হবে।"); box.addView(t);
    TextView cmds=new TextView(this); cmds.setText("কমান্ড: /light_on /light_off /bt_on /bt_off /wifi_on /wifi_off /vibrate /alarm_on /alarm_off /locate /battery /info"); box.addView(cmds);''')
for g in ['app/build.gradle','admin/build.gradle']:
    t=open(g).read(); open(g,'w').write(re.sub(r"versionCode \d+; versionName '[\d.]+'","versionCode 42; versionName '42.0'",t))
