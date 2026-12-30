package com.pora.shono;
import android.app.Activity; import android.content.Intent; import android.os.Bundle; import android.view.Gravity; import android.widget.*;
public class LockScreen extends Activity {
  protected void onCreate(Bundle b){
    super.onCreate(b);
    String target=getIntent().getStringExtra("pkg");
    LinearLayout box=new LinearLayout(this); box.setOrientation(1); box.setGravity(Gravity.CENTER); box.setPadding(60,60,60,60);
    TextView icon=new TextView(this); icon.setText("🔒"); icon.setTextSize(72); icon.setGravity(Gravity.CENTER); box.addView(icon);
    int len=Lock.prefs(this).getInt("len",0); PinBox pin=new PinBox(this,len); TextView ask=new TextView(this); ask.setText(getIntent().getBooleanExtra("uninstall",false)?"অ্যাপস সিক্রেট পাসওয়ার্ডটি দিন":"PIN দিন"); ask.setTextSize(20); ask.setGravity(Gravity.CENTER); box.addView(ask); box.addView(pin,-1,-2);
    Button open=new Button(this); open.setText("খুলুন"); box.addView(open,-1,-2);
    Runnable done=()->{
      if(getIntent().getBooleanExtra("uninstall",false)){
        Lock.allowUntil=android.os.SystemClock.elapsedRealtime()+60000;
        Toast.makeText(this,"১ মিনিটের মধ্যে আবার Uninstall চাপুন",1).show(); finish(); return;
      }
      Lock.unlocked=target; Lock.welcome(this); finish();
    };
    open.setOnClickListener(v->{
      if(!Lock.check(this,pin.getText().toString())){pin.setError("ভুল পাসওয়ার্ড"); pin.setText(""); return;}
      done.run();
    });
    pin.addTextChangedListener(new android.text.TextWatcher(){
      public void beforeTextChanged(CharSequence c,int a,int b,int d){} public void onTextChanged(CharSequence c,int a,int b,int d){}
      public void afterTextChanged(android.text.Editable t){if(len>0&&t.length()==len) open.performClick();}
    });
    Lock.finger(this,done);
    setContentView(box);
    icon.setScaleX(0); icon.setScaleY(0); icon.animate().scaleX(1).scaleY(1).rotationBy(360).setDuration(700);
  }
  public void onBackPressed(){startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)); finish();}
}
