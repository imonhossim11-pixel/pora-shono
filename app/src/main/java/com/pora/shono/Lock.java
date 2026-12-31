package com.pora.shono;
import android.content.*; import android.os.*; import android.speech.tts.TextToSpeech; import java.util.*;
class Lock {
  static String unlocked=""; static long allowUntil;
  static SharedPreferences prefs(Context c){return c.getSharedPreferences("lock",0);}
  static String hash(String s){
    try{return Arrays.toString(java.security.MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8")));}catch(Exception e){throw new RuntimeException(e);}
  }
  static boolean check(Context c,String pin){return checkSlot(c,pin,"pin","len");}
  static boolean checkDel(Context c,String pin){return checkSlot(c,pin,"delPin","delLen");}
  static boolean checkSlot(Context c,String pin,String slot,String lenSlot){
    String saved=prefs(c).getString(slot,"");
    boolean ok=!saved.isEmpty()&&hash(pin).equals(saved);
    if(ok) prefs(c).edit().putInt(lenSlot,pin.length()).apply();
    return ok;
  }
  static boolean hasDelPin(Context c){return !prefs(c).getString("delPin","").isEmpty();}
  static void finger(android.app.Activity a,Runnable ok){
    String mode=prefs(a).getString("mode","both");
    if(Build.VERSION.SDK_INT<28||mode.equals("pin")||prefs(a).getString("pin","").isEmpty()) return;
    new android.hardware.biometrics.BiometricPrompt.Builder(a).setTitle("ফিঙ্গারপ্রিন্ট দিন")
      .setNegativeButton("PIN দিন",a.getMainExecutor(),(x,i)->{}).build()
      .authenticate(new CancellationSignal(),a.getMainExecutor(),new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback(){
        public void onAuthenticationSucceeded(android.hardware.biometrics.BiometricPrompt.AuthenticationResult r){ok.run();}
      });
  }
  static boolean mustUpdate(Context c){
    try{return c.getSharedPreferences("up",0).getInt("latest",0)>c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionCode;}catch(Exception e){return false;}
  }
  static void welcome(Context c){ say(c,mustUpdate(c)?"নতুন ভার্সন এসেছে, এটা ডাউনলোড করুন":"পড়া শোনো অ্যাপে আপনাকে স্বাগতম");}
  static void opened(Context c,String pkg){
    String label; try{label=c.getPackageManager().getApplicationLabel(c.getPackageManager().getApplicationInfo(pkg,0)).toString();}catch(Exception e){label="এই অ্যাপের";}
    say(c,"ইমন স্যারের "+label+" অ্যাপে আপনাকে স্বাগতম");
  }
  static void say(Context c,String words){
    TextToSpeech[] t=new TextToSpeech[1];
    t[0]=new TextToSpeech(c.getApplicationContext(),s->{if(s==0){t[0].setLanguage(new Locale("bn")); t[0].speak(words,0,null,"w");}});
    new Handler(Looper.getMainLooper()).postDelayed(()->t[0].shutdown(),7000);
  }
}
