package com.pora.shono;
import android.app.*; import android.content.*; import android.os.*; import android.service.notification.*;
import java.io.*; import java.net.*; import java.util.*; import org.json.*;
public class ReplyService extends NotificationListenerService {
  final Handler h=new Handler(Looper.getMainLooper());
  final Map<String,String> seen=new HashMap<>(); final Set<String> sent=new HashSet<>(), greeting=new HashSet<>();
  final Map<String,Long> next=new HashMap<>(); final Map<String,List<Long>> recent=new HashMap<>();
  final java.util.concurrent.ScheduledExecutorService queue=java.util.concurrent.Executors.newSingleThreadScheduledExecutor();
  public void onNotificationPosted(StatusBarNotification sb){
    String pkg=sb.getPackageName(), app=pkg.startsWith("com.whatsapp")?"WhatsApp":pkg.equals("com.facebook.orca")?"Messenger":pkg.startsWith("org.telegram.messenger")||pkg.equals("org.thunderdog.challegram")?"Telegram":pkg.startsWith("com.imo.android")?"imo":pkg.equals("com.facebook.katana")?"Facebook":pkg.equals("com.google.android.youtube")?"YouTube":pkg.equals("com.zhiliaoapp.musically")||pkg.equals("com.ss.android.ugc.trill")?"TikTok":null;
    getSharedPreferences("auto",0).edit().putString("lastpkg",pkg).apply();
    if(app==null) return;
    Notification n=sb.getNotification(); Bundle x=n.extras;
    if(Lock.mustUpdate(this)) return;
    if((n.flags&Notification.FLAG_GROUP_SUMMARY)!=0) return;
    CharSequence c=x.getCharSequence(Notification.EXTRA_TEXT);
    if(c==null) c=x.getCharSequence(Notification.EXTRA_BIG_TEXT);
    if(c==null) return;
    String name=String.valueOf(x.getCharSequence(Notification.EXTRA_TITLE)).replaceAll("\\s*\\(\\d+ [^)]*\\)","").trim();
    String msg=c.toString();
    // Facebook and YouTube are notification-view-only; never trigger automatic replies.
    if(app.equals("Facebook")||app.equals("YouTube")){ logNotif(app,name,msg); note(app+" নোটিফিকেশন সংরক্ষিত হয়েছে (শুধু এই ফোনে)"); return; }
    if(getSharedPreferences("auto",0).getBoolean("cut_"+app,getSharedPreferences("auto",0).getBoolean("callCut",false))&&cut(app,n,x)) return;
    String chat=sb.getKey(), id=n.when+":"+msg;
    logNotif(app,name,msg);
    Notification.Action act=null;
    if(n.actions!=null) for(Notification.Action a:n.actions) if(a.getRemoteInputs()!=null) act=a;
    if(act==null) for(Notification.Action a:new Notification.WearableExtender(n).getActions()) if(a.getRemoteInputs()!=null) act=a;
    String title=String.valueOf(x.getCharSequence(Notification.EXTRA_TITLE));
    boolean ringing=(Notification.CATEGORY_CALL.equals(n.category)&&act==null&&!isMissed(msg)&&!isMissed(title));
    if(ringing){
      SharedPreferences cp=getSharedPreferences("auto",0); String who=app+":"+(title.isEmpty()?name:title);
      if(cp.getBoolean("on",false)&&cp.getBoolean("announce",true)&&calling.add(who)) Lock.say(this,"স্যার, আপনার "+app+"-এ "+(title.isEmpty()?name:title)+" কল দিচ্ছে");
      return;
    }
    calling.clear();
    if(isMissed(msg)||isMissed(title)){missed(app,isMissed(title)?msg.trim():name,n.when,act,x.getBoolean("android.isGroupConversation")); return;}
    if(act!=null&&!x.getBoolean("android.isGroupConversation")) known.put(app+":"+name,act);
    if(act==null) note(app+": Reply বাটন পাওয়া যায়নি");
    if(act==null||id.equals(seen.get(chat))||sent.contains(chat+"|"+msg)||sent.contains(app+"|"+msg)) return;
    seen.put(chat,id);
    SharedPreferences p=getSharedPreferences("auto",0);
    log(app+" • "+name+": "+msg);
    if(blocked(app+":"+name)){note("উপেক্ষা তালিকায়: "+name); return;}
    SharedPreferences ann=getSharedPreferences("auto",0);
    if(ann.getBoolean("on",false)&&ann.getBoolean("announce",true)) Lock.say(this,"স্যার, আপনার "+app+"-এ "+name+" মেসেজ পাঠিয়েছে, কি করবেন?");
    if(!p.getBoolean("on",false)){note("মেসেজ পেয়েছি, কিন্তু অটো রিপ্লাই সুইচ বন্ধ"); return;}
    if(x.getBoolean("android.isGroupConversation")){note("গ্রুপ মেসেজ, উত্তর দেওয়া হয়নি"); return;}
    if(!allowed(p.getString("only",""),name)){note("তালিকায় নেই: "+name); return;}
    long now=SystemClock.elapsedRealtime();
    List<Long> times=recent.get(chat); if(times==null){times=new ArrayList<>(); recent.put(chat,times);}
    while(!times.isEmpty()&&now-times.get(0)>600000) times.remove(0);
    if(times.size()>=30){note("১০ মিনিটে ৩০টি উত্তর হয়েছে, লুপ ঠেকাতে থামানো: "+name); return;}
    times.add(now);
    Long prev=next.get(chat); long at=Math.max(now+3000,prev==null?0:prev+3000); next.put(chat,at);
    Notification.Action action=act;
    String who=app+":"+name, link=p.getString("voice","");
    boolean hi=p.getBoolean("voiceOn",false)&&!link.isEmpty()&&!p.getString("greeted","").contains("|"+who+"|")&&greeting.add(who);
    note("৩ সেকেন্ড অপেক্ষা করছি: "+name);
    queue.schedule(()->{
      if(!p.getBoolean("on",false)){h.post(()->greeting.remove(who)); return;}
      String text, problem="", mine=own(p.getString("own",""),msg);
      if(hi) text=p.getString("hello","")+"\n"+link;
      else if(isVoice(msg)&&p.getBoolean("voiceReply",true)&&!link.isEmpty()) text=link;
      else if(mine!=null) text=mine;
      else if((p.getString("key","")+p.getString("key2","")+p.getString("key3","")).isEmpty()) text=p.getString("fallback",BUSY);
      else try{text=ask(p,msg);}catch(Exception e){problem=" (API এরর: "+e.getMessage()+")"; text=p.getString("fallback",BUSY);}
      if(p.getBoolean("voiceAll",false)&&!link.isEmpty()&&!text.contains(link)) text+="\n"+link;
      String reply=text, why=problem;
      h.post(()->{
        greeting.remove(who);
        if(!p.getBoolean("on",false)||reply.isEmpty()) return;
        Intent i=new Intent(); Bundle b=new Bundle();
        for(RemoteInput r:action.getRemoteInputs()) b.putCharSequence(r.getResultKey(),reply);
        RemoteInput.addResultsToIntent(action.getRemoteInputs(),i,b);
        sent.add(chat+"|"+reply);
        try{action.actionIntent.send(this,0,i); if(hi) p.edit().putString("greeted",p.getString("greeted","")+"|"+who+"|").apply(); note("উত্তর পাঠানো হয়েছে: "+name+why); log("↪ "+name+"-কে: "+reply);}catch(Exception e){note("পাঠানো যায়নি: "+e.getMessage());}
      });
    },at-now,java.util.concurrent.TimeUnit.MILLISECONDS);
  }
  final Map<String,Notification.Action> known=new HashMap<>(); final Set<String> calls=new HashSet<>(); final Set<String> calling=new HashSet<>();
  static boolean isVoice(String s){String t=s.toLowerCase(); return t.startsWith("🎤")||t.contains("voice message")||t.contains("audio message")||t.contains("sent an audio")||t.contains("ভয়েস মেসেজ");}
  static boolean isMissed(String s){String t=s.toLowerCase(); return t.startsWith("missed ")||t.contains("missed call")||t.contains("missed voice")||t.contains("missed video")||t.contains("মিসড");}
  void missed(String app,String name,long when,Notification.Action act,boolean group){
    SharedPreferences p=getSharedPreferences("auto",0);
    String who=app+":"+name, reply=p.getString("missed",MISSED);
    if(!p.getBoolean("on",false)||group||!allowed(p.getString("only",""),name)||!calls.add(who+"|"+when)) return;
    countCall(who); if(reply.isEmpty()) return;
    if(blocked(who)) return;
    Notification.Action action=act!=null?act:known.get(who);
    if(action==null){note("মিসড কল: "+name+"। আগের মেসেজ না থাকায় পাঠানো যায়নি"); return;}
    queue.schedule(()->h.post(()->{
      if(!p.getBoolean("on",false)) return;
      Intent i=new Intent(); Bundle b=new Bundle();
      for(RemoteInput r:action.getRemoteInputs()) b.putCharSequence(r.getResultKey(),reply);
      RemoteInput.addResultsToIntent(action.getRemoteInputs(),i,b);
      sent.add(app+"|"+reply);
      try{action.actionIntent.send(this,0,i); note("মিসড কলের মেসেজ পাঠানো হয়েছে: "+name); log("↪ "+name+"-কে: "+reply);}catch(Exception e){note("পাঠানো যায়নি: "+e.getMessage());}
    }),3,java.util.concurrent.TimeUnit.SECONDS);
  }
  static final String MISSED="এখন কল ধরতে পারছি না, মেসেজ দিন।";
  boolean cut(String app,Notification n,Bundle x){
    PendingIntent no=x.getParcelable("android.declineIntent");
    if(no==null&&n.actions!=null&&(Notification.CATEGORY_CALL.equals(n.category)||n.fullScreenIntent!=null))
      for(Notification.Action a:n.actions){
        String t=String.valueOf(a.title).toLowerCase();
        if(t.contains("decline")||t.contains("reject")||t.contains("প্রত্যাখ্যান")) no=a.actionIntent;
      }
    if(no==null) return false;
    String name=String.valueOf(x.getCharSequence(Notification.EXTRA_TITLE)).trim();
    try{no.send(); note(app+" কল কাটার চেষ্টা করা হয়েছে: "+name); log("✖ কল: "+app+" • "+name);}catch(Exception e){note("কল কাটা যায়নি: "+e.getMessage()); return true;}
    missed(app,name,System.currentTimeMillis()/60000,null,false);
    return true;
  }
  final Map<String,List<Long>> rings=new HashMap<>();
  boolean blocked(String who){return ("\n"+getSharedPreferences("auto",0).getString("blocked","")).contains("\n"+who+"\n");}
  void countCall(String who){
    long now=SystemClock.elapsedRealtime(); List<Long> l=rings.get(who); if(l==null){l=new ArrayList<>(); rings.put(who,l);}
    while(!l.isEmpty()&&now-l.get(0)>600000) l.remove(0);
    if(!l.isEmpty()&&now-l.get(l.size()-1)<20000) return;
    l.add(now);
    if(l.size()>=3&&!blocked(who)){
      SharedPreferences p=getSharedPreferences("auto",0);
      p.edit().putString("blocked",p.getString("blocked","")+who+"\n").apply(); l.clear(); log("⛔ উপেক্ষা তালিকায়: "+who);
    }
  }
  void logNotif(String app,String name,String msg){
    try{
      org.json.JSONArray a=new org.json.JSONArray(getSharedPreferences("notiflog",0).getString("items","[]"));
      org.json.JSONObject o=new org.json.JSONObject(); o.put("app",app); o.put("name",name); o.put("msg",msg); o.put("t",System.currentTimeMillis());
      a.put(o); while(a.length()>200) a.remove(0);
      getSharedPreferences("notiflog",0).edit().putString("items",a.toString()).apply();
    }catch(Exception e){}
  }
  static final String BUSY="আমি এখন ব্যস্ত, পরে জানাচ্ছি।";
  static String own(String list,String msg){
    String m=msg.toLowerCase(), best=null; int len=0;
    for(String line:list.split("\n")){
      int i=line.indexOf('='); if(i<1) continue;
      String k=line.substring(0,i).trim().toLowerCase(), v=line.substring(i+1).trim();
      if(k.length()>len&&!v.isEmpty()&&m.contains(k)){best=v; len=k.length();}
    }
    return best;
  }
  public void onDestroy(){queue.shutdownNow(); super.onDestroy();}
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
    Exception last=new IOException("API Key নেই");
    for(String slot:new String[]{"key","key2","key3"}){
      String k=p.getString(slot,""); if(k.isEmpty()) continue;
      try{return askOne(p,msg,k);}catch(Exception e){last=e;}
    }
    throw last;
  }
  String askOne(SharedPreferences p,String msg,String key) throws Exception {
    String url=p.getString("url",""), model=p.getString("model","");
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
