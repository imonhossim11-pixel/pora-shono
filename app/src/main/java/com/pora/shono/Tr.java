package com.pora.shono;
import java.io.*; import java.net.*; import org.json.JSONArray;
class Tr {
  static final String[] CODES={"bn","en","hi"}, NAMES={"বাংলা","English","Hindi"};
  // Google-এর অনানুষ্ঠানিক ফ্রি ঠিকানা; বন্ধ বা সীমিত হতে পারে
  static String detect(String s){return s.matches("(?s).*[\\u0980-\\u09FF].*")?"bn":s.matches("(?s).*[\\u0900-\\u097F&&[^\\u0964\\u0965]].*")?"hi":"en";}
  static String translate(String text,String to) throws Exception {
    URL u=new URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&dt=t&tl="+to+"&q="+URLEncoder.encode(text,"UTF-8"));
    HttpURLConnection c=(HttpURLConnection)u.openConnection();
    c.setConnectTimeout(10000); c.setReadTimeout(10000);
    try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){
      StringBuilder s=new StringBuilder(); String l; while((l=r.readLine())!=null) s.append(l);
      JSONArray a=new JSONArray(s.toString()).getJSONArray(0); StringBuilder o=new StringBuilder();
      for(int i=0;i<a.length();i++) o.append(a.getJSONArray(i).getString(0));
      return o.toString();
    }
  }
}
