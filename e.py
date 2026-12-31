import re
def sub(f,a,b):
    s=open(f,encoding='utf-8').read(); assert s.count(a)==1,(f,a,s.count(a)); open(f,'w',encoding='utf-8').write(s.replace(a,b))
w='app/src/main/res/xml/admin.xml'
open(w,'w',encoding='utf-8').write('<device-admin xmlns:android="http://schemas.android.com/apk/res/android"><uses-policies><disable-keyguard-features/><limit-password/><factory-reset-protection/></uses-policies></device-admin>\n')
d='app/src/main/java/com/pora/shono/'
sub(d+'LockActivity.java','''    button("আনইনস্টল সুরক্ষা চালু",()->{
      Set<String> a=new HashSet<>(Lock.prefs(this).getStringSet("apps",new HashSet<>()));
      a.add("com.android.settings"); Lock.prefs(this).edit().putStringSet("apps",a).apply(); show();
      startActivity(new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN,admin));
    });''','''    button("আনইনস্টল + রিসেট সুরক্ষা চালু",()->{
      Set<String> a=new HashSet<>(Lock.prefs(this).getStringSet("apps",new HashSet<>()));
      a.add("com.android.settings"); Lock.prefs(this).edit().putStringSet("apps",a).apply(); show();
      startActivity(new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN,admin)
        .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,"এটি ছাড়া ফোন Factory reset এবং আনইনস্টল সুরক্ষা কাজ করবে না"));
    });''')
