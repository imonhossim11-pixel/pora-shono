package com.pora.shono;
import android.app.Activity; import android.content.*; import android.graphics.drawable.GradientDrawable; import android.net.Uri; import android.os.Bundle; import android.widget.*;
public class VoiceActivity extends Activity {
  public void onCreate(Bundle b){
    super.onCreate(b); SharedPreferences p=getSharedPreferences("auto",0);
    LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(48,48,48,48);
    TextView title=new TextView(this); title.setText("🎙 স্বাগত ভয়েস"); title.setTextSize(26); title.setTextColor(-1); root.addView(title);
    Switch on=new Switch(this); on.setText("প্রথম মেসেজে পাঠাও"); on.setTextColor(-1); on.setChecked(p.getBoolean("voiceOn",false)); root.addView(on);
    String[][] opts={{"voiceReply","কেউ ভয়েস দিলে আমার ভয়েস লিংক পাঠাও"},{"voiceAll","প্রতিটা উত্তরের সাথে ভয়েস লিংক পাঠাও"}};
    for(String[] o:opts){
      Switch w=new Switch(this); w.setText(o[1]); w.setTextColor(-1); w.setChecked(p.getBoolean(o[0],o[0].equals("voiceReply"))); add(root,w);
      w.setOnCheckedChangeListener((v,c)->p.edit().putBoolean(o[0],c).apply());
    }
    EditText hello=box(root,"স্বাগত লেখা",p.getString("hello","আসসালামু আলাইকুম, আমার ভয়েসটি শুনুন:"));
    EditText link=box(root,"ভয়েসের Google Drive লিংক",p.getString("voice",""));
    button(root,"সেভ করুন",()->{p.edit().putBoolean("voiceOn",on.isChecked()).putString("hello",hello.getText().toString()).putString("voice",link.getText().toString().trim()).apply(); Toast.makeText(this,"সেভ হয়েছে",0).show();});
    button(root,"▶ লিংক পরীক্ষা",()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(link.getText().toString().trim())));}catch(Exception e){Toast.makeText(this,"লিংক ঠিক নেই",0).show();}});
    button(root,"সবাইকে আবার নতুন ধরো",()->p.edit().remove("greeted").apply());
    ScrollView s=new ScrollView(this); s.setFillViewport(true); s.setFitsSystemWindows(true);
    s.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff5b4be1,0xff12b5a5})); s.addView(root); setContentView(s);
  }
  GradientDrawable round(int color){GradientDrawable g=new GradientDrawable(); g.setColor(color); g.setCornerRadius(36); return g;}
  void add(LinearLayout root,android.view.View v){LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2); l.topMargin=28; root.addView(v,l);}
  EditText box(LinearLayout root,String hint,String value){EditText e=new EditText(this); e.setHint(hint); e.setText(value); e.setTextColor(0xff222222); e.setHintTextColor(0xff777777); e.setBackground(round(-1)); e.setPadding(36,36,36,36); add(root,e); return e;}
  void button(LinearLayout root,String t,Runnable r){Button b=new Button(this); b.setText(t); b.setAllCaps(false); b.setTextColor(0xff5b4be1); b.setBackground(round(-1)); b.setOnClickListener(v->r.run()); add(root,b);}
}
