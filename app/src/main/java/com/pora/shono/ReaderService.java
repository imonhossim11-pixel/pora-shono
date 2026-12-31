package com.pora.shono;
import android.accessibilityservice.AccessibilityService; import android.graphics.*; import android.os.*;
import android.speech.tts.TextToSpeech; import android.view.*; import android.view.accessibility.*; import android.widget.*;
import java.util.*; import java.util.regex.*; import android.speech.tts.UtteranceProgressListener;
public class ReaderService extends AccessibilityService {
  TextToSpeech tts; Bubble bubble; int turn; Runnable pending; final Handler handler=new Handler(Looper.getMainLooper()); WindowManager wm; String best; AccessibilityNodeInfo node; long area; Mark mark;
  protected void onServiceConnected(){
    tts=new TextToSpeech(this,s->{}); wm=(WindowManager)getSystemService(WINDOW_SERVICE);
    bubble=new Bubble();
    android.accessibilityservice.AccessibilityServiceInfo info=getServiceInfo(); info.eventTypes|=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED; setServiceInfo(info);
    registerReceiver(new android.content.BroadcastReceiver(){public void onReceive(android.content.Context c,android.content.Intent i){Lock.unlocked="";}},new android.content.IntentFilter(android.content.Intent.ACTION_SCREEN_OFF));
    float d=getResources().getDisplayMetrics().density; int size=(int)(58*d);
    WindowManager.LayoutParams p=new WindowManager.LayoutParams(size,size,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,-3);
    p.gravity=Gravity.TOP|Gravity.LEFT; p.x=0; p.y=300;
    bubble.setOnTouchListener(new View.OnTouchListener(){
      float x,y; int px,py; boolean moved,faded;
      final Runnable fade=()->bubble.animate().alpha(0.15f).setDuration(400);
      public boolean onTouch(View v,MotionEvent e){
        if(Lock.mustUpdate(ReaderService.this)){if(e.getAction()==0) Toast.makeText(ReaderService.this,"আগে অ্যাপ আপডেট করুন",0).show(); return true;}
        if(e.getAction()==0){bubble.setTag(1); handler.removeCallbacks(fade); faded=bubble.getAlpha()<0.9f; bubble.animate().cancel(); bubble.setAlpha(1f); cancel(); x=e.getRawX(); y=e.getRawY(); px=p.x; py=p.y; moved=false;}
        else if(e.getAction()==2){
          if(Math.hypot(e.getRawX()-x,e.getRawY()-y)>10*d) moved=true;
          if(moved){p.x=px+(int)(e.getRawX()-x); p.y=py+(int)(e.getRawY()-y); wm.updateViewLayout(v,p);}
        } else if(e.getAction()==1&&moved){
          int w=getResources().getDisplayMetrics().widthPixels;
          if(p.x<12*d){p.x=0; wm.updateViewLayout(v,p);}
          else if(p.x+size>w-12*d){p.x=w-size; wm.updateViewLayout(v,p);}
          else {bubble.load(true); handler.postDelayed(pending=()->{int[] l=new int[2]; v.getLocationOnScreen(l); bubble.load(false); read(l[0]+size/2,l[1]+size/2);},2000);}
        }
        if(e.getAction()==1&&!moved&&!faded){
          android.content.SharedPreferences s=getSharedPreferences("p",0); int mode=s.getBoolean("same",true)?0:s.getInt("to",0)==0?1:2; mode=(mode+1)%3;
          s.edit().putBoolean("same",mode==0).putInt("to",mode==2?1:0).apply(); bubble.invalidate();
          Toast.makeText(ReaderService.this,mode==0?"যে ভাষায় লেখা, সে ভাষায় শোনাবে":mode==1?"এখন বাংলায় শোনাবে":"এখন English-এ শোনাবে",0).show();
        }
        if(e.getAction()==1||e.getAction()==3) handler.postDelayed(fade,3000);
        return true;
      }
    });
    handler.postDelayed(()->{if(bubble.getTag()==null) bubble.animate().alpha(0.15f).setDuration(400);},3000);
    mark=new Mark();
    WindowManager.LayoutParams q=new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,-3);
    wm.addView(mark,q); wm.addView(bubble,p);
  }
  void cancel(){turn++; if(pending!=null) handler.removeCallbacks(pending); bubble.load(false); tts.stop(); mark.show(null,null);}
  class Bubble extends View {
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG); boolean busy;
    Bubble(){super(ReaderService.this);}
    void load(boolean b){busy=b; invalidate();}
    protected void onDraw(Canvas c){
      float m=getWidth()/2f, line=m/9;
      paint.setStyle(Paint.Style.FILL); paint.setColor(0xee5b4be1); c.drawCircle(m,m,m-line,paint);
      paint.setColor(-1); paint.setTextAlign(Paint.Align.CENTER); paint.setTextSize(m); paint.setFakeBoldText(true); String lab=getSharedPreferences("p",0).getBoolean("same",true)?"অটো":new String[]{"বাং","EN","हि"}[getSharedPreferences("p",0).getInt("to",0)]; paint.setTextSize(m*0.7f); c.drawText(lab,m,m+m*0.25f,paint);
      paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(line);
      if(!busy){c.drawCircle(m,m,m-line,paint); return;}
      paint.setColor(0xffffc857);
      c.drawArc(line,line,2*m-line,2*m-line,(SystemClock.uptimeMillis()/3)%360,100,false,paint);
      postInvalidateOnAnimation();
    }
  }
  void read(int x,int y){
    best=null; node=null; area=Long.MAX_VALUE;
    for(AccessibilityWindowInfo w:getWindows()) if(w.getType()==AccessibilityWindowInfo.TYPE_APPLICATION) find(w.getRoot(),x,y);
    if(best==null){Toast.makeText(this,"এখানে লেখা পাওয়া যায়নি",0).show(); return;}
    Rect whole=new Rect(); node.getBoundsInScreen(whole);
    List<String> parts=new ArrayList<>(); List<Rect> boxes=new ArrayList<>(); int start=-1;
    Matcher m=Pattern.compile("[^\\n।.?!]+[।.?!]*").matcher(best);
    while(m.find()){
      if(m.group().trim().isEmpty()) continue;
      Rect r=locate(m.start(),m.end()-m.start());
      if(start<0&&r!=null&&r.bottom>=y) start=parts.size();
      parts.add(m.group().trim()); boxes.add(r==null?whole:r);
    }
    int first=Math.max(start,0), mine=turn, pick=getSharedPreferences("p",0).getInt("to",0);
    tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
      public void onStart(String id){String[] a=id.split(":"); int t=Integer.parseInt(a[0]), i=Integer.parseInt(a[1]); handler.post(()->{if(t==turn) mark.show(boxes.get(i),parts.get(i));});}
      public void onDone(String id){String[] a=id.split(":"); if(Integer.parseInt(a[1])==parts.size()-1) handler.post(()->{if(Integer.parseInt(a[0])==turn) mark.show(null,null);});}
      public void onError(String id){}
    });
    boolean same=getSharedPreferences("p",0).getBoolean("same",true);
    new Thread(()->{
      for(int i=first;i<parts.size();i++){
        if(mine!=turn) return;
        String say=parts.get(i), lang=Tr.CODES[pick];
        if(same) lang=Tr.detect(say);
        else try{say=Tr.translate(say,lang);}catch(Exception e){lang=Tr.detect(say);}
        String out=say, l=lang; int n=i;
        handler.post(()->{
          if(mine!=turn) return;
          parts.set(n,out);
          if(tts.setLanguage(new Locale(l))<0) Toast.makeText(this,"এই ভাষার ভয়েস ডাউনলোড করুন",1).show();
          tts.speak(out,TextToSpeech.QUEUE_ADD,null,mine+":"+n);
        });
      }
    }).start();
  }
  Rect locate(int from,int len){
    if(Build.VERSION.SDK_INT<26) return null;
    Bundle b=new Bundle(); b.putInt(AccessibilityNodeInfo.EXTRA_DATA_TEXT_CHARACTER_LOCATION_ARG_START_INDEX,from); b.putInt(AccessibilityNodeInfo.EXTRA_DATA_TEXT_CHARACTER_LOCATION_ARG_LENGTH,len);
    String key=AccessibilityNodeInfo.EXTRA_DATA_TEXT_CHARACTER_LOCATION_KEY;
    if(!node.refreshWithExtraData(key,b)) return null;
    Parcelable[] a=node.getExtras().getParcelableArray(key); if(a==null) return null;
    RectF u=new RectF(); for(Parcelable p:a) if(p!=null) u.union((RectF)p);
    if(u.isEmpty()) return null; Rect r=new Rect(); u.roundOut(r); return r;
  }
  class Mark extends View {
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG); Rect box; String line;
    Mark(){super(ReaderService.this);}
    void show(Rect r,String t){box=r; line=t; invalidate();}
    protected void onDraw(Canvas c){
      if(box==null) return;
      int[] o=new int[2]; getLocationOnScreen(o); float d=getResources().getDisplayMetrics().density;
      paint.setColor(0xff000000); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(3*d);
      c.drawRect(box.left-o[0],box.top-o[1],box.right-o[0],box.bottom-o[1],paint);
      paint.setStyle(Paint.Style.FILL); float top=getHeight()-110*d;
      c.drawRect(0,top,getWidth(),top+48*d,paint);
      paint.setColor(-1); paint.setTextSize(15*d);
      c.drawText(line,0,paint.breakText(line,true,getWidth()-24*d,null),12*d,top+30*d,paint);
    }
  }
  void find(AccessibilityNodeInfo n,int x,int y){
    if(n==null) return; Rect r=new Rect(); n.getBoundsInScreen(r);
    CharSequence t=n.getText()!=null?n.getText():n.getContentDescription();
    long a=(long)r.width()*r.height();
    if(t!=null&&t.length()>0&&r.contains(x,y)&&n.isVisibleToUser()&&a<area){best=t.toString(); node=n; area=a;}
    for(int i=0;i<n.getChildCount();i++) find(n.getChild(i),x,y);
  }
  void guardSettings(String pkg,List<String> texts){
    if(!pkg.equals("com.android.settings")||Lock.prefs(this).getString("pin","").isEmpty()||SystemClock.elapsedRealtime()<Lock.allowUntil) return;
    String all=String.join(" ",texts).toLowerCase();
    boolean risky=all.contains("factory data reset")||all.contains("erase all data")||all.contains("reset phone")||all.contains("ফ্যাক্টরি")
      ||all.contains("safe mode")||all.contains("accessibility")||all.contains("device admin apps")||all.contains("uninstall or disable");
    if(!risky) return;
    performGlobalAction(GLOBAL_ACTION_BACK);
    startActivity(new android.content.Intent(this,LockScreen.class).putExtra("uninstall",true).addFlags(0x10008000));
  }
  void guardUninstall(){
    if(Lock.prefs(this).getString("pin","").isEmpty()||SystemClock.elapsedRealtime()<Lock.allowUntil) return;
    android.view.accessibility.AccessibilityNodeInfo root=getRootInActiveWindow();
    String pkg=root==null||root.getPackageName()==null?"":root.getPackageName().toString();
    List<String> texts=new ArrayList<>(); collect(root,texts,0);
    String all=String.join(" ",texts).toLowerCase();
    guardSettings(pkg,texts);
    if(!all.contains("uninstall this app")&&!all.contains("want to uninstall")&&!all.contains("আনইনস্টল করতে")) return;
    Set<String> guarded=new HashSet<>(Lock.prefs(this).getStringSet("apps",new HashSet<>())); guarded.add(getPackageName());
    for(String p:guarded){
      try{
        String label=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(p,0)).toString();
        boolean found=false; for(String t:texts) if(t.contains(label)){found=true; break;}
        if(!found) continue;
      }catch(Exception x){continue;}
      performGlobalAction(GLOBAL_ACTION_BACK);
      startActivity(new android.content.Intent(this,LockScreen.class).putExtra("uninstall",true).addFlags(0x10008000));
      return;
    }
  }
  void collect(android.view.accessibility.AccessibilityNodeInfo n,List<String> out,int depth){
    if(n==null||depth>15) return;
    if(n.getText()!=null) out.add(n.getText().toString());
    for(int i=0;i<n.getChildCount();i++) collect(n.getChild(i),out,depth+1);
  }
  public void onAccessibilityEvent(AccessibilityEvent e){
    if(e.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED||e.getPackageName()==null) return;
    String pkg=e.getPackageName().toString();
    if(pkg.equals(getPackageName())) return;
    handler.postDelayed(this::guardUninstall,150);
    String ime=android.provider.Settings.Secure.getString(getContentResolver(),"default_input_method");
    if(ime!=null&&ime.startsWith(pkg+"/")) return;
    android.content.Intent home=new android.content.Intent("android.intent.action.MAIN").addCategory("android.intent.category.HOME");
    android.content.pm.ResolveInfo h=getPackageManager().resolveActivity(home,0);
    boolean isHome=h!=null&&pkg.equals(h.activityInfo.packageName);
    if(!isHome&&getPackageManager().getLaunchIntentForPackage(pkg)==null) return;
    if(!pkg.equals(Lock.unlocked)) Lock.unlocked="";
    if(!pkg.equals(Lock.unlocked)&&!Lock.prefs(this).getString("pin","").isEmpty()&&Lock.prefs(this).getStringSet("apps",new HashSet<>()).contains(pkg))
      startActivity(new android.content.Intent(this,LockScreen.class).putExtra("pkg",pkg).addFlags(0x10008000));
  }
  public void onInterrupt(){if(tts!=null) tts.stop();}
  public void onDestroy(){if(bubble!=null){wm.removeView(bubble); wm.removeView(mark);} if(tts!=null) tts.shutdown(); super.onDestroy();}
}
