#!/usr/bin/env bash
# Yayınlanacak APK'yı gerçek bir Android'de (emülatör) kurar, dokunarak oynar, ekran görüntüsü ve kayıt toplar.
set -u
APK="$1"; K="$2"; AD="$3"; mkdir -p "$K"; PK=com.febihub.ilmek; HATA=0; ADB=$(command -v adb)
adb() { timeout 40 "$ADB" "$@"; }                       # takılan komut denemeyi kilitlemesin
adim() { echo "$(date +%T) $*" | tee -a "$K/adim.txt"; }
# uzun denemede ara kayıtları dışarı yaz
( while sleep 75; do [ "${GITHUB_REF:-}" = refs/heads/main ] && bash dene/kaydet.sh "$AD" "$K" > /dev/null 2>&1; done ) & ARA=$!
( sleep 840; echo "OLMADI: süre doldu" >> "$K/sonuc.txt"; kill -TERM $$ ) & SURE=$!
trap 'kill $ARA $SURE 2>/dev/null; exit ${HATA:-1}' EXIT TERM
adim basladi
cek() { adb exec-out screencap -p > "$K/$1.png"; }
kayit() { adb logcat -d -v time -s ILMEK:V AndroidRuntime:E > "$K/log.txt" 2>/dev/null; }
bekle() { for _ in $(seq "$2"); do kayit; grep -q "$1" "$K/log.txt" && return 0; sleep 1; done; echo "OLMADI: $1" | tee -a "$K/sonuc.txt"; HATA=1; return 1; }
adb shell wm size 720x1520; adb shell wm density 320; adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 0
adb shell settings put secure immersive_mode_confirmations confirmed; adb logcat -c
adim kurulum; timeout 180 "$ADB" install -r "$APK" || { HATA=1; exit 1; }
{ adb shell getprop ro.build.version.release; adb shell dumpsys package $PK | grep -E "versionName|targetSdk|permission\." ; } > "$K/sonuc.txt"
adb shell am start -W -n $PK/.AnaEkran >> "$K/sonuc.txt"; sleep 1; cek 00-acilis
adim acildi; bekle "hazir" 120; adim hazir; sleep 6; cek 01-menu
adb shell input tap 360 1000; bekle "ekran KOS" 25; adim kosu
# öğretici: ekrandaki ipucuna göre gerçek kaydırma
SAY=0
for i in $(seq 60); do
  kayit; N=$(grep -c "ipucu" "$K/log.txt"); S=$(grep "ipucu" "$K/log.txt" | tail -1)
  if [ "$N" -gt "$SAY" ]; then
    SAY=$N; sleep 1.5; cek "02-ogretici-$N"
    case "$S" in *"ipucu <>"*) adb shell input swipe 420 900 180 900 90;; *"ipucu ^"*) adb shell input swipe 360 1000 360 700 90;; *"ipucu _"*) adb shell input swipe 360 700 360 1000 90;; *"ipucu >"*) adb shell input swipe 250 900 480 900 90; sleep .6; adb shell input swipe 250 900 480 900 90;; esac
    echo "$S" >> "$K/sonuc.txt"
  fi
  [ "$SAY" -ge 6 ] && break; sleep 1
done
[ "$SAY" -ge 6 ] || { echo "OLMADI: öğretici ($SAY/6)" >> "$K/sonuc.txt"; HATA=1; }
adim ogretici-bitti; for i in 1 2 3 4; do sleep 7; cek "03-kosu-$i"; adb shell input swipe 360 700 360 1000 90; done
adb shell dumpsys audio | grep -iE "u/pid|state:started|$PK" | head -8 > "$K/ses.txt"; adb shell dumpsys media.audio_flinger | grep -iE "frames written|Total writes|underrun" | head >> "$K/ses.txt"
# arka plana at, geri gel: mola ekranı beklenir
adb shell input keyevent HOME; sleep 2; adb shell am start -n $PK/.AnaEkran > /dev/null; sleep 5; cek 04-donus; kayit
grep -qE "ekran (DUR|SON)" "$K/log.txt" || { echo "OLMADI: mola" >> "$K/sonuc.txt"; HATA=1; }
adim yatay
adb shell settings put system user_rotation 1; sleep 6; cek 05-yatay; adb shell settings put system user_rotation 0; sleep 4
# geri tuşu ile devam, sonra yumak sökülene kadar koş
adb shell input keyevent BACK; sleep 3; cek 06-devam
adim sonuc-bekleniyor; for _ in $(seq 30); do kayit; grep -q "ekran SON" "$K/log.txt" && break; sleep 5; done; sleep 5; cek 07-sonuc; adim sonuc; grep -q "ekran SON" "$K/log.txt" || echo "NOT: koşu bitmedi" >> "$K/sonuc.txt"
adb shell input keyevent BACK; sleep 3; cek 08-menu; adb shell input tap 205 1330; sleep 5; cek 09-atolye
adb shell dumpsys meminfo $PK | grep -E "TOTAL|Graphics|Native Heap|Dalvik Heap" > "$K/bellek.txt"; adb shell pidof $PK > /dev/null || { echo "OLMADI: süreç kapanmış" >> "$K/sonuc.txt"; HATA=1; }
kayit; if grep -q "FATAL EXCEPTION\|acilamadi" "$K/log.txt"; then echo "OLMADI: çökme" >> "$K/sonuc.txt"; HATA=1; fi
[ $HATA = 0 ] && echo "TAMAM" >> "$K/sonuc.txt"; adim bitti; cat "$K/sonuc.txt"; exit $HATA
