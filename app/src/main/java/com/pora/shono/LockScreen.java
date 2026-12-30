package com.pora.shono;
import android.app.Activity; import android.content.Intent; import android.os.Bundle; import android.view.Gravity; import android.widget.*;
public class LockScreen extends Activity {
  protected void onCreate(Bundle b){
    super.onCreate(b);
    String target=getIntent().getStringExtra("pkg");
    LinearLayout box=new LinearLayout(this); box.setOrientation(1); box.setGravity(Gravity.CENTER); box.setPadding(60,60,60,60);
    TextView icon=new TextView(this); icon.setText("🔒"); icon.setTextSize(72); icon.setGravity(Gravity.CENTER); box.addView(icon);
    EditText pin=new EditText(this); pin.setHint(getIntent().getBooleanExtra("uninstall",false)?"অ্যাপস সিক্রেট পাসওয়ার্ডটি দিন":"PIN দিন"); pin.setInputType(18); box.addView(pin,-1,-2);
    Button open=new Button(this); open.setText("খুলুন"); box.addView(open,-1,-2);
    open.setOnClickListener(v->{
      if(!Lock.check(this,pin.getText().toString())){pin.setError("ভুল পাসওয়ার্ড"); return;}
      if(getIntent().getBooleanExtra("uninstall",false)){
        Lock.allowUntil=android.os.SystemClock.elapsedRealtime()+60000;
        Toast.makeText(this,"১ মিনিটের মধ্যে আবার Uninstall চাপুন",1).show(); finish(); return;
      }
      Lock.unlocked=target; Lock.welcome(this); finish();
    });
    setContentView(box);
    icon.setScaleX(0); icon.setScaleY(0); icon.animate().scaleX(1).scaleY(1).rotationBy(360).setDuration(700);
  }
  public void onBackPressed(){startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)); finish();}
}
