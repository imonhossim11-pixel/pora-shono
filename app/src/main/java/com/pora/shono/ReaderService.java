package com.pora.shono;
import android.accessibilityservice.AccessibilityService; import android.graphics.Rect; import android.os.*;
import android.speech.tts.TextToSpeech; import android.view.*; import android.view.accessibility.*; import android.widget.*;
import java.util.Locale;
public class ReaderService extends AccessibilityService {
  TextToSpeech tts; TextView bubble; WindowManager wm; String best; long area;
  protected void onServiceConnected(){
    tts=new TextToSpeech(this,s->{}); wm=(WindowManager)getSystemService(WINDOW_SERVICE);
    bubble=new TextView(this); bubble.setText("🔊"); bubble.setTextSize(28); bubble.setGravity(Gravity.CENTER); bubble.setBackgroundColor(0xcc009688);
    int size=(int)(56*getResources().getDisplayMetrics().density);
    WindowManager.LayoutParams p=new WindowManager.LayoutParams(size,size,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,-3);
    p.gravity=Gravity.TOP|Gravity.LEFT; p.x=20; p.y=300;
    bubble.setOnTouchListener(new View.OnTouchListener(){
      float x,y; int px,py;
      public boolean onTouch(View v,MotionEvent e){
        if(e.getAction()==0){x=e.getRawX(); y=e.getRawY(); px=p.x; py=p.y;}
        else if(e.getAction()==2){p.x=px+(int)(e.getRawX()-x); p.y=py+(int)(e.getRawY()-y); wm.updateViewLayout(v,p);}
        else if(e.getAction()==1){int[] l=new int[2]; v.getLocationOnScreen(l); read(l[0]+v.getWidth()/2,l[1]+v.getHeight()/2);}
        return true;
      }
    });
    wm.addView(bubble,p);
  }
  void read(int x,int y){
    best=null; area=Long.MAX_VALUE;
    for(AccessibilityWindowInfo w:getWindows()) if(w.getType()==AccessibilityWindowInfo.TYPE_APPLICATION) find(w.getRoot(),x,y);
    if(best==null){Toast.makeText(this,"এখানে লেখা পাওয়া যায়নি",0).show(); return;}
    String text=best, code=Tr.CODES[getSharedPreferences("p",0).getInt("to",0)];
    new Thread(()->{
      String r=text, lang=code;
      try{r=Tr.translate(text,code);}catch(Exception e){lang=text.matches("(?s).*[\\u0980-\\u09FF].*")?"bn":"en";}
      String say=r, l=lang;
      new Handler(Looper.getMainLooper()).post(()->{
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
