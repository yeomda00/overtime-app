# index.html(원본)에서 계정 없이 쓰는 설치용 버전을 저장소 맨 위 index.html로 만든다.
import re,pathlib
d=pathlib.Path(__file__).parent;s=(d/'index.html').read_text()
def r(a,b):
    global s
    assert s.count(a)==1,a
    s=s.replace(a,b)
s=re.sub(r'<meta name="claude:search".*?>\n','',s)
r('<meta name="apple-mobile-web-app-capable" content="yes">','''<meta name="apple-mobile-web-app-capable" content="yes">
<meta name="apple-mobile-web-app-title" content="추가 근무">
<meta name="robots" content="noindex">
<meta name="theme-color" media="(prefers-color-scheme:light)" content="#ffffff">
<meta name="theme-color" media="(prefers-color-scheme:dark)" content="#15191f">
<link rel="manifest" href="manifest.webmanifest">
<link rel="icon" href="icon-192.png">
<link rel="apple-touch-icon" href="icon-180.png">''')
r('<claude-share></claude-share>','')
r("sub=`${md(mon)} 월요일 ~ ${md(mon+6)} 일요일`;","sub=`${md(mon)} 월요일 ~ ${md(mon+6)} 일요일`+(segs.length||matchMedia('(display-mode:standalone)').matches||navigator.standalone?'':'<br><b>먼저 이 페이지를 홈 화면에 추가하고, 거기서 열어 시작해 주세요.</b>');")
r('}</script></body>',"navigator.storage?.persist?.().catch(()=>{});\nnavigator.serviceWorker?.register('sw.js').catch(()=>{});\n}</script></body>")
(d.parent/'index.html').write_text(s)
