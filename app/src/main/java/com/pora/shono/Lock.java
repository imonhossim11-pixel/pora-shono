package com.pora.shono;
import android.content.*; import android.os.*; import android.speech.tts.TextToSpeech; import java.util.*;
class Lock {
  static String unlocked="";
  static SharedPreferences prefs(Context c){return c.getSharedPreferences("lock",0);}
  static String hash(String s){
    try{return Arrays.toString(java.security.MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8")));}catch(Exception e){throw new RuntimeException(e);}
  }
  static boolean check(Context c,String pin){return hash(pin).equals(prefs(c).getString("pin",""));}
  static boolean mustUpdate(Context c){
    try{return c.getSharedPreferences("up",0).getInt("latest",0)>c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionCode;}catch(Exception e){return false;}
  }
  static void welcome(Context c){
    TextToSpeech[] t=new TextToSpeech[1];
    t[0]=new TextToSpeech(c.getApplicationContext(),s->{if(s==0){t[0].setLanguage(new Locale("bn")); t[0].speak("পড়া শোনো অ্যাপে আপনাকে স্বাগতম",0,null,"w");}});
    new Handler(Looper.getMainLooper()).postDelayed(()->t[0].shutdown(),7000);
  }
}
