package com.pora.shono;
import android.app.Activity; import android.content.*; import android.os.Bundle; import android.view.View; import android.widget.*;
import java.net.*; import java.io.*; import java.util.Scanner; import org.json.JSONObject;

public class RemoteActivity extends Activity {
  SharedPreferences p; EditText token, chatId; TextView status; Button connect, off;

  protected void onCreate(Bundle b){
    super.onCreate(b); p=getSharedPreferences("remote",0);
    LinearLayout box=new LinearLayout(this); box.setOrientation(1); box.setPadding(40,40,40,40);
    box.setBackgroundColor(0xfff3f1ff);

    TextView title=new TextView(this); title.setText("🤖 Telegram Bot কানেক্ট"); title.setTextSize(23); title.setTextColor(0xff222222); box.addView(title);
    TextView info=new TextView(this); info.setText("নিজের Telegram Bot Token ও নিজের Chat ID দিন। সংযোগ হলে শুধু এই ফোনের মালিকের অনুমোদিত কমান্ড গ্রহণ করা হবে।"); info.setTextSize(15); box.addView(info);

    token=new EditText(this); token.setSingleLine(true); token.setHint("Bot Token দিন"); token.setInputType( android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD ); box.addView(token);
    chatId=new EditText(this); chatId.setSingleLine(true); chatId.setHint("Bot ID / Chat ID দিন"); chatId.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED); box.addView(chatId);

    connect=new Button(this); connect.setText("সাবমিট করে কানেক্ট করুন"); box.addView(connect);
    off=new Button(this); off.setText("বট সংযোগ বন্ধ করুন"); box.addView(off);
    status=new TextView(this); status.setTextSize(16); box.addView(status);
    setContentView(box);

    // Keep credentials on this device only; never embed a real token in source code.
    connect.setOnClickListener(v->connectBot());
    off.setOnClickListener(v->{stopService(new Intent(this,RemoteService.class)); p.edit().remove("token").remove("owner").apply(); status.setText("বট সংযোগ বন্ধ হয়েছে।");});
  }

  void connectBot(){
    String tk=token.getText().toString().trim();
    String id=chatId.getText().toString().trim();
    if(tk.isEmpty()){token.setError("Bot Token দিন"); return;}
    if(!id.matches("-?[0-9]{5,20}")){chatId.setError("সঠিক Telegram Chat ID দিন"); return;}
    connect.setEnabled(false); status.setText("Telegram Bot যাচাই করা হচ্ছে…");
    new Thread(()->{
      try{
        HttpURLConnection c=(HttpURLConnection)new URL("https://api.telegram.org/bot"+tk+"/getMe").openConnection();
        c.setConnectTimeout(10000); c.setReadTimeout(10000);
        int code=c.getResponseCode();
        InputStream stream=(code>=200&&code<300)?c.getInputStream():c.getErrorStream();
        String json=new Scanner(stream,"UTF-8").useDelimiter("\\A").next();
        JSONObject result=new JSONObject(json);
        if(!result.optBoolean("ok",false)) throw new Exception("Token সঠিক নয়");
        long owner=Long.parseLong(id);
        p.edit().putString("token",tk).putLong("owner",owner).apply();
        runOnUiThread(()->{
          stopService(new Intent(this,RemoteService.class));
          startForegroundService(new Intent(this,RemoteService.class));
          status.setText("✅ Bot Token যাচাই হয়েছে এবং সংযোগ চালু হয়েছে। Telegram-এ আপনার বট খুলে /menu পাঠান।");
          connect.setEnabled(true);
        });
      }catch(Exception e){
        runOnUiThread(()->{status.setText("সংযোগ হয়নি: Token ও Chat ID পরীক্ষা করুন।"); connect.setEnabled(true);});
      }
    }).start();
  }
}
