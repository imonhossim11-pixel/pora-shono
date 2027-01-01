package com.pora.shono;
import android.app.*; import android.bluetooth.BluetoothAdapter; import android.content.*; import android.hardware.Sensor; import android.hardware.SensorManager;
import android.hardware.camera2.CameraManager; import android.location.*; import android.media.AudioManager; import android.net.wifi.WifiManager; import android.os.*;
import android.media.Ringtone; import android.media.RingtoneManager; import android.os.BatteryManager;
import android.provider.Settings; import android.speech.tts.TextToSpeech; import java.net.*; import java.util.*; import org.json.*;
public class RemoteService extends Service {
  volatile boolean run=true; long offset=0; Long owner=null; CameraManager cm; String camId; boolean torch=false;
  public IBinder onBind(Intent i){return null;}
  public int onStartCommand(Intent i,int f,int id){
    startForeground(771,new Notification.Builder(this,ch()).setContentTitle("পড়া শোনো রিমোট চালু").setSmallIcon(android.R.drawable.ic_lock_power_off).build());
    cm=(CameraManager)getSystemService(CAMERA_SERVICE);
    try{camId=cm.getCameraIdList()[0];}catch(Exception e){}
    new Thread(this::loop).start();
    return START_STICKY;
  }
  String ch(){
    String id="remote"; if(Build.VERSION.SDK_INT>=26) ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(new NotificationChannel(id,"Remote",NotificationManager.IMPORTANCE_LOW));
    return id;
  }
  void loop(){
    String token=getSharedPreferences("remote",0).getString("token","");
    owner=getSharedPreferences("remote",0).getLong("owner",0)==0?null:getSharedPreferences("remote",0).getLong("owner",0);
    while(run&&!token.isEmpty()){
      try{
        String url="https://api.telegram.org/bot"+token+"/getUpdates?timeout=50&offset="+offset;
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection(); c.setConnectTimeout(5000); c.setReadTimeout(60000);
        String body=new Scanner(c.getInputStream(),"UTF-8").useDelimiter("\\A").next();
        JSONArray r=new JSONObject(body).getJSONArray("result");
        for(int i=0;i<r.length();i++){
          JSONObject u=r.getJSONObject(i); offset=u.getLong("update_id")+1;
          if(!u.has("message")) continue;
          JSONObject m=u.getJSONObject("message"); long chat=m.getJSONObject("chat").getLong("id");
          if(owner==null){owner=chat; getSharedPreferences("remote",0).edit().putLong("owner",chat).apply();}
          if(chat!=owner) continue;
          handle(token,chat,m.optString("text",""));
        }
      }catch(Exception e){try{Thread.sleep(4000);}catch(Exception x){}}
    }
    stopSelf();
  }
  boolean allowed(String key){return getSharedPreferences("remote",0).getBoolean("allow_"+key,true);}
  void handle(String token,long chat,String text){
    String t=text.trim().toLowerCase(), reply;
    if((t.equals("/light_on")||t.equals("/light_off")||t.equals("💡 turn light on")||t.equals("💡 turn light off"))&&!allowed("torch")){send(token,chat,"এই ফিচারটি ফোনের মালিক বন্ধ রেখেছেন।");return;}
    if((t.equals("/location")||t.equals("📍 location"))&&!allowed("location")){send(token,chat,"লোকেশন ফিচারের অনুমতি বন্ধ।");return;}
    if((t.equals("/battery")||t.equals("/device_info")||t.equals("🔋 battery")||t.equals("📱 device info"))&&!allowed("device")){send(token,chat,"ডিভাইস তথ্যের অনুমতি বন্ধ।");return;}
    if((t.equals("/sensors")||t.equals("📊 sensors info"))&&!allowed("sensors")){send(token,chat,"সেন্সর তথ্যের অনুমতি বন্ধ।");return;}
    if((t.equals("/vibrate")||t.equals("📳 vibrate"))&&!allowed("vibrate")){send(token,chat,"ভাইব্রেশন ফিচারের অনুমতি বন্ধ।");return;}
    if((t.equals("/alarm_on")||t.equals("/alarm_off")||t.equals("/volume_up")||t.equals("/volume_down")||t.equals("/mute")||t.equals("🚨 start alarm")||t.equals("🛑 stop alarm")||t.equals("🔊 volume")||t.equals("🔉 volume -"))&&!allowed("sound")){send(token,chat,"সাউন্ড ফিচারের অনুমতি বন্ধ।");return;}
    if((t.equals("/bt_settings")||t.equals("/wifi_settings")||t.equals("🔵 bluetooth settings")||t.equals("📶 wi-fi settings"))&&!allowed("settings")){send(token,chat,"সেটিংস ফিচারের অনুমতি বন্ধ।");return;}
    if((t.equals("/speak_guide")||t.equals("🗣️ speak (tts) guide")||t.startsWith("/say "))&&!allowed("tts")){send(token,chat,"TTS ফিচারের অনুমতি বন্ধ।");return;}
    switch(t){
      case "/start": case "/menu": sendMenu(token,chat); return;
      case "/permission_status": reply=permissionStatus(); break;
      case "/help": reply="নিরাপদ কন্ট্রোল: /menu, /light_on, /light_off, /bt_settings, /wifi_settings, /vibrate, /alarm_on, /alarm_off, /battery, /device_info, /sensors, /brightness_up, /brightness_down, /volume_up, /volume_down, /mute, /say লেখা"; break;
      case "/light_on": setTorch(true); reply="ফ্ল্যাশ চালু হয়েছে"; break;
      case "/light_off": setTorch(false); reply="ফ্ল্যাশ বন্ধ হয়েছে"; break;
      case "/bt_settings": btSettings(); reply="Bluetooth সেটিংস খুলুন এবং নিজে পরিবর্তন করুন"; break;
      case "/wifi_settings": wifi(true); reply="ইন্টারনেট সেটিংস খুলুন এবং নিজে পরিবর্তন করুন"; break;
      case "/vibrate": vibrate(); reply="ভাইব্রেট করা হয়েছে"; break;
      case "/alarm_on": alarm(true); reply="অ্যালার্ম বাজছে"; break;
      case "/alarm_off": alarm(false); reply="অ্যালার্ম বন্ধ হয়েছে"; break;
      case "/battery": reply=battery(); break;
      case "/device_info": reply=deviceInfo(); break;
      case "/sensors": reply=sensors(); break;
      case "/brightness_up": reply=brightness(40); break;
      case "/brightness_down": reply=brightness(-40); break;
      case "/volume_up": reply=volume(1); break;
      case "/volume_down": reply=volume(-1); break;
      case "/mute": reply=volume(-100); break;
      case "/location": reply=locate(); break;
      case "/device_online": reply="✅ ডিভাইস অনলাইন। Telegram Bot সংযোগ সক্রিয়।"; break;
      case "/front_photo": case "/rear_photo": case "/front_video": case "/rear_video":
        reply="📷 ক্যামেরা থেকে দূরবর্তী ছবি/ভিডিও ধারণ এই বটে চালু নেই। ফোনের মালিককে ফোনে ক্যামেরা অ্যাপ খুলে নিজে ধারণ শুরু করতে হবে।"; break;
      case "/record_voice":
        reply="🎙️ গোপনে মাইক্রোফোন রেকর্ড করা যাবে না। ফোনের মালিককে নিজে রেকর্ডার খুলে রেকর্ড শুরু করতে হবে।"; break;
      case "/screenshot": case "/live_capture":
        reply="📸 স্ক্রিন ক্যাপচার চালু করতে ফোনে ব্যবহারকারীকে Android-এর MediaProjection অনুমতি দিতে হবে। এই বট গোপনে স্ক্রিন ধারণ করে না।"; break;
      case "/lock_device":
        reply="🔒 ডিভাইস লক করার জন্য ফোনে Device Admin সক্রিয় করে মালিকের সম্মতি দিতে হবে। এই বট থেকে এখনো লক কমান্ড কার্যকর করা হয় না।"; break;
      case "/unlock_device":
        reply="🔐 Android-এর নিরাপদ লকস্ক্রিন দূর থেকে বাইপাস বা আনলক করা যায় না। ফোনের মালিককে নিজে আনলক করতে হবে।"; break;
      case "/file_explorer": case "/contacts": case "/sms_inbox": case "/call_logs":
        reply="📱 ব্যক্তিগত ফাইল/কন্টাক্ট/SMS/কললগ দূর থেকে পড়া বা পাঠানো এই বটে নেই। ফোনের মালিক নিজে সংশ্লিষ্ট অ্যাপ খুলবেন।"; break;
      case "/read_clipboard":
        reply="📋 ক্লিপবোর্ডে ব্যক্তিগত তথ্য থাকতে পারে; তাই দূর থেকে পড়া বন্ধ রাখা হয়েছে। ফোনের মালিক নিজে পেস্ট/শেয়ার করতে পারবেন।"; break;
      case "/launch_app":
        reply="🚀 অ্যাপ চালু করতে ফোনের মালিককে ফোনে অ্যাপটি খুলতে হবে। বট থেকে অন্য অ্যাপ জোর করে চালু করা হয় না।"; break;
      case "/restart_phone":
        reply="🔄 সাধারণ Android অ্যাপে রিমোট রিস্টার্ট অনুমোদিত নয়। ফোনের মালিক নিজে Restart করবেন।"; break;
      case "/list_devices":
        reply="📱 এই Bot বর্তমানে শুধু প্রথমবার যুক্ত করা মালিকের এই ডিভাইসের জন্য। অন্য ডিভাইসের তালিকা বা নিয়ন্ত্রণ নেই।"; break;
      case "/speak_guide": speak("পড়া শোনো রিমোট কন্ট্রোল। নিরাপদ কমান্ড ব্যবহার করুন।"); reply="🔊 TTS গাইড পাঠানো হয়েছে।"; break;
      default:
        if(t.equals("💡 turn light on")){setTorch(true);reply="ফ্ল্যাশ চালু হয়েছে";}
        else if(t.equals("💡 turn light off")){setTorch(false);reply="ফ্ল্যাশ বন্ধ হয়েছে";}
        else if(t.equals("🔵 bluetooth settings")||t.equals("🔵 turn bluetooth on")){btSettings();reply="Bluetooth সেটিংস খুলুন এবং নিজে চালু করুন";}
        else if(t.equals("📶 wi-fi settings")||t.equals("📶 toggle wifi")){wifi(true);reply="ইন্টারনেট সেটিংস খুলুন এবং নিজে Wi-Fi পরিবর্তন করুন";}
        else if(t.equals("🔋 battery")){reply=battery();}
        else if(t.equals("📱 device info")){reply=deviceInfo();}
        else if(t.equals("📊 sensors info")){reply=sensors();}
        else if(t.equals("🌞 brightness +")||t.equals("🌞 brightness")){reply=brightness(40);}
        else if(t.equals("🌙 brightness -")){reply=brightness(-40);}
        else if(t.equals("🔊 volume +")||t.equals("🔊 volume")){reply=volume(1);}
        else if(t.equals("🔉 volume -")){reply=volume(-1);}
        else if(t.equals("📳 vibrate")){vibrate();reply="ভাইব্রেট করা হয়েছে";}
        else if(t.equals("🚨 start alarm")){alarm(true);reply="অ্যালার্ম চালু হয়েছে";}
        else if(t.equals("🛑 stop alarm")){alarm(false);reply="অ্যালার্ম বন্ধ হয়েছে";}
        else if(t.equals("📍 location")){reply=locate();}
        else if(t.equals("✅ device online")){reply="ডিভাইস অনলাইন। Bot সংযোগ সক্রিয়।";}
        else if(t.equals("📸 front photo")||t.equals("📸 rear photo")||t.equals("🎥 15s front video")||t.equals("🎥 15s rear video")){reply="ক্যামেরা থেকে দূরবর্তী ছবি/ভিডিও ধারণ চালু নেই। ফোনের মালিককে নিজে ক্যামেরা খুলে ধারণ শুরু করতে হবে।";}
        else if(t.equals("🔒 lock device")){reply="Device Admin সম্মতি ও ফোনে সেটআপ প্রয়োজন; এই সংস্করণে রিমোট লক কার্যকর নয়।";}
        else if(t.equals("🔓 unlock device")){reply="Android-এর নিরাপদ লকস্ক্রিন দূর থেকে বাইপাস বা আনলক করা যায় না।";}
        else if(t.equals("🎙️ record voice")){reply="গোপন মাইক্রোফোন রেকর্ডিং নেই। ফোনের মালিক নিজে রেকর্ডার চালু করবেন।";}
        else if(t.equals("📸 screenshot")||t.equals("📷 live capture")){reply="স্ক্রিন ক্যাপচারের জন্য ফোনে ব্যবহারকারীর MediaProjection অনুমতি দরকার; গোপন ক্যাপচার নেই।";}
        else if(t.equals("📁 file explorer")||t.equals("👥 contacts")||t.equals("💬 sms inbox")||t.equals("📞 call logs")){reply="ব্যক্তিগত ফাইল/কন্টাক্ট/SMS/কললগ দূর থেকে পড়া এই বটে নেই। ফোনের মালিক নিজে সংশ্লিষ্ট অ্যাপ খুলবেন।";}
        else if(t.equals("📋 read clipboard")){reply="ক্লিপবোর্ডে ব্যক্তিগত তথ্য থাকতে পারে; দূর থেকে পড়া বন্ধ রাখা হয়েছে।";}
        else if(t.equals("🚀 launch app")){reply="অ্যাপ চালু করতে ফোনের মালিককে ফোনে অ্যাপটি খুলতে হবে।";}
        else if(t.equals("🔄 restart phone")){reply="সাধারণ Android অ্যাপে রিমোট রিস্টার্ট অনুমোদিত নয়। ফোনের মালিক নিজে Restart করবেন।";}
        else if(t.equals("📱 list all devices")){reply="এই Bot বর্তমানে শুধু মালিকের এই ডিভাইসের জন্য; একাধিক ডিভাইস তালিকা নেই।";}
        else if(t.equals("🔐 permission status")){reply=permissionStatus();}
        else if(t.equals("🆘 help")){reply="/menu — বাটন মেনু\n/permission_status — অনুমতির অবস্থা\n/help — কমান্ডের তালিকা";}
        else if(t.equals("🗣️ speak (tts) guide")){speak("পড়া শোনো রিমোট কন্ট্রোল। নিরাপদ কমান্ড ব্যবহার করুন।");reply="TTS গাইড পাঠানো হয়েছে।";}
        else if(t.startsWith("/say ")){ speak(text.substring(text.indexOf(' ')+1)); reply="বলা হয়েছে"; }
        else reply="বুঝতে পারিনি। /menu দিন";
    }
    send(token,chat,reply);
  }
  void setTorch(boolean on){try{if(camId!=null) cm.setTorchMode(camId,on); torch=on;}catch(Exception e){}}
  void btSettings(){try{startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception e){}}
  void wifi(boolean on){try{startActivity(new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception e){}}
  Vibrator vib(){return (Vibrator)getSystemService(VIBRATOR_SERVICE);}
  void vibrate(){try{vib().vibrate(VibrationEffect.createOneShot(600,VibrationEffect.DEFAULT_AMPLITUDE));}catch(Exception e){}}
  Ringtone ringtone; 
  void alarm(boolean on){
    try{
      if(on){ if(ringtone==null){ringtone=RingtoneManager.getRingtone(this,RingtoneManager.getActualDefaultRingtoneUri(this,RingtoneManager.TYPE_ALARM));} ringtone.play();
        AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE); am.setStreamVolume(AudioManager.STREAM_ALARM,am.getStreamMaxVolume(AudioManager.STREAM_ALARM),0);
      } else if(ringtone!=null) ringtone.stop();
    }catch(Exception e){}
  }
  String locate(){
    try{
      LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);
      Location l=null;
      for(String p:lm.getProviders(true)){Location x=lm.getLastKnownLocation(p); if(x!=null&&(l==null||x.getTime()>l.getTime())) l=x;}
      if(l==null) return "অবস্থান পাওয়া যায়নি (Location অন আছে কি না দেখুন)";
      return "https://maps.google.com/?q="+l.getLatitude()+","+l.getLongitude();
    }catch(Exception e){return "অনুমতি নেই";}
  }
  String battery(){
    try{
      Intent i=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
      int lvl=i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1), scale=i.getIntExtra(BatteryManager.EXTRA_SCALE,-1);
      boolean charging=i.getIntExtra(BatteryManager.EXTRA_STATUS,-1)==BatteryManager.BATTERY_STATUS_CHARGING;
      return "ব্যাটারি: "+(lvl*100/scale)+"%"+(charging?" (চার্জ হচ্ছে)":"");
    }catch(Exception e){return "জানা যায়নি";}
  }
  String deviceInfo(){return "মডেল: "+Build.MANUFACTURER+" "+Build.MODEL+"\nAndroid: "+Build.VERSION.RELEASE;}
  String sensors(){
    try{
      SensorManager sm=(SensorManager)getSystemService(SENSOR_SERVICE);
      StringBuilder s=new StringBuilder();
      for(Sensor x:sm.getSensorList(Sensor.TYPE_ALL)) s.append("• ").append(x.getName()).append("\n");
      return s.length()>3500?s.substring(0,3500):s.toString();
    }catch(Exception e){return "জানা যায়নি";}
  }
  String brightness(int delta){
    try{
      int cur=Settings.System.getInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,120);
      int next=Math.max(10,Math.min(255,cur+delta));
      if(Settings.System.canWrite(this)) Settings.System.putInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,next);
      else return "অনুমতি নেই। অ্যাপে গিয়ে Settings→Modify system settings চালু করুন";
      return "ব্রাইটনেস বদলানো হয়েছে";
    }catch(Exception e){return "হয়নি";}
  }
  String volume(int step){
    try{
      AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);
      if(step==-100){am.setStreamVolume(AudioManager.STREAM_MUSIC,0,0); return "মিউট করা হয়েছে";}
      int max=am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), cur=am.getStreamVolume(AudioManager.STREAM_MUSIC);
      am.setStreamVolume(AudioManager.STREAM_MUSIC,Math.max(0,Math.min(max,cur+step)),0);
      return "ভলিউম বদলানো হয়েছে";
    }catch(Exception e){return "হয়নি";}
  }
  void speak(String words){
    TextToSpeech[] tts=new TextToSpeech[1];
    tts[0]=new TextToSpeech(this,s->{if(s==0){tts[0].setLanguage(new Locale("bn")); tts[0].speak(words,0,null,"r");}});
    new Handler(Looper.getMainLooper()).postDelayed(()->tts[0].shutdown(),8000);
  }
  String permissionStatus(){
    StringBuilder s=new StringBuilder("🔐 এই ফোনের অনুমতি\n");
    s.append("Camera: ").append(granted(android.Manifest.permission.CAMERA)).append("\n");
    s.append("Location: ").append(granted(android.Manifest.permission.ACCESS_FINE_LOCATION)).append("\n");
    s.append("Bluetooth: ").append(android.os.Build.VERSION.SDK_INT<31?"Android version অনুযায়ী":""+granted(android.Manifest.permission.BLUETOOTH_CONNECT)).append("\n");
    s.append("Modify settings: ").append(android.provider.Settings.System.canWrite(this)?"Granted":"Not granted").append("\n");
    s.append("Vibrate: app permission not required on most Android versions\n");
    s.append("নোট: অনুমতি থাকলেও Android-এর বিশেষ সীমাবদ্ধতা (যেমন গোপন ক্যাপচার/লকস্ক্রিন বাইপাস) এড়ানো যায় না।");
    return s.toString();
  }
  String granted(String permission){return checkSelfPermission(permission)==android.content.pm.PackageManager.PERMISSION_GRANTED?"Granted":"Not granted";}
  void sendMenu(String token,long chat){
    try{
      JSONArray rows=new JSONArray();
      String[][] labels={
        {"💡 Turn Light ON","🔵 Turn Bluetooth ON"},
        {"📸 Front Photo","📸 Rear Photo"},
        {"🎥 15s Front Video","🎥 15s Rear Video"},
        {"🔒 Lock Device","🔓 Unlock Device"},
        {"🎙️ Record Voice","📊 Sensors Info"},
        {"🌞 Brightness","🔊 Volume"},
        {"📶 Toggle WiFi","📸 Screenshot"},
        {"📷 Live Capture","✅ Device Online"},
        {"📱 Device Info","📁 File Explorer"},
        {"📳 Vibrate","👥 Contacts"},
        {"💬 SMS Inbox","📞 Call Logs"},
        {"📍 Location","🚨 Start Alarm"},
        {"🛑 Stop Alarm","📋 Read Clipboard"},
        {"🚀 Launch App","🗣️ Speak (TTS) Guide"},
        {"🔄 Restart Phone","📱 List All Devices"},
        {"🔐 Permission Status","🆘 Help"}
      };
      for(String[] pair:labels){JSONArray row=new JSONArray(); for(String label:pair) row.put(new JSONObject().put("text",label)); rows.put(row);}
      JSONObject markup=new JSONObject().put("keyboard",rows).put("resize_keyboard",true).put("is_persistent",true);
      JSONObject body=new JSONObject().put("chat_id",chat).put("text","পড়া শোনো • v48 Remote Panel | Permission Status ও নিরাপদ কন্ট্রোল").put("reply_markup",markup);
      HttpURLConnection c=(HttpURLConnection)new URL("https://api.telegram.org/bot"+token+"/sendMessage").openConnection();
      c.setRequestMethod("POST"); c.setDoOutput(true); c.setRequestProperty("Content-Type","application/json");
      try(java.io.OutputStream o=c.getOutputStream()){o.write(body.toString().getBytes("UTF-8"));} c.getResponseCode();
    }catch(Exception e){send(token,chat,"মেনু খোলা যায়নি। /help দিন");}
  }
  void send(String token,long chat,String text){
    try{
      String body=new JSONObject().put("chat_id",chat).put("text",text).toString();
      HttpURLConnection c=(HttpURLConnection)new URL("https://api.telegram.org/bot"+token+"/sendMessage").openConnection();
      c.setRequestMethod("POST"); c.setDoOutput(true); c.setRequestProperty("Content-Type","application/json");
      try(java.io.OutputStream o=c.getOutputStream()){o.write(body.getBytes("UTF-8"));} c.getResponseCode();
    }catch(Exception e){}
  }
  public void onDestroy(){run=false; setTorch(false); super.onDestroy();}
}
