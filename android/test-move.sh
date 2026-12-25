#!/bin/bash
# 크롬에서 쓰던 휴가를 앱으로 옮기는 과정을 실제 버튼으로 확인한다.
set -u
A=io.github.yeomda00.overtime; C=com.android.chrome; U=https://yeomda00.github.io/overtime-app/; F=0; LOG=""
say(){ echo "$1"; LOG="$LOG%0A$1"; }; bad(){ say "FAIL $1"; F=1; }
trap 'echo "::notice title=RESULT::$LOG"' EXIT
dump(){ adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml > ui.xml; }
texts(){ dump; python3 -c "
import re,html
print(' / '.join(x for x in map(html.unescape,re.findall(r' text=\"([^\"]+)\"',open('ui.xml',encoding='utf-8').read())) if len(x)>2)[:${1:-700}].replace('\n',' '))"; }
tap(){ for _ in $(seq "${2:-15}"); do dump; P=$(python3 - "$1" <<'P'
import re,sys
for n in re.findall(r'<node[^>]*>',open('ui.xml',encoding='utf-8').read()):
    if re.search(sys.argv[1],n):
        x=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n)[1])))
        if x[3]-x[1]>8: print((x[0]+x[2])//2,(x[1]+x[3])//2); break
P
); [ -n "$P" ] && { adb shell input tap $P; return 0; }; sleep 1; done; say "못 찾음: $1 | $(texts 250)"; return 1; }
adb shell wm size 1080x2340; adb shell wm density 420; sleep 2
adb install -r "$1"; adb shell pm grant $A android.permission.POST_NOTIFICATIONS
adb shell "echo 'chrome --disable-fre --no-default-browser-check --no-first-run' > /data/local/tmp/chrome-command-line"; adb shell am set-debug-app --persistent $C
adb shell pm grant $C android.permission.POST_NOTIFICATIONS
adb shell am start -W -a android.intent.action.VIEW -d $U -p $C; sleep 8
tap '"No thanks"' 2 && sleep 2
tap '오전 6시' 20 || exit 1; sleep 1; tap '저장하기'; sleep 3
say "앱 등록 확인: $(adb shell cmd package resolve-activity --brief -a android.intent.action.VIEW -c android.intent.category.BROWSABLE -d 'overtimealarm://import?d=x' | tail -1)"
say "크롬: $(texts 300)"
move(){ adb logcat -c; adb shell am start -W -a android.intent.action.VIEW -d $U -p $C >/dev/null; sleep 6; tap '"휴가 옮기기"'; sleep "${1:-5}"
  say "$2 화면: $(adb shell dumpsys activity activities | grep -m1 ResumedActivity | grep -oE '[a-z.]+/[A-Za-z0-9_.]+')"
  say "$2 인텐트: $(adb logcat -d | grep -E 'START u0|overtimealarm|intent://|Navigation is blocked|chromium' | grep -iE 'overtime|intent|block' | tail -3 | cut -c1-260 | tr '\n' '|')"
  say "$2 내용: $(texts 250)"; }
move 9 "앱 꺼짐"; grep -q '다음 알람' ui.xml && grep -q "package=\"$A\"" ui.xml && say "PASS 앱이 꺼져 있을 때 옮기기" || bad "앱이 꺼져 있을 때 옮기기"
adb shell pm clear $A >/dev/null; adb shell pm grant $A android.permission.POST_NOTIFICATIONS
adb shell am start -W -n $A/.MainActivity >/dev/null; sleep 10
move 5 "앱 켜짐(첫 질문 화면)"; grep -q '다음 알람' ui.xml && grep -q "package=\"$A\"" ui.xml && say "PASS 앱이 켜져 있을 때 옮기기" || bad "앱이 켜져 있을 때 옮기기"
exit $F
