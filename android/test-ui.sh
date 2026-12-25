#!/bin/bash
# 글자를 크게 설정한 휴대폰에서 배포된 앱의 모습을 찍어 남긴다.
set -u
A=io.github.yeomda00.overtime
shot(){ adb exec-out screencap -p > s.png; python3 -c "
from PIL import Image;import base64,io
i=Image.open('s.png').convert('RGB');i.thumbnail((400,900));b=io.BytesIO();i.save(b,'JPEG',quality=45);print('::notice title=SHOT $1::'+base64.b64encode(b.getvalue()).decode())"; }
pip install -q pillow
adb shell settings put system font_scale "$2"; adb shell wm size 1080x2340; adb shell wm density 450; sleep 3
adb install -r "$1"; adb shell pm grant $A android.permission.POST_NOTIFICATIONS
D=$(python3 -c "import base64,json;print(base64.urlsafe_b64encode(json.dumps({'segs':[{'from':20808,'start':6}],'records':{'2026-12-30':{'off':True},'2026-12-31':{'off':True}}}).encode()).decode().rstrip('='))")
adb shell am start -W -n $A/.MainActivity; sleep 12; shot first
adb shell am start -W -a android.intent.action.VIEW -c android.intent.category.BROWSABLE -d "overtimealarm://import?d=$D"; sleep 2; shot toast; sleep 5; shot home
adb shell input swipe 540 1700 540 500 400; sleep 2; shot bottom
