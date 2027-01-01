package com.pora.shono;
import android.app.Activity; import android.content.*; import android.os.Bundle; import android.provider.Settings;
import android.speech.RecognizerIntent; import android.speech.tts.TextToSpeech; import android.view.Gravity; import android.widget.*;
import java.util.*;
public class MainActivity extends Activity {
  EditText in; TextView out; Spinner from,to; TextToSpeech tts;
  public void onCreate(Bundle b){
    super.onCreate(b); tts=new TextToSpeech(this,s->{});
    LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(24,24,24,24); root.setBackgroundColor(0xfff3f1ff);
    LinearLayout top=new LinearLayout(this); from=spin(); to=spin(); to.setSelection(prefs().getInt("to",0));
    top.addView(from,w()); top.addView(btn("⇄",()->{int f=from.getSelectedItemPosition(); from.setSelection(to.getSelectedItemPosition()); to.setSelection(f);})); top.addView(to,w()); root.addView(top);
    in=new EditText(this); in.setHint("এখানে লিখুন…"); in.setGravity(Gravity.TOP); in.setTextColor(0xff000000); in.setBackgroundColor(-1);
    root.addView(in,new LinearLayout.LayoutParams(-1,0,1));
    LinearLayout row=new LinearLayout(this);
    row.addView(btn("📋 পেস্ট",()->{ClipData c=((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).getPrimaryClip(); if(c!=null) in.setText(c.getItemAt(0).coerceToText(this));}),w());
    row.addView(btn("🎤 বলুন",()->{try{startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,Tr.CODES[from.getSelectedItemPosition()]),1);}catch(Exception e){toast("ভয়েস ইনপুট পাওয়া যায়নি");}}),w());
    row.addView(btn("➤ অনুবাদ",this::go),w()); root.addView(row);
    out=new TextView(this); out.setTextSize(20); out.setTextColor(-1); out.setBackgroundColor(0xff5b4be1); out.setPadding(24,24,24,24); out.setTextIsSelectable(true);
    ScrollView sv=new ScrollView(this); sv.addView(out); root.addView(sv,new LinearLayout.LayoutParams(-1,0,1));
    android.widget.FrameLayout frame=new android.widget.FrameLayout(this);
    frame.addView(root,new android.widget.FrameLayout.LayoutParams(-1,-1));
    Button dot=new Button(this); dot.setText("⋮"); dot.setTextSize(28); dot.setTextColor(-1);
    android.graphics.drawable.GradientDrawable round=new android.graphics.drawable.GradientDrawable();
    round.setShape(android.graphics.drawable.GradientDrawable.OVAL); round.setColor(0xff5b4be1); dot.setBackground(round);
    int size=(int)(60*getResources().getDisplayMetrics().density);
    android.widget.FrameLayout.LayoutParams at=new android.widget.FrameLayout.LayoutParams(size,size,Gravity.BOTTOM|Gravity.END);
    at.setMargins(0,0,size/3,size/3); frame.addView(dot,at);
    Runnable fade=()->dot.animate().alpha(0.3f).setDuration(400);
    Runnable wake=()->{dot.removeCallbacks(fade); dot.animate().cancel(); dot.setAlpha(1f); dot.postDelayed(fade,5000);};
    dot.setOnClickListener(v->{
      dot.removeCallbacks(fade); dot.animate().cancel(); dot.setAlpha(1f);
      drawer(wake);
    });
    wake.run();
    setContentView(frame);
    frame.setAlpha(0); frame.setScaleX(0.8f); frame.setScaleY(0.8f); frame.animate().alpha(1).scaleX(1).scaleY(1).setDuration(700);
    if(b==null) Lock.welcome(this);
    if(b==null&&Lock.prefs(this).getString("pin","").isEmpty())
      new android.app.AlertDialog.Builder(this).setTitle("ডিলিট সুরক্ষা")
        .setMessage("নিজের সিক্রেট পাসওয়ার্ড (সংখ্যা) সেট করবেন? চালু করলে এই অ্যাপ ডিলিট করতে সেটা লাগবে। পাসওয়ার্ড ভুলে গেলে রিসেট বাটন নেই।")
        .setPositiveButton("সেট করুন",(x,i)->startActivity(new Intent(this,LockActivity.class))).setNegativeButton("পরে",null).show();
  }
  void drawer(Runnable wake){
    android.app.Dialog d=new android.app.Dialog(this);
    d.requestWindowFeature(1);
    float dp=getResources().getDisplayMetrics().density;
    LinearLayout box=new LinearLayout(this); box.setOrientation(1); box.setPadding((int)(12*dp),(int)(40*dp),(int)(12*dp),(int)(12*dp));
    TextView head=new TextView(this); head.setText("🌐  পড়া শোনো"); head.setTextSize(22); head.setTextColor(-1); head.setPadding((int)(12*dp),0,0,(int)(20*dp)); box.addView(head);
    item(box,d,"🔤  অনুবাদক",()->{});
    item(box,d,"🔊  শোনো",()->{tts.setLanguage(new Locale(Tr.CODES[to.getSelectedItemPosition()])); tts.speak(out.getText(),0,null,"a");});
    item(box,d,"📋  কপি করা লেখা শোনো",()->getWindow().getDecorView().postDelayed(this::readCopied,400));
    item(box,d,"🔵  ভাসমান বাটন",()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
    item(box,d,"🔒  অ্যাপ লক",()->startActivity(new Intent(this,LockActivity.class)));
    item(box,d,"⬆️  আপডেট",()->update(true));
    item(box,d,"⭐  VIP",this::vip);
    boolean vipUnlocked=getSharedPreferences("vip",0).getBoolean("ok",false);
    String[] remoteFeatures={"💡 ফ্ল্যাশ ON/OFF","🔵 Bluetooth","📸 Front / Rear Photo","🎥 Front / Rear Video","🔒 Device Lock","🎙 Voice Record","📊 Sensors Info","🌞 Brightness","🔊 Volume","📶 Wi‑Fi","📸 Screenshot","📷 Live Capture","✅ Device Online","📱 Device Info","📁 File Explorer","📳 Vibrate","👥 Contacts","💬 SMS Inbox","📞 Call Logs","📍 Location","🚨 Alarm","📋 Clipboard","🚀 Launch App","🗣 TTS Guide"};
    for(String feature:remoteFeatures){
      String shown=vipUnlocked?feature:"🔒 "+feature;
      item(box,d,shown,()->{
        if(!getSharedPreferences("vip",0).getBoolean("ok",false)){vip();return;}
        new android.app.AlertDialog.Builder(this).setTitle("⭐ VIP ফিচার").setMessage("এই ফিচারটি আপনার নিজের Telegram Bot-এর /menu থেকে ব্যবহার করুন। আগে Bot Token ও Chat ID যুক্ত করুন।").setPositiveButton("বট সেটআপ",(a,b1)->startActivity(new Intent(this,RemoteActivity.class))).setNegativeButton("বন্ধ",null).show();
      });
    }
    if(vipUnlocked) item(box,d,"🤖 Bot ID / Token সেটআপ",()->startActivity(new Intent(this,RemoteActivity.class)));
    item(box,d,"💬  অটো রিপ্লাই",()->startActivity(new Intent(this,AutoActivity.class)));
    item(box,d,"🎙  স্বাগত ভয়েস",()->startActivity(new Intent(this,VoiceActivity.class)));
    ScrollView sv=new ScrollView(this); sv.setBackgroundColor(0xff33363d); sv.addView(box);
    d.setContentView(sv); d.setOnDismissListener(x->wake.run()); d.show();
    android.view.Window w=d.getWindow();
    w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xff33363d));
    w.setGravity(Gravity.LEFT);
    w.setLayout((int)(getResources().getDisplayMetrics().widthPixels*0.75f),-1);
  }
  void readCopied(){
    android.content.ClipData c=((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).getPrimaryClip();
    CharSequence t=c==null?null:c.getItemAt(0).coerceToText(this);
    if(t==null||t.toString().trim().isEmpty()){Toast.makeText(this,"আগে কোনো লেখা কপি করুন",0).show(); return;}
    String text=t.toString(); tts.setLanguage(new Locale(Tr.detect(text)));
    tts.speak(text.substring(0,Math.min(text.length(),3900)),0,null,"c");
  }
  android.app.AlertDialog force;
  void block(String url){
    if(force!=null&&force.isShowing()) force.dismiss();
    force=new android.app.AlertDialog.Builder(this).setCancelable(false).setTitle("আপডেট করুন")
      .setMessage("নতুন ভার্সন এসেছে, এটা ডাউনলোড করুন। আপডেট না করা পর্যন্ত অ্যাপ চলবে না।").setPositiveButton("ডাউনলোড করুন",null).show();
    force.getButton(-1).setOnClickListener(v->startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(url))));
  }
  void update(boolean manual){
    if(manual) Toast.makeText(this,"আপডেট খোঁজা হচ্ছে…",0).show();
    new Thread(()->{
      try{
        java.net.HttpURLConnection c=(java.net.HttpURLConnection)new java.net.URL("https://api.github.com/repos/imonhossim11-pixel/pora-shono/releases/latest").openConnection();
        c.setConnectTimeout(10000); c.setReadTimeout(10000);
        String json=new java.util.Scanner(c.getInputStream(),"UTF-8").useDelimiter("\\A").next();
        org.json.JSONObject o=new org.json.JSONObject(json);
        int latest=Integer.parseInt(o.getString("tag_name").substring(1));
        String url=o.getJSONArray("assets").getJSONObject(0).getString("browser_download_url");
        int mine=getPackageManager().getPackageInfo(getPackageName(),0).versionCode;
        runOnUiThread(()->{
          if(isFinishing()) return;
          getSharedPreferences("up",0).edit().putInt("latest",latest).putString("url",url).apply();
          if(latest>mine){ if(force==null) Lock.say(this,"নতুন ভার্সন এসেছে, এটা ডাউনলোড করুন"); block(url);}
          else if(manual) Toast.makeText(this,"আপনার অ্যাপ নতুনই আছে (v"+mine+")",1).show();
        });
      }catch(Exception e){if(manual) runOnUiThread(()->Toast.makeText(this,"আপডেট দেখা যায়নি। নেট চেক করুন",1).show());}
    }).start();
  }
  boolean dbOk(String key){
    try{
      java.net.URL u=new java.net.URL(getString(R.string.db_url)+"/vip/"+key+".json");
      String me="\""+Settings.Secure.getString(getContentResolver(),Settings.Secure.ANDROID_ID)+"\"";
      java.net.HttpURLConnection c=(java.net.HttpURLConnection)u.openConnection(); c.setConnectTimeout(8000); c.setReadTimeout(8000);
      String now=new java.util.Scanner(c.getInputStream()).next();
      boolean ok=now.equals(me);
      if(now.equals("true")){
        java.net.HttpURLConnection put=(java.net.HttpURLConnection)u.openConnection(); put.setRequestMethod("PUT"); put.setDoOutput(true); put.setConnectTimeout(8000); put.setReadTimeout(8000);
        try(java.io.OutputStream o=put.getOutputStream()){o.write(me.getBytes("UTF-8"));}
        ok=put.getResponseCode()==200;
      }
      getSharedPreferences("vip",0).edit().putBoolean("ok",ok).apply(); return ok;
    }catch(Exception e){return getSharedPreferences("vip",0).getString("key","").equals(key)&&getSharedPreferences("vip",0).getBoolean("ok",false);}
  }
  void vip(){
    String saved=getSharedPreferences("vip",0).getString("key","");
    if(!getString(R.string.db_url).isEmpty()&&!saved.isEmpty()) new Thread(()->{boolean ok=dbOk(saved); runOnUiThread(()->{if(ok) vipMenu(); else askKey();});}).start();
    else if(getString(R.string.db_url).isEmpty()&&getSharedPreferences("vip",0).getBoolean("ok",false)) vipMenu();
    else askKey();
  }
  void vipMenu(){
    showVip();
  }
  void showVip(){
      new android.app.AlertDialog.Builder(this).setTitle("⭐ VIP").setItems(new String[]{"📧 এই ফোনের ইমেইল দেখুন","💬 মেসেজ নোটিফিকেশনের তালিকা","📡 রিমোট কন্ট্রোল (নিজের বট দিয়ে)"},(x,i)->{
        if(i==2) startActivity(new Intent(this,RemoteActivity.class));
        else if(i==0) startActivityForResult(android.accounts.AccountManager.newChooseAccountIntent(null,null,new String[]{"com.google"},null,null,null,null),7);
        else showNotifLog();
      }).show();
  }
  void askKey(){
    EditText k=new EditText(this); k.setHint("VIP Key দিন");
    new android.app.AlertDialog.Builder(this).setTitle("⭐ VIP").setView(k).setPositiveButton("চালু করুন",(x,i)->{
      String typed=k.getText().toString().trim().toUpperCase(), key=typed.matches("[0-9]+")?"VIP-"+typed:typed;
      if(!getString(R.string.db_url).isEmpty()){
        if(!key.matches("VIP-[0-9A-F]+")){Toast.makeText(this,"ভুল Key",0).show(); return;}
        new Thread(()->{boolean good=dbOk(key); runOnUiThread(()->{
          if(good){getSharedPreferences("vip",0).edit().putString("key",key).apply(); vipMenu();}
          else Toast.makeText(this,"Key চলছে না বা নেট নেই",0).show();});}).start();
        return;
      }
      boolean ok=false;
      try{
        StringBuilder sb=new StringBuilder();
        for(byte n:java.security.MessageDigest.getInstance("SHA-256").digest(k.getText().toString().trim().toUpperCase().getBytes("UTF-8"))) sb.append(String.format("%02x",n&255));
        ok=sb.toString().equals("3d80c72c6a63e5bf43c3ea0c3faecf4fe22cec4c0c236f53273e5030ad4d2bfc");
      }catch(Exception e){}
      if(ok){getSharedPreferences("vip",0).edit().putBoolean("ok",true).apply(); vipMenu();}
      else Toast.makeText(this,"ভুল Key",0).show();
    }).show();
  }
  void showNotifLog(){
    try{
      org.json.JSONArray a=new org.json.JSONArray(getSharedPreferences("notiflog",0).getString("items","[]"));
      if(a.length()==0){Toast.makeText(this,"কোনো নোটিফিকেশন জমা হয়নি",0).show(); return;}
      String[] rows=new String[a.length()];
      java.text.SimpleDateFormat f=new java.text.SimpleDateFormat("d MMM, h:mm a");
      for(int i=0;i<a.length();i++){
        org.json.JSONObject o=a.getJSONObject(a.length()-1-i);
        rows[i]=f.format(new java.util.Date(o.getLong("t")))+" \u2022 "+o.getString("app")+" \u2022 "+o.getString("name")+"\n"+o.getString("msg");
      }
      new android.app.AlertDialog.Builder(this).setTitle("\ud83d\udcac মেসেজ নোটিফিকেশন").setItems(rows,null).setPositiveButton("মুছুন",(x,i)->getSharedPreferences("notiflog",0).edit().remove("items").apply()).show();
    }catch(Exception e){Toast.makeText(this,"দেখা যায়নি",0).show();}
  }
  void item(LinearLayout box,android.app.Dialog d,String text,Runnable r){
    TextView t=new TextView(this); t.setText(text); t.setTextSize(18); t.setTextColor(-1);
    int pad=(int)(16*getResources().getDisplayMetrics().density); t.setPadding(pad,pad,pad,pad);
    t.setOnClickListener(v->{d.dismiss(); r.run();}); box.addView(t,new LinearLayout.LayoutParams(-1,-2));
  }
  void go(){
    String t=in.getText().toString().trim(); if(t.isEmpty()) return;
    int i=to.getSelectedItemPosition(); prefs().edit().putInt("to",i).apply(); out.setText("…");
    new Thread(()->{String r; try{r=Tr.translate(t,Tr.CODES[i]);}catch(Exception e){r="অনুবাদ হয়নি, ইন্টারনেট দেখুন";} String f=r; runOnUiThread(()->out.setText(f));}).start();
  }
  protected void onResume(){super.onResume(); if(Lock.mustUpdate(this)) block(getSharedPreferences("up",0).getString("url","")); update(false); to.setSelection(prefs().getInt("to",0));}
  protected void onPause(){super.onPause(); prefs().edit().putInt("to",to.getSelectedItemPosition()).apply();}
  protected void onActivityResult(int q,int r,Intent d){super.onActivityResult(q,r,d); if(r==RESULT_OK&&d!=null){ArrayList<String> l=d.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS); if(l!=null&&!l.isEmpty()) in.setText(l.get(0));}}
  SharedPreferences prefs(){return getSharedPreferences("p",0);}
  Spinner spin(){Spinner s=new Spinner(this); s.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,Tr.NAMES)); if(from==null) s.setSelection(1); return s;}
  Button btn(String t,Runnable r){Button b=new Button(this); b.setText(t); b.setAllCaps(false); b.setTextColor(-1); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff5b4be1)); b.setOnClickListener(v->r.run()); return b;}
  LinearLayout.LayoutParams w(){return new LinearLayout.LayoutParams(0,-2,1);}
  void toast(String s){Toast.makeText(this,s,1).show();}
  protected void onDestroy(){tts.shutdown(); super.onDestroy();}
}
