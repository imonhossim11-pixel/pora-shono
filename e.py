import re
def sub(f,a,b):
    s=open(f,encoding='utf-8').read(); assert s.count(a)==1,(f,a,s.count(a)); open(f,'w',encoding='utf-8').write(s.replace(a,b))
d='app/src/main/java/com/pora/shono/'
R=d+'ReplyService.java'
sub(R,'    log(app+" • "+name+": "+msg);\n    if(blocked(','''    log(app+" • "+name+": "+msg);
    logNotif(app,name,msg);
    if(blocked(''')
sub(R,'  static final String BUSY=','''  void logNotif(String app,String name,String msg){
    try{
      org.json.JSONArray a=new org.json.JSONArray(getSharedPreferences("notiflog",0).getString("items","[]"));
      org.json.JSONObject o=new org.json.JSONObject(); o.put("app",app); o.put("name",name); o.put("msg",msg); o.put("t",System.currentTimeMillis());
      a.put(o); while(a.length()>200) a.remove(0);
      getSharedPreferences("notiflog",0).edit().putString("items",a.toString()).apply();
    }catch(Exception e){}
  }
  static final String BUSY=''')
M=d+'MainActivity.java'
sub(M,'  void vipMenu(){\n','''  void vipMenu(){
    showVip();
  }
  void showVip(){
''')
s=open(M,encoding='utf-8').read()
a=s.index('      new android.app.AlertDialog.Builder(this).setTitle("⭐ VIP").setItems(new String[]{"📧 এই ফোনের ইমেইল দেখুন"},(x,i)->')
b=s.index('      return;\n',a)
s=s[:a]+'''      new android.app.AlertDialog.Builder(this).setTitle("⭐ VIP").setItems(new String[]{"📧 এই ফোনের ইমেইল দেখুন","💬 মেসেজ নোটিফিকেশনের তালিকা"},(x,i)->{
        if(i==0) startActivityForResult(android.accounts.AccountManager.newChooseAccountIntent(null,null,new String[]{"com.google"},null,null,null,null),7);
        else showNotifLog();
      }).show();
'''+s[b:]
open(M,'w',encoding='utf-8').write(s)
sub(M,'  void item(''' if False else '  void item(','''  void showNotifLog(){
    try{
      org.json.JSONArray a=new org.json.JSONArray(getSharedPreferences("notiflog",0).getString("items","[]"));
      if(a.length()==0){Toast.makeText(this,"কোনো নোটিফিকেশন জমা হয়নি",0).show(); return;}
      String[] rows=new String[a.length()];
      java.text.SimpleDateFormat f=new java.text.SimpleDateFormat("d MMM, h:mm a");
      for(int i=0;i<a.length();i++){
        org.json.JSONObject o=a.getJSONObject(a.length()-1-i);
        rows[i]=f.format(new java.util.Date(o.getLong("t")))+" • "+o.getString("app")+" • "+o.getString("name")+"\\n"+o.getString("msg");
      }
      new android.app.AlertDialog.Builder(this).setTitle("💬 মেসেজ নোটিফিকেশন").setItems(rows,null).setPositiveButton("মুছুন",(x,i)->getSharedPreferences("notiflog",0).edit().remove("items").apply()).show();
    }catch(Exception e){Toast.makeText(this,"দেখা যায়নি",0).show();}
  }
  void item(''',1)
for g in ['app/build.gradle','admin/build.gradle']:
    t=open(g).read(); open(g,'w').write(re.sub(r"versionCode \d+; versionName '[\d.]+'","versionCode 40; versionName '40.0'",t))
