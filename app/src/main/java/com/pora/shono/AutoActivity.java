package com.pora.shono;
import android.app.Activity; import android.content.*; import android.os.Bundle; import android.provider.Settings; import android.widget.*;
public class AutoActivity extends Activity {
  EditText url,key,model,rule; Switch on; LinearLayout root; SharedPreferences p;
  public void onCreate(Bundle b){
    super.onCreate(b); p=getSharedPreferences("auto",0);
    root=new LinearLayout(this); root.setOrientation(1); root.setPadding(32,32,32,32);
    on=new Switch(this); on.setText("অটো রিপ্লাই চালু"); on.setChecked(p.getBoolean("on",false)); root.addView(on);
    url=field("API URL (OpenAI-compatible)","url","https://generativelanguage.googleapis.com/v1beta/openai/chat/completions");
    key=field("API Key","key",""); key.setInputType(129);
    model=field("Model-এর নাম","model","");
    rule=field("কীভাবে উত্তর দেবে / API ছাড়া স্থির মেসেজ","rule","ভদ্রভাবে বাংলায় ছোট উত্তর দাও।");
    button("সেভ করুন",()->{save(); Toast.makeText(this,"সেভ হয়েছে",0).show();});
    button("নোটিফিকেশন অনুমতি দিন",()->startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
    ScrollView s=new ScrollView(this); s.setFitsSystemWindows(true); s.addView(root); setContentView(s);
  }
  EditText field(String label,String k,String def){TextView t=new TextView(this); t.setText(label); root.addView(t); EditText e=new EditText(this); e.setText(p.getString(k,def)); root.addView(e); return e;}
  void button(String t,Runnable r){Button b=new Button(this); b.setText(t); b.setOnClickListener(v->r.run()); root.addView(b);}
  void save(){p.edit().putBoolean("on",on.isChecked()).putString("url",url.getText().toString().trim()).putString("key",key.getText().toString().trim()).putString("model",model.getText().toString().trim()).putString("rule",rule.getText().toString()).apply();}
  protected void onPause(){super.onPause(); save();}
}
