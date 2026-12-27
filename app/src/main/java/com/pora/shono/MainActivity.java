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
    root.addView(btn("🔊 শোনো",()->{tts.setLanguage(new Locale(Tr.CODES[to.getSelectedItemPosition()])); tts.speak(out.getText(),0,null,"a");}));
    root.addView(btn("ভাসমান বাটন চালু করুন",()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
    root.addView(btn("অটো রিপ্লাই",()->startActivity(new Intent(this,AutoActivity.class))));
    root.addView(btn("🎙 স্বাগত ভয়েস",()->startActivity(new Intent(this,VoiceActivity.class))));
    setContentView(root);
  }
  void go(){
    String t=in.getText().toString().trim(); if(t.isEmpty()) return;
    int i=to.getSelectedItemPosition(); prefs().edit().putInt("to",i).apply(); out.setText("…");
    new Thread(()->{String r; try{r=Tr.translate(t,Tr.CODES[i]);}catch(Exception e){r="অনুবাদ হয়নি, ইন্টারনেট দেখুন";} String f=r; runOnUiThread(()->out.setText(f));}).start();
  }
  protected void onPause(){super.onPause(); prefs().edit().putInt("to",to.getSelectedItemPosition()).apply();}
  protected void onActivityResult(int q,int r,Intent d){super.onActivityResult(q,r,d); if(r==RESULT_OK&&d!=null){ArrayList<String> l=d.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS); if(l!=null&&!l.isEmpty()) in.setText(l.get(0));}}
  SharedPreferences prefs(){return getSharedPreferences("p",0);}
  Spinner spin(){Spinner s=new Spinner(this); s.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,Tr.NAMES)); if(from==null) s.setSelection(1); return s;}
  Button btn(String t,Runnable r){Button b=new Button(this); b.setText(t); b.setAllCaps(false); b.setTextColor(-1); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff5b4be1)); b.setOnClickListener(v->r.run()); return b;}
  LinearLayout.LayoutParams w(){return new LinearLayout.LayoutParams(0,-2,1);}
  void toast(String s){Toast.makeText(this,s,1).show();}
  protected void onDestroy(){tts.shutdown(); super.onDestroy();}
}
