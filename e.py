import re
f='app/src/main/java/com/pora/shono/ReaderService.java'
s=open(f,encoding='utf-8').read()
m=re.search(r'void guardSettings.{0,2000}',s,re.S)
print(m.group()[:1600] if m else "not found")
