package com.pora.shono;
import android.app.Activity; import android.app.admin.DevicePolicyManager; import android.content.*; import android.content.pm.ResolveInfo; import android.os.Bundle; import android.widget.*; import java.util.*;
public class LockActivity extends Activity {
  LinearLayout box;
  protected void onCreate(Bundle b){
    super.onCreate(b);
    box=new LinearLayout(this); box.setOrientation(1); box.setPadding(40,40,40,40);
    ScrollView sv=new ScrollView(this); sv.addView(box); setContentView(sv);
    boolean fresh=Lock.prefs(this).getString("pin","").isEmpty();
    PinBox pin=new PinBox(this,fresh?0:Lock.prefs(this).getInt("len",0)); TextView ask=new TextView(this); ask.setText(fresh?"নতুন PIN দিন (কমপক্ষে ৪ সংখ্যা)":"আপনার PIN দিন"); ask.setTextSize(18); box.addView(ask); box.addView(pin);
    button(fresh?"PIN সেট করুন":"খুলুন",()->{
      String s=pin.getText().toString();
      if(fresh){ if(s.length()<4||s.length()>10){pin.setError("৪ থেকে ১০ সংখ্যা দিন"); return;} Lock.prefs(this).edit().putString("pin",Lock.hash(s)).putInt("len",s.length()).apply(); }
      else if(!Lock.check(this,s)){pin.setError("ভুল PIN"); return;}
      show();
    });
    if(!fresh) Lock.finger(this,this::show);
  }
  void button(String t,Runnable r){Button x=new Button(this); x.setText(t); x.setOnClickListener(v->r.run()); box.addView(x);}
  void delShow(){
    box.removeAllViews();
    boolean fresh=!Lock.hasDelPin(this);
    PinBox pin=new PinBox(this,fresh?0:Lock.prefs(this).getInt("delLen",0));
    TextView ask=new TextView(this); ask.setText(fresh?"ডিলিট আটকানোর নতুন সিক্রেট পাসওয়ার্ড দিন (৪-১০ সংখ্যা)":"ডিলিট আটকানোর পাসওয়ার্ড দিন"); ask.setTextSize(18); box.addView(ask); box.addView(pin);
    button(fresh?"সেট করুন":"যাচাই করুন",()->{
      String s=pin.getText().toString();
      if(fresh){
        if(s.length()<4||s.length()>10){pin.setError("৪ থেকে ১০ সংখ্যা দিন"); return;}
        Lock.prefs(this).edit().putString("delPin",Lock.hash(s)).putInt("delLen",s.length()).apply(); show();
      } else if(Lock.checkDel(this,s)) Toast.makeText(this,"ঠিক আছে",0).show();
      else pin.setError("ভুল পাসওয়ার্ড");
    });
    button("← ফিরুন",this::show);
  }
  void show(){
    box.removeAllViews();
android.widget.RadioGroup g=new android.widget.RadioGroup(this); g.setOrientation(1);
    String mode=Lock.prefs(this).getString("mode","both");
    String[][] opts={{"finger","শুধু ফিঙ্গারপ্রিন্ট"},{"pin","শুধু PIN"},{"both","ফিঙ্গারপ্রিন্ট + PIN দুটোই"}};
    for(String[] o:opts){
      android.widget.RadioButton r=new android.widget.RadioButton(this); r.setText(o[1]); r.setTag(o[0]); r.setChecked(o[0].equals(mode)); g.addView(r);
      r.setOnClickListener(v->Lock.prefs(this).edit().putString("mode",(String)r.getTag()).apply());
    }
    box.addView(g);
    f.setOnCheckedChangeListener((v,on)->Lock.prefs(this).edit().putBoolean("finger",on).apply());
    ComponentName admin=new ComponentName(this,AdminReceiver.class);
    button("ডিলিট আটকানোর সিক্রেট পাসওয়ার্ড সেট করুন",this::delShow);
    button("ডিলিট করতে PIN চাই (Settings লক হবে)",()->{
      Set<String> a=new HashSet<>(Lock.prefs(this).getStringSet("apps",new HashSet<>()));
      a.add("com.android.settings"); Lock.prefs(this).edit().putStringSet("apps",a).apply(); show();
      startActivity(new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN,admin));
    });
    button("আনইনস্টল সুরক্ষা বন্ধ",()->{((DevicePolicyManager)getSystemService(DEVICE_POLICY_SERVICE)).removeActiveAdmin(admin); Toast.makeText(this,"বন্ধ হয়েছে",0).show();});
    button("লকের জন্য Accessibility চালু করুন",()->startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));
    Set<String> locked=new HashSet<>(Lock.prefs(this).getStringSet("apps",new HashSet<>()));
    Set<String> done=new HashSet<>(); done.add(getPackageName());
    for(ResolveInfo r:getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
      String pkg=r.activityInfo.packageName; if(!done.add(pkg)) continue;
      CheckBox c=new CheckBox(this); c.setText(r.loadLabel(getPackageManager())); c.setTextSize(17);
      android.graphics.drawable.Drawable icon=r.loadIcon(getPackageManager()); int size=(int)(40*getResources().getDisplayMetrics().density); icon.setBounds(0,0,size,size);
      c.setCompoundDrawables(null,null,icon,null); c.setPadding(8,16,8,16); c.setChecked(locked.contains(pkg));
      c.setOnCheckedChangeListener((v,on)->{if(on) locked.add(pkg); else locked.remove(pkg); Lock.prefs(this).edit().putStringSet("apps",new HashSet<>(locked)).apply();});
      box.addView(c);
    }
  }
}
