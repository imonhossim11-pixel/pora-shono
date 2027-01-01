package com.pora.shono;
import android.app.Activity; import android.content.*; import android.os.Bundle; import android.text.InputType; import android.widget.*; import java.net.*; import java.io.*; import java.util.Scanner; import org.json.JSONObject;

public class RemoteActivity extends Activity {
  SharedPreferences p; EditText token, chat; TextView status; Button showToken,showChat,connect;
  boolean tokenVisible=false,chatVisible=false;
  protected void onCreate(Bundle b){
    super.onCreate(b); p=getSharedPreferences("remote",0);
    LinearLayout box=new LinearLayout(this); box.setOrientation(1); box.setPadding(32,28,32,28);
    ScrollView scroll=new ScrollView(this); scroll.addView(box); setContentView(scroll);
    TextView h=new TextView(this); h.setText("🤖 Telegram Bot সেটিংস • v50"); h.setTextSize(23); box.addView(h);
    TextView note=new TextView(this); note.setText("নিজের বটের তথ্য দিন। Token ও Chat ID এই ফোনেই সংরক্ষিত হবে। কোনো গোপন চ্যাট/কল/রেকর্ডিং পাঠানো হয় না।"); box.addView(note);
    token=new EditText(this); token.setSingleLine(true); token.setHint("Telegram Bot Token"); token.setText(p.getString("token","")); token.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD); box.addView(token);
    showToken=new Button(this); showToken.setText("Token দেখান"); box.addView(showToken);
    chat=new EditText(this); chat.setSingleLine(true); chat.setHint("Telegram Chat ID"); if(p.contains("owner")) chat.setText(""+p.getLong("owner",0)); chat.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_SIGNED); box.addView(chat);
    showChat=new Button(this); showChat.setText("Chat ID দেখান"); box.addView(showChat);
    showToken.setOnClickListener(v->{tokenVisible=!tokenVisible; token.setInputType(tokenVisible?InputType.TYPE_CLASS_TEXT:InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD); token.setSelection(token.length()); showToken.setText(tokenVisible?"Token লুকান":"Token দেখান");});
    showChat.setOnClickListener(v->{chatVisible=!chatVisible; chat.setInputType(chatVisible?InputType.TYPE_CLASS_TEXT:InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_SIGNED); chat.setSelection(chat.length()); showChat.setText(chatVisible?"Chat ID লুকান":"Chat ID দেখান");});

    TextView perm=new TextView(this); perm.setText("যে ফিচারগুলো এই ফোনে সক্রিয় রাখতে চান সেগুলো নির্বাচন করুন:"); perm.setTextSize(17); box.addView(perm);
    String[][] choices={{"torch","ফ্ল্যাশ"},{"device","ব্যাটারি ও ডিভাইস তথ্য"},{"sensors","সেন্সর তথ্য"},{"location","লোকেশন"},{"sound","ভলিউম ও অ্যালার্ম"},{"vibrate","ভাইব্রেশন"},{"settings","Wi‑Fi ও Bluetooth সেটিংস"},{"tts","বাংলা TTS"}};
    for(String[] c:choices){CheckBox cb=new CheckBox(this); cb.setText(c[1]); cb.setChecked(p.getBoolean("allow_"+c[0],true)); cb.setOnCheckedChangeListener((v,on)->p.edit().putBoolean("allow_"+c[0],on).apply()); box.addView(cb);}
    connect=new Button(this); connect.setText("সাবমিট করে বট যাচাই ও চালু করুন"); box.addView(connect);
    Button stop=new Button(this); stop.setText("বট সংযোগ বন্ধ করুন"); box.addView(stop);
    status=new TextView(this); status.setTextSize(16); box.addView(status);
    connect.setOnClickListener(v->connectBot());
    stop.setOnClickListener(v->{stopService(new Intent(this,RemoteService.class)); p.edit().remove("token").remove("owner").apply(); token.setText(""); chat.setText(""); status.setText("বট সংযোগ বন্ধ হয়েছে।");});
  }
  void connectBot(){
    String tk=token.getText().toString().trim(), id=chat.getText().toString().trim();
    if(tk.isEmpty()){token.setError("Bot Token দিন");return;}
    if(!id.matches("-?[0-9]{5,20}")){chat.setError("সঠিক Chat ID দিন");return;}
    connect.setEnabled(false); status.setText("বট যাচাই হচ্ছে…");
    new Thread(()->{try{
      HttpURLConnection c=(HttpURLConnection)new URL("https://api.telegram.org/bot"+tk+"/getMe").openConnection(); c.setConnectTimeout(10000); c.setReadTimeout(10000);
      InputStream in=c.getResponseCode()<400?c.getInputStream():c.getErrorStream();
      JSONObject j=new JSONObject(new Scanner(in,"UTF-8").useDelimiter("\\A").next());
      if(!j.optBoolean("ok",false)) throw new Exception("Token সঠিক নয়");
      long owner=Long.parseLong(id);
      p.edit().putString("token",tk).putLong("owner",owner).apply();
      runOnUiThread(()->{stopService(new Intent(this,RemoteService.class)); startForegroundService(new Intent(this,RemoteService.class)); status.setText("✅ বট যাচাই হয়েছে। /menu পাঠিয়ে অনুমোদিত ফিচার ব্যবহার করুন।"); connect.setEnabled(true);});
    }catch(Exception e){runOnUiThread(()->{status.setText("সংযোগ হয়নি। Token ও Chat ID পরীক্ষা করুন।");connect.setEnabled(true);});}}).start();
  }
}
