package com.pora.admin;
import android.app.*; import android.os.Bundle; import android.widget.*; import java.io.*; import java.net.*; import java.util.*; import org.json.JSONObject;
public class AdminActivity extends Activity {
  LinearLayout box; EditText api,db,mail,pass; TextView out;
  String token;
  protected void onCreate(Bundle b){
    super.onCreate(b);
    box=new LinearLayout(this); box.setOrientation(1); box.setPadding(40,40,40,40);
    ScrollView sv=new ScrollView(this); sv.addView(box); setContentView(sv);
    loginPage();
  }
  void title(String t){TextView v=new TextView(this); v.setText(t); v.setTextSize(24); box.addView(v);}
  void output(){out=new TextView(this); out.setTextSize(18); out.setTextIsSelectable(true); box.addView(out);}
  void loginPage(){
    token=null; box.removeAllViews(); title("🔐 Admin লগইন");
    mail=field("Admin ইমেইল","mail"); pass=field("পাসওয়ার্ড",null); pass.setInputType(129);
    api=field("Web API Key","api"); db=field("Database URL","db");
    button("লগইন",this::login); output();
  }
  void login(){
    for(EditText e:new EditText[]{api,db,mail}) getPreferences(0).edit().putString((String)e.getTag(),e.getText().toString().trim()).apply();
    out.setText("অপেক্ষা করুন…");
    String k=api.getText().toString().trim(), m=mail.getText().toString().trim(), p=pass.getText().toString(), url=base();
    new Thread(()->{
      try{
        String body=new JSONObject().put("email",m).put("password",p).put("returnSecureToken",true).toString();
        String t=new JSONObject(http("POST","https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key="+k,body)).getString("idToken");
        runOnUiThread(()->{token=t; home(url);});
      }catch(Exception e){runOnUiThread(()->out.setText("লগইন হয়নি: "+e.getMessage()));}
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
    if(slot!=null){e.setText(getPreferences(0).getString(slot,"")); e.setTag(slot);}
    return e;
  }
  void button(String t,Runnable r){Button x=new Button(this); x.setText(t); x.setOnClickListener(v->r.run()); box.addView(x);}
  String base(){return db.getText().toString().trim().replaceAll("/+$","");}
  String http(String method,String url,String body) throws Exception{
    HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection(); c.setRequestMethod(method); c.setConnectTimeout(10000); c.setReadTimeout(10000);
    if(body!=null){c.setDoOutput(true); c.setRequestProperty("Content-Type","application/json"); try(OutputStream o=c.getOutputStream()){o.write(body.getBytes("UTF-8"));}}
    if(c.getResponseCode()!=200) throw new IOException("কোড "+c.getResponseCode());
    return new Scanner(c.getInputStream(),"UTF-8").useDelimiter("\\A").next();
  }
}
