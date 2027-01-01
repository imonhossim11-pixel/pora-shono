package com.pora.shono;
import android.content.Context; import android.graphics.*; import android.text.InputFilter; import android.widget.EditText;
class PinBox extends EditText {
  final int len; final Paint p=new Paint(1);
  PinBox(Context c,int len){
    super(c); this.len=len; setInputType(18); setCursorVisible(false); setBackground(null); setLongClickable(false);
    setFilters(new InputFilter[]{new InputFilter.LengthFilter(len>0?len:20)});
    setMinimumHeight((int)(64*getResources().getDisplayMetrics().density));
  }
  protected void onDraw(Canvas c){
    int typed=length(), n=len>0?len:Math.max(4,typed);
    float d=getResources().getDisplayMetrics().density, gap=6*d, w=Math.min(48*d,(getWidth()-gap*(n-1))/n), x=(getWidth()-n*w-gap*(n-1))/2, y=(getHeight()-w)/2;
    for(int i=0;i<n;i++,x+=w+gap){
      p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2*d); p.setColor(0xff5b4be1); c.drawRoundRect(x,y,x+w,y+w,8*d,8*d,p);
      if(i<typed){p.setStyle(Paint.Style.FILL); c.drawCircle(x+w/2,y+w/2,w/6,p);}
    }
  }
}
