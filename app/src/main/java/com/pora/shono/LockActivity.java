package com.pora.shono;
import android.app.Activity; import android.app.admin.DevicePolicyManager; import android.content.*; import android.content.pm.ResolveInfo; import android.os.Bundle; import android.widget.*; import java.util.*;
public class LockActivity extends Activity {
  LinearLayout box;
  protected void onCreate(Bundle b){
    super.onCreate(b);
    box=new LinearLayout(this); box.setOrientation(1); box.setPadding(40,40,40,40);
    ScrollView sv=new ScrollView(this); sv.addView(box); setContentView(sv);
    boolean fresh=Lock.prefs(this).getString("pin","").isEmpty();
    EditText pin=new EditText(this); pin.setInputType(18); pin.setHint(fresh?"নতুন PIN দিন (কমপক্ষে ৪ সংখ্যা)":"আপনার PIN দিন"); box.addView(pin);
    button(fresh?"PIN সেট করুন":"খুলুন",()->{
      String s=pin.getText().toString();
      if(fresh){ if(s.length()<4){pin.setError("৪ সংখ্যা দিন"); return;} Lock.prefs(this).edit().putString("pin",Lock.hash(s)).apply(); }
      else if(!Lock.check(this,s)){pin.setError("ভুল PIN"); return;}
      show();
    });
  }
  void button(String t,Runnable r){Button x=new Button(this); x.setText(t); x.setOnClickListener(v->r.run()); box.addView(x);}
  void show(){
    box.removeAllViews();
    ComponentName admin=new ComponentName(this,AdminReceiver.class);
    button("ডিলিট করতে PIN চাই (Settings লক হবে)",()->{
      Set<String> a=new HashSet<>(Lock.prefs(this).getStringSet("apps",new HashSet<>()));
      a.add("com.android.settings"); Lock.prefs(this).edit().putStringSet("apps",a).apply(); show();
      startActivity(new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN,admin));
    });
    button(Lock.hasVip(this)?"ভিআইপি":"ভিআইপি কোড সেট করুন",()->{
      EditText v=new EditText(this); v.setHint(Lock.hasVip(this)?"ভিআইপি কোড দিন":"নতুন ভিআইপি কোড (কমপক্ষে ৪ সংখ্যা)"); v.setInputType(18);
      new android.app.AlertDialog.Builder(this).setTitle("ভিআইপি").setView(v)
        .setPositiveButton(Lock.hasVip(this)?"সুরক্ষা বন্ধ করুন":"সেট করুন",(d,i)->{
          String code=v.getText().toString();
          if(!Lock.hasVip(this)){
            if(code.length()<4){Toast.makeText(this,"৪ সংখ্যার কম না",0).show(); return;}
            Lock.setVip(this,code); Toast.makeText(this,"ভিআইপি কোড সেট হলো",0).show();
          } else if(Lock.checkVip(this,code)){
            ((DevicePolicyManager)getSystemService(DEVICE_POLICY_SERVICE)).removeActiveAdmin(admin);
            Lock.prefs(this).edit().remove("apps").apply();
            Toast.makeText(this,"ভিআইপি কোড মিলেছে, সুরক্ষা ও লক তালিকা পুরো বন্ধ হয়েছে",0).show();
          } else Toast.makeText(this,"ভুল কোড",0).show();
        }).setNegativeButton("বাতিল",null).show();
    });
    button("লকের জন্য Accessibility চালু করুন",()->startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));
    Set<String> locked=new HashSet<>(Lock.prefs(this).getStringSet("apps",new HashSet<>()));
    Set<String> done=new HashSet<>(); done.add(getPackageName());
    for(ResolveInfo r:getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
      String pkg=r.activityInfo.packageName; if(!done.add(pkg)) continue;
      CheckBox c=new CheckBox(this); c.setText(r.loadLabel(getPackageManager())); c.setChecked(locked.contains(pkg));
      c.setOnCheckedChangeListener((v,on)->{if(on) locked.add(pkg); else locked.remove(pkg); Lock.prefs(this).edit().putStringSet("apps",new HashSet<>(locked)).apply();});
      box.addView(c);
    }
  }
}
