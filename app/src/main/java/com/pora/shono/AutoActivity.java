package com.pora.shono;
import android.app.Activity; import android.content.*; import android.os.Bundle; import android.provider.Settings; import android.widget.*;
public class AutoActivity extends Activity {
  final java.util.Map<String,EditText> more=new java.util.HashMap<>();
  TextView status,history; EditText me; EditText url,key,model,rule,only,own,fallback,missed; Spinner sp; int cur;
  static final String[][] AI={
    {"Google Gemini","https://generativelanguage.googleapis.com/v1beta/openai/chat/completions","https://aistudio.google.com/apikey"},
    {"OpenAI","https://api.openai.com/v1/chat/completions","https://platform.openai.com/api-keys"},
    {"Groq","https://api.groq.com/openai/v1/chat/completions","https://console.groq.com/keys"},
    {"OpenRouter","https://openrouter.ai/api/v1/chat/completions","https://openrouter.ai/keys"},
    {"DeepSeek","https://api.deepseek.com/chat/completions","https://platform.deepseek.com/api_keys"},
    {"অন্য API","",""}}; Switch on; LinearLayout root; SharedPreferences p;
  public void onCreate(Bundle b){
    super.onCreate(b); p=getSharedPreferences("auto",0);
    root=new LinearLayout(this); root.setOrientation(1); root.setPadding(32,32,32,32);
    on=new Switch(this); on.setText("অটো রিপ্লাই চালু"); on.setChecked(p.getBoolean("on",false)); root.addView(on);
    Switch ann=new Switch(this); ann.setText("মেসেজ এলে নাম বলে জানাবে"); ann.setChecked(p.getBoolean("announce",true)); root.addView(ann);
    ann.setOnCheckedChangeListener((v,c)->p.edit().putBoolean("announce",c).apply());
    for(String app:new String[]{"WhatsApp","Messenger","Telegram","imo"}){
      Switch c=new Switch(this); c.setText(app+" কল অটো কাটো"); c.setChecked(p.getBoolean("cut_"+app,p.getBoolean("callCut",false))); root.addView(c);
      c.setOnCheckedChangeListener((v,on2)->p.edit().putBoolean("cut_"+app,on2).apply());
    }
    cur=p.getInt("ai",0); sp=new Spinner(this); String[] names=new String[AI.length]; for(int i=0;i<AI.length;i++) names[i]=AI[i][0];
    sp.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names)); sp.setSelection(cur); root.addView(sp);
    button("API Key নিন (ওয়েবসাইট)",()->{if(AI[cur][2].isEmpty()) Toast.makeText(this,"আপনার API-র সাইটে যান",0).show(); else startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(AI[cur][2])));});
    url=field("API URL (OpenAI-compatible)","url","https://generativelanguage.googleapis.com/v1beta/openai/chat/completions");
    key=field("API Key ১","key",""); key.setInputType(129);
    for(String slot:new String[]{"key2","key3"}){
      EditText k=field(slot.equals("key2")?"API Key ২ (১ নম্বর শেষ হলে)":"API Key ৩ (২ নম্বর শেষ হলে)",slot,""); k.setInputType(129); more.put(slot,k);
    }
    model=field("Model-এর নাম","model","");
    rule=field("AI কীভাবে উত্তর দেবে (নির্দেশ)","rule","ভদ্রভাবে বাংলায় ছোট উত্তর দাও।");
    own=field("নিজের উত্তর: প্রতি লাইনে একটি, যেমন  দাম=দাম ৫০০ টাকা","own","");
    fallback=field("API Key না থাকলে বা AI ব্যর্থ হলে এই মেসেজ যাবে","fallback",ReplyService.BUSY);
    missed=field("কল না ধরলে এই মেসেজ যাবে (খালি = বন্ধ)","missed",ReplyService.MISSED);
    me=field("আপনার নাম","me","");
    only=field("যাদের উত্তর দেবে: আইডির নাম বা নম্বর, কমা দিয়ে (খালি = সবাই)","only","");
    sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
      public void onItemSelected(AdapterView<?> a,android.view.View v,int i,long id){
        if(i==cur) return; save(); cur=i;
        url.setText(p.getString("url_"+i,AI[i][1])); key.setText(p.getString("key_"+i,"")); model.setText(p.getString("model_"+i,""));
      }
      public void onNothingSelected(AdapterView<?> a){}
    });
    button("সেভ করুন",()->{save(); Toast.makeText(this,"সেভ হয়েছে",0).show();});
    button("নোটিফিকেশন অনুমতি দিন",()->startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
    button("উপেক্ষা তালিকা / আনব্লক",this::unblock);
    status=new TextView(this); status.setTextSize(16); status.setTextColor(0xffc62828); root.addView(status,0); onResume();
    button("অবস্থা রিফ্রেশ",this::onResume);
    button("তালিকা মুছুন",()->{p.edit().remove("log").apply(); onResume();});
    history=new TextView(this); history.setTextSize(15); root.addView(history); onResume();
    ScrollView s=new ScrollView(this); s.setFitsSystemWindows(true); s.addView(root); setContentView(s);
  }
  void unblock(){
    String all=p.getString("blocked","");
    if(all.isEmpty()){Toast.makeText(this,"তালিকা খালি",0).show(); return;}
    String[] names=all.split("\n");
    new android.app.AlertDialog.Builder(this).setTitle("যাকে আনব্লক করবেন তাকে চাপুন")
      .setItems(names,(dlg,i)->p.edit().putString("blocked",("\n"+p.getString("blocked","")).replace("\n"+names[i]+"\n","\n").substring(1)).apply()).show();
  }
  EditText field(String label,String k,String def){TextView t=new TextView(this); t.setText(label); root.addView(t); EditText e=new EditText(this); e.setText(p.getString(k,def)); root.addView(e); return e;}
  void button(String t,Runnable r){Button b=new Button(this); b.setText(t); b.setOnClickListener(v->r.run()); root.addView(b);}
  void save(){for(String slot:more.keySet()) p.edit().putString(slot,more.get(slot).getText().toString().trim()).apply(); p.edit().putBoolean("on",on.isChecked()).putString("url",url.getText().toString().trim()).putString("key",key.getText().toString().trim()).putString("model",model.getText().toString().trim()).putString("me",me.getText().toString().trim()).putString("rule",rule.getText().toString()).putString("only",only.getText().toString()).putString("own",own.getText().toString()).putString("missed",missed.getText().toString().trim()).putString("fallback",fallback.getText().toString().trim()).putInt("ai",cur)
    .putString("url_"+cur,url.getText().toString().trim()).putString("key_"+cur,key.getText().toString().trim()).putString("model_"+cur,model.getText().toString().trim()).apply();}
  protected void onResume(){super.onResume(); if(history!=null) history.setText("কে কী মেসেজ দিয়েছে:\n\n"+p.getString("log","")); if(status!=null) status.setText("অবস্থা: "+p.getString("status","নোটিফিকেশন অনুমতি এখনো সংযুক্ত হয়নি")+"\nশেষ নোটিফিকেশন: "+p.getString("lastpkg","কিছু আসেনি"));}
  protected void onPause(){super.onPause(); save();}
}
