package com.pora.admin;
import android.app.*; import android.os.Bundle; import android.widget.*; import java.io.*; import java.net.*; import java.util.*; import org.json.JSONObject;
public class AdminActivity extends Activity {
  LinearLayout box; EditText mail,pass; TextView out;
  String token;
  protected void onCreate(Bundle b){
    super.onCreate(b);
    box=new LinearLayout(this); box.setOrientation(1); box.setPadding(40,40,40,40);
    ScrollView sv=new ScrollView(this); sv.addView(box); setContentView(sv);
    loginPage();
  }
  void title(String t){TextView v=new TextView(this); v.setText(t); v.setTextSize(24); box.addView(v);}
  void output(){out=new TextView(this); out.setTextSize(18); out.setTextIsSelectable(true); box.addView(out);}
  static final String ADMIN="imonhossim22@gmail.com", KEY="AIzaSyDEfN7VGB97q5VRmAaiKI5-CdiiYyIMI8I", ROOT="https://bondhu-adbondhu-adda-sms-default-rtdb.firebaseio.com";
  void loginPage(){
    token=null; box.removeAllViews(); title("🔐 Admin লগইন");
    mail=field("Admin ইমেইল","mail"); pass=field("পাসওয়ার্ড",null); pass.setInputType(129);
    button("লগইন",()->auth("signInWithPassword",mail.getText().toString().trim(),pass.getText().toString()));
    button("নতুন অ্যাকাউন্ট রেজিস্টার",this::registerPage);
    button("পাসওয়ার্ড ভুলে গেছি",this::reset); output();
  }
  void registerPage(){
    box.removeAllViews(); title("📝 রেজিস্টার");
    EditText name=field("নাম",null), phone=field("ফোন নম্বর",null); phone.setInputType(3);
    mail=field("ইমেইল",null); pass=field("পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর)",null); pass.setInputType(129);
    button("রেজিস্টার",()->{
      if(name.getText().length()==0||phone.getText().length()==0||pass.getText().length()<6){out.setText("সব ঘর ঠিকমতো পূরণ করুন"); return;}
      getPreferences(0).edit().putString("name",name.getText().toString()).putString("phone",phone.getText().toString()).apply();
      auth("signUp",mail.getText().toString().trim(),pass.getText().toString());
    });
    button("← লগইনে ফিরুন",this::loginPage); output();
  }
  void auth(String action,String m,String p){
    if(!m.equalsIgnoreCase(ADMIN)){out.setText("এই ইমেইলের অনুমতি নেই"); return;}
    getPreferences(0).edit().putString("mail",m).apply();
    out.setText("অপেক্ষা করুন…");
    new Thread(()->{
      try{
        String body=new JSONObject().put("email",m).put("password",p).put("returnSecureToken",true).toString();
        String t=new JSONObject(http("POST","https://identitytoolkit.googleapis.com/v1/accounts:"+action+"?key="+KEY,body)).getString("idToken");
        runOnUiThread(()->{token=t; home(ROOT);});
      }catch(Exception e){runOnUiThread(()->out.setText(action.equals("signUp")?"রেজিস্টার হয়নি। অ্যাকাউন্ট আগে থেকে থাকলে লগইন করুন ("+e.getMessage()+")":"লগইন হয়নি। ইমেইল বা পাসওয়ার্ড দেখুন ("+e.getMessage()+")"));}
    }).start();
  }
  void reset(){
    out.setText("অপেক্ষা করুন…");
    new Thread(()->{
      try{
        http("POST","https://identitytoolkit.googleapis.com/v1/accounts:sendOobCode?key="+KEY,new JSONObject().put("requestType","PASSWORD_RESET").put("email",ADMIN).toString());
        runOnUiThread(()->out.setText("Gmail-এ পাসওয়ার্ড বদলানোর লিংক পাঠানো হয়েছে (Spam-ও দেখুন)"));
      }catch(Exception e){runOnUiThread(()->out.setText("পাঠানো যায়নি: "+e.getMessage()));}
    }).start();
  }
  void home(String root){
    box.removeAllViews(); title("⭐ VIP Key");
    button("⚡ এক ক্লিকে নতুন Key",()->{
      byte[] r=new byte[5]; new java.security.SecureRandom().nextBytes(r);
      StringBuilder s=new StringBuilder("VIP-"); for(byte n:r) s.append(String.format("%02X",n&255));
      create(root,s.toString());
    });
    EditText own=new EditText(this); own.setHint("নিজের নম্বর (কমপক্ষে ৮ সংখ্যা)"); own.setInputType(2); box.addView(own);
    button("এই নম্বরে Key বানান",()->{
      String num=own.getText().toString().trim();
      if(!num.matches("[0-9]{8,20}")){own.setError("৮ থেকে ২০ সংখ্যা দিন"); return;}
      create(root,"VIP-"+num);
    });
    button("Key তালিকা / বন্ধ করুন",()->list(root));
    button("লগআউট",this::loginPage); output();
  }
  void create(String root,String key){
    String url=root+"/vip/"+key+".json?auth="+token;
    out.setText("অপেক্ষা করুন…");
    new Thread(()->{
      try{
        if(!http("GET",url,null).trim().equals("null")){runOnUiThread(()->out.setText("এই Key আগে থেকেই আছে")); return;}
        http("PUT",url,"true"); runOnUiThread(()->out.setText(key));
      }catch(Exception e){runOnUiThread(()->out.setText("হয়নি: "+e.getMessage()+" (আবার লগইন করে দেখুন)"));}
    }).start();
  }
  void list(String root){
    out.setText("অপেক্ষা করুন…");
    new Thread(()->{
      try{
        String all=http("GET",root+"/vip.json?auth="+token,null).trim();
        if(all.equals("null")){runOnUiThread(()->out.setText("কোনো Key নেই")); return;}
        List<String> keys=new ArrayList<>(); Iterator<String> it=new JSONObject(all).keys(); while(it.hasNext()) keys.add(it.next());
        String[] names=keys.toArray(new String[0]);
        runOnUiThread(()->{out.setText(""); new AlertDialog.Builder(this).setTitle("যে Key বন্ধ করবেন চাপুন").setItems(names,(x,i)->new Thread(()->{
          try{http("DELETE",root+"/vip/"+names[i]+".json?auth="+token,null); runOnUiThread(()->out.setText("বন্ধ হয়েছে: "+names[i]));}
          catch(Exception e){runOnUiThread(()->out.setText("হয়নি: "+e.getMessage()));}
        }).start()).show();});
      }catch(Exception e){runOnUiThread(()->out.setText("হয়নি: "+e.getMessage()+" (আবার লগইন করে দেখুন)"));}
    }).start();
  }
  EditText field(String hint,String slot){
    EditText e=new EditText(this); e.setHint(hint); box.addView(e);
    if(slot!=null){e.setText(getPreferences(0).getString(slot,slot.equals("mail")?ADMIN:"")); e.setTag(slot);}
    return e;
  }
  void button(String t,Runnable r){Button x=new Button(this); x.setText(t); x.setOnClickListener(v->r.run()); box.addView(x);}
  String http(String method,String url,String body) throws Exception{
    HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection(); c.setRequestMethod(method); c.setConnectTimeout(10000); c.setReadTimeout(10000);
    if(body!=null){c.setDoOutput(true); c.setRequestProperty("Content-Type","application/json"); try(OutputStream o=c.getOutputStream()){o.write(body.getBytes("UTF-8"));}}
    if(c.getResponseCode()!=200) throw new IOException("কোড "+c.getResponseCode());
    return new Scanner(c.getInputStream(),"UTF-8").useDelimiter("\\A").next();
  }
}
