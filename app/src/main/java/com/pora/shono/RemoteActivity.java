package com.pora.shono;
import android.app.Activity; import android.content.*; import android.os.Bundle; import android.widget.*;
public class RemoteActivity extends Activity {
  SharedPreferences p; EditText token; TextView status;
  protected void onCreate(Bundle b){
    super.onCreate(b); p=getSharedPreferences("remote",0);
    LinearLayout box=new LinearLayout(this); box.setOrientation(1); box.setPadding(40,40,40,40);
TextView t=new TextView(this); t.setText("আপনি এসব বাটন কন্ট্রোল করতে চাইলে টেলিগ্রাম থেকে আপনার বানানো বটের টোকেন দিন। এই বট দিয়ে শুধু আপনার এই ফোনটাই নিয়ন্ত্রণ হবে, অন্য কারো ফোন নয়।"); box.addView(t);
    token=new EditText(this); token.setText(p.getString("token","")); box.addView(token);
    Button on=new Button(this); on.setText("চালু করুন"); box.addView(on);
    Button off=new Button(this); off.setText("বন্ধ করুন"); box.addView(off);
    status=new TextView(this); box.addView(status); setContentView(box);
    on.setOnClickListener(v->{
      String tk=token.getText().toString().trim();
      if(tk.isEmpty()){Toast.makeText(this,"টোকেন দিন",0).show(); return;}
      p.edit().putString("token",tk).remove("owner").apply();
      startForegroundService(new Intent(this,RemoteService.class));
      status.setText("চালু হয়েছে। Telegram-এ বটকে /start লিখুন।");
    });
    off.setOnClickListener(v->{stopService(new Intent(this,RemoteService.class)); status.setText("বন্ধ হয়েছে");});
  }
}
