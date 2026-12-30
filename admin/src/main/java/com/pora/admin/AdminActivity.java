package com.pora.admin;
import android.app.*; import android.os.Bundle; import android.widget.*; import java.io.*; import java.net.*; import java.util.*; import org.json.JSONObject;
public class AdminActivity extends Activity {
  LinearLayout box; EditText api,db,mail,pass; TextView out;
  protected void onCreate(Bundle b){
    super.onCreate(b);
    box=new LinearLayout(this); box.setOrientation(1); box.setPadding(40,40,40,40);
    ScrollView sv=new ScrollView(this); sv.addView(box); setContentView(sv);
    api=field("Web API Key","api"); db=field("Database URL","db"); mail=field("Admin ইমেইল","mail"); pass=field("পাসওয়ার্ড",null); pass.setInputType(129);
    button("নতুন VIP Key বানান",()->run(true));
    button("Key তালিকা / বন্ধ করুন",()->run(false));
    out=new TextView(this); out.setTextSize(18); out.setTextIsSelectable(true); box.addView(out);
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
  void run(boolean create){
    for(EditText e:new EditText[]{api,db,mail}) getPreferences(0).edit().putString((String)e.getTag(),e.getText().toString().trim()).apply();
    out.setText("অপেক্ষা করুন…");
    String k=api.getText().toString().trim(), m=mail.getText().toString().trim(), p=pass.getText().toString(), root=base();
    new Thread(()->{
      try{
        String login=new JSONObject().put("email",m).put("password",p).put("returnSecureToken",true).toString();
        String token=new JSONObject(http("POST","https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key="+k,login)).getString("idToken");
        if(create){
          byte[] r=new byte[5]; new java.security.SecureRandom().nextBytes(r);
          StringBuilder s=new StringBuilder("VIP-"); for(byte n:r) s.append(String.format("%02X",n&255));
          http("PUT",root+"/vip/"+s+".json?auth="+token,"true");
          runOnUiThread(()->out.setText(s.toString()));
        }else{
          String all=http("GET",root+"/vip.json?auth="+token,null);
          if(all.trim().equals("null")){runOnUiThread(()->out.setText("কোনো Key নেই")); return;}
          List<String> keys=new ArrayList<>(); Iterator<String> it=new JSONObject(all).keys(); while(it.hasNext()) keys.add(it.next());
          String[] list=keys.toArray(new String[0]);
          runOnUiThread(()->{out.setText(""); new AlertDialog.Builder(this).setTitle("যে Key বন্ধ করবেন চাপুন").setItems(list,(x,i)->new Thread(()->{
            try{http("DELETE",root+"/vip/"+list[i]+".json?auth="+token,null); runOnUiThread(()->out.setText("বন্ধ হয়েছে: "+list[i]));}
            catch(Exception e){runOnUiThread(()->out.setText("হয়নি: "+e.getMessage()));}
          }).start()).show();});
        }
      }catch(Exception e){runOnUiThread(()->out.setText("হয়নি: "+e.getMessage()));}
    }).start();
  }
}
