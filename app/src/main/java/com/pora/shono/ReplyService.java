package com.pora.shono;
import android.app.*; import android.content.*; import android.os.*; import android.service.notification.*;
import java.io.*; import java.net.*; import java.util.*; import org.json.*;
public class ReplyService extends NotificationListenerService {
  final Handler h=new Handler(Looper.getMainLooper());
  final Map<String,String> seen=new HashMap<>(), sent=new HashMap<>(); final Map<String,Long> last=new HashMap<>();
  public void onNotificationPosted(StatusBarNotification sb){
    String pkg=sb.getPackageName(); if(!pkg.equals("com.whatsapp")&&!pkg.equals("com.whatsapp.w4b")) return;
    SharedPreferences p=getSharedPreferences("auto",0); if(!p.getBoolean("on",false)) return;
    Notification n=sb.getNotification(); Bundle x=n.extras;
    if((n.flags&Notification.FLAG_GROUP_SUMMARY)!=0) return;
    if(x.getBoolean("android.isGroupConversation")){note("গ্রুপ মেসেজ, উত্তর দেওয়া হয়নি"); return;}
    if(n.actions==null){note("নোটিফিকেশনে Reply বাটন নেই"); return;}
    CharSequence c=x.getCharSequence(Notification.EXTRA_TEXT); if(c==null) return;
    if(!allowed(p.getString("only",""),String.valueOf(x.getCharSequence(Notification.EXTRA_TITLE)))){note("নম্বর/নামের তালিকায় নেই: "+x.getCharSequence(Notification.EXTRA_TITLE)); return;}
    String chat=sb.getKey(), msg=c.toString();
    String id=n.when+":"+msg;
    if(id.equals(seen.get(chat))||msg.equals(sent.get(chat))) return;
    Notification.Action act=null;
    for(Notification.Action a:n.actions) if(a.getRemoteInputs()!=null) act=a;
    if(act==null){note("নোটিফিকেশনে Reply বাটন নেই"); return;}
    long now=SystemClock.elapsedRealtime(); Long t=last.get(chat); if(t!=null&&now-t<15000) return;
    seen.put(chat,id); note("মেসেজ পেয়েছি, উত্তর তৈরি হচ্ছে"); last.put(chat,now); Notification.Action action=act;
    h.postDelayed(()->new Thread(()->{
      try{
        String reply=p.getString("key","").isEmpty()?p.getString("rule",""):ask(p,msg);
        if(reply.isEmpty()||!p.getBoolean("on",false)){note("উত্তর খালি বা সুইচ বন্ধ"); return;}
        Intent i=new Intent(); Bundle b=new Bundle();
        for(RemoteInput r:action.getRemoteInputs()) b.putCharSequence(r.getResultKey(),reply);
        RemoteInput.addResultsToIntent(action.getRemoteInputs(),i,b);
        h.post(()->{sent.put(chat,reply); try{action.actionIntent.send(this,0,i); note("উত্তর পাঠানো হয়েছে");}catch(Exception e){note("পাঠানো যায়নি: "+e.getMessage());}});
      }catch(Exception e){note("API এরর: "+e.getMessage());}
    }).start(),3000);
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
    JSONObject body=new JSONObject().put("model",p.getString("model","")).put("messages",new JSONArray()
      .put(new JSONObject().put("role","system").put("content",p.getString("rule","")))
      .put(new JSONObject().put("role","user").put("content",msg)));
    HttpURLConnection c=(HttpURLConnection)new URL(p.getString("url","")).openConnection();
    c.setConnectTimeout(15000); c.setReadTimeout(30000); c.setDoOutput(true);
    c.setRequestProperty("Content-Type","application/json"); c.setRequestProperty("Authorization","Bearer "+p.getString("key",""));
    try(OutputStream o=c.getOutputStream()){o.write(body.toString().getBytes("UTF-8"));}
    try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){
      StringBuilder s=new StringBuilder(); String l; while((l=r.readLine())!=null) s.append(l);
      return new JSONObject(s.toString()).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content").trim();
    }
  }
}
