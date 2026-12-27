package com.pora.shono;
import android.app.*; import android.content.*; import android.os.*; import android.service.notification.*;
import java.io.*; import java.net.*; import java.util.*; import org.json.*;
public class ReplyService extends NotificationListenerService {
  final Handler h=new Handler(Looper.getMainLooper());
  final Map<String,String> seen=new HashMap<>(), sent=new HashMap<>(); final Map<String,Long> last=new HashMap<>();
  final Map<String,Object> wait=new java.util.concurrent.ConcurrentHashMap<>();
  public void onNotificationPosted(StatusBarNotification sb){
    String pkg=sb.getPackageName(), app=pkg.startsWith("com.whatsapp")?"WhatsApp":pkg.equals("com.facebook.orca")?"Messenger":null;
    getSharedPreferences("auto",0).edit().putString("lastpkg",pkg).apply();
    if(app==null) return;
    Notification n=sb.getNotification(); Bundle x=n.extras;
    if((n.flags&Notification.FLAG_GROUP_SUMMARY)!=0) return;
    CharSequence c=x.getCharSequence(Notification.EXTRA_TEXT); if(c==null) return;
    String chat=sb.getKey(), msg=c.toString(), name=String.valueOf(x.getCharSequence(Notification.EXTRA_TITLE)).replaceAll("\\s*\\(\\d+ [^)]*\\)","").trim(), id=n.when+":"+msg;
    Notification.Action act=null;
    if(n.actions!=null) for(Notification.Action a:n.actions) if(a.getRemoteInputs()!=null) act=a;
    if(act==null) for(Notification.Action a:new Notification.WearableExtender(n).getActions()) if(a.getRemoteInputs()!=null) act=a;
    if(act==null) note(app+": Reply বাটন পাওয়া যায়নি");
    if(act==null||id.equals(seen.get(chat))||msg.equals(sent.get(chat))) return;
    seen.put(chat,id);
    SharedPreferences p=getSharedPreferences("auto",0);
    log(app+" • "+name+": "+msg);
    if(!p.getBoolean("on",false)){note("মেসেজ পেয়েছি, কিন্তু অটো রিপ্লাই সুইচ বন্ধ"); return;}
    if(x.getBoolean("android.isGroupConversation")){note("গ্রুপ মেসেজ, উত্তর দেওয়া হয়নি"); return;}
    if(!allowed(p.getString("only",""),name)){note("তালিকায় নেই: "+name); return;}
    Long t=last.get(chat); if(t!=null&&SystemClock.elapsedRealtime()-t<15000){note("১৫ সেকেন্ডের মধ্যে আবার উত্তর দেওয়া হয় না"); return;}
    Object token=new Object(); wait.put(chat,token); Notification.Action action=act;
    note("৫ সেকেন্ড অপেক্ষা করছি: "+name);
    h.postDelayed(()->{if(wait.get(chat)==token) new Thread(()->{
      try{
        String who=app+":"+name, link=p.getString("voice","");
        boolean hi=p.getBoolean("voiceOn",false)&&!link.isEmpty()&&!p.getString("greeted","").contains("|"+who+"|");
        String text, problem="";
        if(hi) text=p.getString("hello","")+"\n"+link;
        else if(p.getString("key","").isEmpty()) text=p.getString("rule","");
        else try{text=ask(p,msg);}catch(Exception e){problem=" (API এরর: "+e.getMessage()+")"; text="আমি এখন ব্যস্ত, পরে জানাচ্ছি।";}
        String reply=text, why=problem;
        h.post(()->{
          if(wait.get(chat)!=token||!p.getBoolean("on",false)||reply.isEmpty()) return;
          Intent i=new Intent(); Bundle b=new Bundle();
          for(RemoteInput r:action.getRemoteInputs()) b.putCharSequence(r.getResultKey(),reply);
          RemoteInput.addResultsToIntent(action.getRemoteInputs(),i,b);
          sent.put(chat,reply); last.put(chat,SystemClock.elapsedRealtime());
          try{action.actionIntent.send(this,0,i); if(hi) p.edit().putString("greeted",p.getString("greeted","")+"|"+who+"|").apply(); note("উত্তর পাঠানো হয়েছে: "+name+why); log("↪ "+name+"-কে: "+reply);}catch(Exception e){note("পাঠানো যায়নি: "+e.getMessage());}
        });
      }catch(Exception e){note("API এরর: "+e.getMessage());}
    }).start();},5000);
  }
  public void onNotificationRemoved(StatusBarNotification sb){if(wait.remove(sb.getKey())!=null&&sb.getPackageName().startsWith("com.")&&String.valueOf(getSharedPreferences("auto",0).getString("status","")).startsWith("৫")) note("নোটিফিকেশন সরে গেছে, তাই বাতিল");}
  synchronized void log(String s){
    SharedPreferences p=getSharedPreferences("auto",0);
    String all=s+"\n\n"+p.getString("log",""); if(all.length()>4000) all=all.substring(0,4000);
    p.edit().putString("log",all).apply();
  }
  void note(String s){getSharedPreferences("auto",0).edit().putString("status",s).apply();}
  public void onListenerConnected(){note("নোটিফিকেশন সংযোগ চালু, মেসেজের অপেক্ষা");}
  static boolean allowed(String list,String title){
    if(list.trim().isEmpty()) return true;
    String digits=title.replaceAll("[^0-9]","");
    for(String s:list.split(",")){
      s=s.trim(); if(s.isEmpty()) continue;
      String d=s.replaceAll("[^0-9]","");
      if(d.length()>=10){if(digits.endsWith(d.substring(d.length()-10))) return true;}
      else if(title.equalsIgnoreCase(s)) return true;
    }
    return false;
  }
  String ask(SharedPreferences p,String msg) throws Exception {
    String key=p.getString("key",""), url=p.getString("url",""), model=p.getString("model","");
    if(key.startsWith("gsk_")){url="https://api.groq.com/openai/v1/chat/completions"; if(model.isEmpty()||!model.contains("/")) model="openai/gpt-oss-20b";}
    JSONObject body=new JSONObject().put("model",model).put("messages",new JSONArray()
      .put(new JSONObject().put("role","system").put("content",p.getString("rule","")+" আমার নাম: "+p.getString("me","")+"। কেউ নাম জিজ্ঞেস করলে এই নাম বলবে। বট কি না জিজ্ঞেস করলে বলবে এটা অটো রিপ্লাই।"))
      .put(new JSONObject().put("role","user").put("content",msg)));
    HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
    c.setConnectTimeout(15000); c.setReadTimeout(30000); c.setDoOutput(true);
    c.setRequestProperty("Content-Type","application/json"); c.setRequestProperty("Authorization","Bearer "+key);
    try(OutputStream o=c.getOutputStream()){o.write(body.toString().getBytes("UTF-8"));}
    if(c.getResponseCode()!=200) throw new IOException("কোড "+c.getResponseCode());
    try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){
      StringBuilder s=new StringBuilder(); String l; while((l=r.readLine())!=null) s.append(l);
      return new JSONObject(s.toString()).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content").trim();
    }
  }
}
