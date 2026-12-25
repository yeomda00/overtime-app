# index.html(원본)에서 계정 없이 쓰는 설치용 버전을 저장소 맨 위 index.html로 만든다.
import re,pathlib,hashlib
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
r("sub=`${md(mon)} 월요일 ~ ${md(mon+6)} 일요일`;","sub=`${md(mon)} 월요일 ~ ${md(mon+6)} 일요일`+(segs.length?'':installHTML());")
r("<div class=\"foot\"><button class=\"main\" id=\"add\">","${installHTML()}\n<div class=\"foot\"><button class=\"main\" id=\"add\">")
r(".pill{",".inst{display:block;margin-top:14px;padding:14px 16px;border-radius:16px;background:var(--soft);color:var(--ink);font-size:16px}.inst .main{display:none;margin-top:12px;min-height:52px;font-size:18px}.inst a.main,.can .inst a.main{display:grid;place-items:center;text-decoration:none}.can .inst .main{display:block}.can .inst .how{display:none}\n.pill{")
# 설치 안내: 크롬이 설치를 허용하면 버튼, 카톡 같은 앱 안의 브라우저면 크롬으로 여는 버튼, 아니면 메뉴 설명.
r("let recs={}",r"""const UA=navigator.userAgent,ANDROID=/Android/i.test(UA),INAPP=/KAKAOTALK|NAVER\(|Instagram|FBAN|FBAV|Line\//i.test(UA),alone=()=>matchMedia('(display-mode:standalone)').matches||navigator.standalone;
let ask=null;
addEventListener('beforeinstallprompt',e=>{e.preventDefault();ask=e;document.documentElement.classList.add('can')});
addEventListener('appinstalled',()=>{ask=null;document.documentElement.classList.remove('can');toast('설치했어요. 이제 홈 화면의 아이콘으로 열어주세요.')});
document.addEventListener('click',async e=>{if(e.target.id!=='inst'||!ask)return;const a=ask;ask=null;document.documentElement.classList.remove('can');try{await a.prompt()}catch{}});
const installHTML=()=>{if(alone())return'';
  if(INAPP)return`<span class="inst">지금은 다른 앱 안에서 열려 있어서 설치할 수 없어요. ${ANDROID?`Chrome에서 열어주세요.<a class="main" href="intent://${location.host}${location.pathname}#Intent;scheme=https;package=com.android.chrome;end">Chrome에서 열기</a>`:'Safari에서 이 주소를 열어주세요.'}</span>`;
  const how=!ANDROID?'공유 버튼을 누르고 <b>홈 화면에 추가</b>를 고른 뒤, 새로 생긴 아이콘으로 열어서 시작해 주세요.':/SamsungBrowser/i.test(UA)?'아래쪽 메뉴(≡)에서 <b>현재 페이지 추가</b>, <b>홈 화면</b>을 차례로 눌러주세요.':'메뉴(⋮)에서 <b>앱 설치</b> 또는 <b>홈 화면에 추가</b>를 눌러주세요.';
  return`<span class="inst">홈 화면에 추가하면 앱처럼 쓸 수 있어요. <span class="how">${how}</span><button class="main" id="inst">홈 화면에 추가하기</button></span>`};

let recs={}""")
r('}</script></body>',"navigator.storage?.persist?.().catch(()=>{});\nnavigator.serviceWorker?.register('sw.js',{updateViaCache:'none'}).catch(()=>{});\n/* 앱을 열거나 다시 볼 때 새 버전이 있으면 스스로 바꾼다. 시간을 고르는 중이면 다음번에. */\nconst VER=document.querySelector('meta[name=ver]').content,fresh=async()=>{try{\n  const t=await(await fetch('./',{cache:'no-store'})).text(),v=t.match(/name=\"ver\" content=\"(\\w+)\"/)?.[1];\n  if(v&&v!==VER&&(!flow||flow.type==='set')&&sessionStorage.getItem('tried')!==v){sessionStorage.setItem('tried',v);location.reload()}}catch{}};\nfresh();document.addEventListener('visibilitychange',()=>{if(!document.hidden)fresh()});\n}</script></body>")
s=s.replace('<meta name="robots"',f'<meta name="ver" content="{hashlib.sha1(s.encode()).hexdigest()[:10]}">\n<meta name="robots"',1)
(d.parent/'index.html').write_text(s)
