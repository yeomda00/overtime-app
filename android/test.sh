#!/bin/bash
# 가상 휴대폰에서 실제로 울리는지 확인한다. 결과는 마지막에 한 줄로 남는다.
set -u
A=io.github.yeomda00.overtime; F=0
LOG=""; ok(){ echo "PASS $1"; LOG="$LOG%0APASS $1"; }; bad(){ echo "FAIL $1"; LOG="$LOG%0AFAIL $1"; F=1; }
trap 'echo "::notice title=RESULT::$LOG"' EXIT
check(){ if eval "$2" >/dev/null 2>&1; then ok "$1"; else bad "$1"; fi; }
until_(){ for _ in $(seq "$2"); do eval "$1" >/dev/null 2>&1 && return 0; sleep 1; done; return 1; }
ringing(){ adb shell dumpsys activity services $A | grep -q 'isForeground=true'; }
sounding(){ adb shell dumpsys audio | grep -E 'USAGE_ALARM' | grep -q 'state:started'; }
top(){ adb shell dumpsys activity activities | grep -E 'ResumedActivity' | grep -q RingActivity; }
adb install -r "$1" || { bad install; exit 1; }
adb shell pm grant $A android.permission.POST_NOTIFICATIONS
adb logcat -c
adb shell am start -W -n $A/.MainActivity; sleep 12
check "앱 화면이 열림" "adb shell pidof $A"
adb logcat -d | grep -E 'FATAL EXCEPTION' && bad "앱이 죽음"
shown(){ adb shell uiautomator dump /sdcard/u.xml; adb shell cat /sdcard/u.xml > ui.xml; grep -q '몇 시에 출근' ui.xml; }
until_ shown 40 && ok "웹 화면이 표시됨" || bad "웹 화면이 표시되지 않음"
# 6시 주를 고르고 저장 → 4시 알람이 예약되는지
tap(){ adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml > ui.xml
  P=$(python3 - "$1" <<'P'
import re,sys
for n in re.findall(r'<node[^>]*>',open('ui.xml',encoding='utf-8').read()):
    if re.search(sys.argv[1],n):
        x=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n)[1])))
        if x[3]>x[1]: print((x[0]+x[2])//2,(x[1]+x[3])//2); break
P
); [ -n "$P" ] && adb shell input tap $P; }
tap 'text="오전 6시'; sleep 1; tap 'text="저장하기'; sleep 3
NEXT=$(adb logcat -d -s overtime | grep -oE 'next [0-9]+' | tail -1 | cut -d' ' -f2)
H=$(adb shell date -d "@$((${NEXT:-0}/1000))" +%H:%M | tr -d '\r')
[ "$H" = "04:00" ] && ok "6시 주를 고르면 다음 알람이 04:00에 예약됨" || bad "다음 알람 시각: ${NEXT:-없음} $H"
check "시스템에 알람시계로 등록됨" "adb shell dumpsys alarm | grep -q 'Alarm clock'"
# 화면을 끄고 시스템 시계를 새벽 4시 직전으로 옮겨 실제로 울린다
adb root >/dev/null; sleep 3; adb wait-for-device; adb shell settings put global auto_time 0
adb shell input keyevent KEYCODE_SLEEP; sleep 2
adb shell date "@$((NEXT/1000-12))" >/dev/null; adb shell am broadcast -a android.intent.action.TIME_SET >/dev/null
until_ ringing 45 && ok "새벽 4시에 울리기 시작함" || bad "새벽 4시에 울리지 않음"
sleep 4
check "알람 소리가 재생됨" sounding
check "꺼진 화면이 켜지고 알람 화면이 뜸" "adb shell dumpsys power | grep -q 'mWakefulness=Awake' && top"
adb exec-out screencap -p > ring.png
tap 'text="5분 뒤 다시"'; sleep 3
ringing && bad "미루기를 눌러도 멈추지 않음" || ok "5분 뒤 다시를 누르면 멈춤"
N=$(adb logcat -d -s overtime | grep -oE 'next [0-9]+' | tail -1 | cut -d' ' -f2); D=$((N/1000-$(adb shell date +%s | tr -d '\r')))
[ $D -gt 200 ] && [ $D -le 300 ] && ok "5분 뒤로 다시 예약됨 (${D}초 뒤)" || bad "다시 울림 예약이 ${D}초 뒤"
adb shell input keyevent KEYCODE_SLEEP; adb shell date "@$((N/1000-8))" >/dev/null
until_ ringing 40 && ok "5분 뒤에 다시 울림" || bad "5분 뒤에 울리지 않음"
sleep 3; tap 'text="끄기"'; sleep 3
ringing && bad "끄기를 눌러도 멈추지 않음" || ok "끄기를 누르면 멈춤"
M=$(adb logcat -d -s overtime | grep -oE 'next [0-9]+' | tail -1 | cut -d' ' -f2)
[ "$M" -gt "$((N+3600000))" ] && ok "다음 출근일 알람이 이어서 예약됨" || bad "이어지는 알람이 없음"
# 재부팅
adb reboot; adb wait-for-device; until_ '[ "$(adb shell getprop sys.boot_completed | tr -d "\r")" = 1 ]' 150; until_ "adb logcat -d -s overtime | grep -q 'next $M'" 60 && ok "재부팅 뒤 앱을 열지 않아도 알람이 다시 예약됨" || bad "재부팅 뒤 예약이 사라짐"
exit $F
