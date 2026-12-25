# 근무 달력

매주 바뀌는 출근 시간과 공휴일을 보고 휴가를 추가하는 휴대폰용 웹 앱입니다.
로그인이 없고, 휴가는 쓰는 사람의 휴대폰에만 저장됩니다. 이 저장소에는 저장되지 않습니다.

- 앱: `index.html`, `sw.js`, `manifest.webmanifest`, `icon-*.png`
- 고칠 때: `src/index.html`을 고친 뒤 `python3 src/build.py`를 실행하면 `index.html`이 다시 만들어집니다.
- 알람 앱: `android/`. 화면은 위 웹 앱을 그대로 보여주고, 알람 예약과 울림만 맡습니다. 고치면 `android/version`을 1 올리고 `android/build.sh`로 만듭니다. 서명 키는 이 저장소에 없습니다.
