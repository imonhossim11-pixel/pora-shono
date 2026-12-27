package com.pora.shono;
import android.accessibilityservice.AccessibilityService; import android.graphics.*; import android.os.*;
import android.speech.tts.TextToSpeech; import android.view.*; import android.view.accessibility.*; import android.widget.*;
import java.util.Locale;
public class ReaderService extends AccessibilityService {
  TextToSpeech tts; Bubble bubble; int turn; Runnable pending; final Handler handler=new Handler(Looper.getMainLooper()); WindowManager wm; String best; long area;
  protected void onServiceConnected(){
    tts=new TextToSpeech(this,s->{}); wm=(WindowManager)getSystemService(WINDOW_SERVICE);
    bubble=new Bubble();
    float d=getResources().getDisplayMetrics().density; int size=(int)(58*d);
    WindowManager.LayoutParams p=new WindowManager.LayoutParams(size,size,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,-3);
    p.gravity=Gravity.TOP|Gravity.LEFT; p.x=0; p.y=300;
    bubble.setOnTouchListener(new View.OnTouchListener(){
      float x,y; int px,py; boolean moved;
      public boolean onTouch(View v,MotionEvent e){
        if(e.getAction()==0){cancel(); x=e.getRawX(); y=e.getRawY(); px=p.x; py=p.y; moved=false;}
        else if(e.getAction()==2){
          if(Math.hypot(e.getRawX()-x,e.getRawY()-y)>10*d) moved=true;
          if(moved){p.x=px+(int)(e.getRawX()-x); p.y=py+(int)(e.getRawY()-y); wm.updateViewLayout(v,p);}
        } else if(e.getAction()==1&&moved){
          int w=getResources().getDisplayMetrics().widthPixels;
          if(p.x<12*d){p.x=0; wm.updateViewLayout(v,p);}
          else if(p.x+size>w-12*d){p.x=w-size; wm.updateViewLayout(v,p);}
          else {bubble.load(true); handler.postDelayed(pending=()->{int[] l=new int[2]; v.getLocationOnScreen(l); bubble.load(false); read(l[0]+size/2,l[1]+size/2);},2000);}
        }
        return true;
      }
    });
    wm.addView(bubble,p);
  }
  void cancel(){turn++; if(pending!=null) handler.removeCallbacks(pending); bubble.load(false); tts.stop();}
  class Bubble extends View {
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG); boolean busy;
    Bubble(){super(ReaderService.this);}
    void load(boolean b){busy=b; invalidate();}
    protected void onDraw(Canvas c){
      float m=getWidth()/2f, line=m/9;
      paint.setStyle(Paint.Style.FILL); paint.setColor(0xee5b4be1); c.drawCircle(m,m,m-line,paint);
      paint.setColor(-1); paint.setTextAlign(Paint.Align.CENTER); paint.setTextSize(m); paint.setFakeBoldText(true); c.drawText("F",m,m+m*0.36f,paint);
      paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(line);
      if(!busy){c.drawCircle(m,m,m-line,paint); return;}
      paint.setColor(0xffffc857);
      c.drawArc(line,line,2*m-line,2*m-line,(SystemClock.uptimeMillis()/3)%360,100,false,paint);
      postInvalidateOnAnimation();
    }
  }
  void read(int x,int y){
    best=null; area=Long.MAX_VALUE;
    for(AccessibilityWindowInfo w:getWindows()) if(w.getType()==AccessibilityWindowInfo.TYPE_APPLICATION) find(w.getRoot(),x,y);
    if(best==null){Toast.makeText(this,"এখানে লেখা পাওয়া যায়নি",0).show(); return;}
    String text=best, code=Tr.CODES[getSharedPreferences("p",0).getInt("to",0)];
    int mine=turn;
    new Thread(()->{
      String r=text, lang=code;
      try{r=Tr.translate(text,code);}catch(Exception e){lang=text.matches("(?s).*[\\u0980-\\u09FF].*")?"bn":"en";}
      String say=r, l=lang;
      handler.post(()->{
        if(mine!=turn) return;
        if(tts.setLanguage(new Locale(l))<0) Toast.makeText(this,"এই ভাষার ভয়েস ডাউনলোড করুন",1).show();
        tts.speak(say,0,null,"b"); Toast.makeText(this,say,1).show();
      });
    }).start();
  }
  void find(AccessibilityNodeInfo n,int x,int y){
    if(n==null) return; Rect r=new Rect(); n.getBoundsInScreen(r);
    CharSequence t=n.getText()!=null?n.getText():n.getContentDescription();
    long a=(long)r.width()*r.height();
    if(t!=null&&t.length()>0&&r.contains(x,y)&&n.isVisibleToUser()&&a<area){best=t.toString(); area=a;}
    for(int i=0;i<n.getChildCount();i++) find(n.getChild(i),x,y);
  }
  public void onAccessibilityEvent(AccessibilityEvent e){}
  public void onInterrupt(){if(tts!=null) tts.stop();}
  public void onDestroy(){if(bubble!=null) wm.removeView(bubble); if(tts!=null) tts.shutdown(); super.onDestroy();}
}
