#!/usr/bin/env bash
# Yayınlanacak APK'yı gerçek bir Android'de (emülatör) kurar, dokunarak oynar, ekran görüntüsü ve kayıt toplar.
set -u
APK="$1"; K="$2"; mkdir -p "$K"; PK=com.febihub.ilmek; HATA=0; ADB=$(command -v adb)
adb() { timeout 60 "$ADB" "$@"; }                       # takılan komut denemeyi kilitlemesin
adim() { echo "$(date +%T) $*" | tee -a "$K/adim.txt"; }
( sleep 1260; echo "OLMADI: süre doldu" >> "$K/sonuc.txt"; kill -TERM $$ ) > /dev/null 2>&1 & SURE=$!
trap 'C=$(pgrep -P $SURE); kill $SURE $C 2>/dev/null; exit ${HATA:-1}' EXIT TERM
adim basladi
# konumlar ekranın binde biri olarak
dokun() { adb shell input tap $((W*$1/1000)) $((H*$2/1000)); }
kay() { adb shell input swipe $((W*$1/1000)) $((H*$2/1000)) $((W*$3/1000)) $((H*$4/1000)) 90; }
cek() { adb exec-out screencap -p > "$K/$1.png"; }
kayit() { adb logcat -d -v time -s ILMEK:V AndroidRuntime:E > "$K/log.txt" 2>/dev/null; }
bekle() { for _ in $(seq "$2"); do kayit; grep -q "$1" "$K/log.txt" && return 0; sleep 1; done; echo "OLMADI: $1" | tee -a "$K/sonuc.txt"; HATA=1; return 1; }
W=540; H=1140; adb shell wm size ${W}x$H; adb shell wm density 240; adb shell settings put global hide_error_dialogs 1; adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 0
adb shell settings put secure immersive_mode_confirmations confirmed; adb logcat -c
adim kurulum; timeout 180 "$ADB" install -r "$APK" || { HATA=1; exit 1; }
{ adb shell getprop ro.build.version.release; adb shell dumpsys package $PK | grep -E "versionName|targetSdk|permission\." ; } > "$K/sonuc.txt"
adb shell am start -W -n $PK/.AnaEkran >> "$K/sonuc.txt"; sleep 1; cek 00-acilis
adim acildi; bekle "hazir" 120; adim hazir; sleep 15; cek 01-menu
# yazılım ekran kartı çok yavaş: kayda düşük çizim kalitesi yazıp yeniden aç (yalnız denemede)
adb root > /dev/null 2>&1; sleep 4; timeout 60 "$ADB" wait-for-device; D=/data/data/$PK/shared_prefs; adb shell am force-stop $PK; adb logcat -c
adb shell "mkdir -p $D; echo '<map><string name=\"kayit\">q=6</string></map>' > $D/ilmek.xml; chown -R \$(stat -c %u:%g /data/data/$PK) $D; chmod 771 $D; chmod 660 $D/ilmek.xml; restorecon -R $D"
adb shell am start -W -n $PK/.AnaEkran > /dev/null; bekle "hazir" 120; adim ikinci-acilis; sleep 20; cek 01-menu-hizli
dokun 500 657; bekle "ekran KOS" 60; adim kosu
# öğretici: ekrandaki ipucuna göre gerçek kaydırma
SAY=0
for i in $(seq 150); do
  kayit; N=$(grep -c "ipucu" "$K/log.txt"); S=$(grep "ipucu" "$K/log.txt" | tail -1)
  if [ "$N" -gt "$SAY" ]; then
    SAY=$N; sleep 1.5; cek "02-ogretici-$N"
    case "$S" in *"ipucu <>"*) kay 583 592 250 592;; *"ipucu ^"*) kay 500 657 500 460;; *"ipucu _"*) kay 500 460 500 657;; *"ipucu >"*) kay 347 592 666 592; sleep .6; kay 347 592 666 592;; esac
    echo "$S" >> "$K/sonuc.txt"
  elif [ $((i % 25)) = 0 ] && [ "$SAY" -gt 0 ]; then echo "tekrar: $S" >> "$K/sonuc.txt"; SAY=$((SAY-1)) # yazılım ekran kartında olay kaçabilir
  fi
  [ "$SAY" -ge 5 ] && break; sleep 1
done
[ "$SAY" -ge 5 ] || { echo "OLMADI: öğretici ($SAY/5)" >> "$K/sonuc.txt"; HATA=1; }
adim ogretici-bitti; for i in 1 2 3 4; do sleep 7; cek "03-kosu-$i"; kay 500 460 500 657; done
adb shell dumpsys audio | grep -iE "u/pid|state:started|$PK" | head -8 > "$K/ses.txt"; adb shell dumpsys media.audio_flinger | grep -iE "frames written|Total writes|underrun" | head >> "$K/ses.txt"
# arka plana at, geri gel: mola ekranı beklenir
adb shell input keyevent HOME; sleep 2; adb shell am start -n $PK/.AnaEkran > /dev/null; sleep 10; cek 04-donus; kayit
grep -qE "ekran (DUR|SON)" "$K/log.txt" || { echo "OLMADI: mola" >> "$K/sonuc.txt"; HATA=1; }
adim yatay; for q in 1 2; do ( while :; do :; done ) & done
adb shell settings put system user_rotation 1; sleep 12; cek 05-yatay; adb shell settings put system user_rotation 0; sleep 4
# geri tuşu ile devam, sonra yumak sökülene kadar koş
adb shell input keyevent BACK; sleep 3; cek 06-devam; kill $(jobs -p | tail -2)
adim sonuc-bekleniyor; for _ in $(seq 30); do kayit; grep -q "ekran SON" "$K/log.txt" && break; sleep 5; done; sleep 5; cek 07-sonuc; adim sonuc; grep -q "ekran SON" "$K/log.txt" || echo "NOT: koşu bitmedi" >> "$K/sonuc.txt"
adb shell input keyevent BACK; sleep 3; cek 08-menu; dokun 284 875; sleep 5; cek 09-atolye
adb shell dumpsys meminfo $PK | grep -E "TOTAL|Graphics|Native Heap|Dalvik Heap" > "$K/bellek.txt"; adb shell pidof $PK > /dev/null || { echo "OLMADI: süreç kapanmış" >> "$K/sonuc.txt"; HATA=1; }
[ "$(adb shell dumpsys activity exit-info $PK | grep -c "reason=")" -gt 1 ] && HATA=1
for f in $(adb shell ls /data/anr 2>/dev/null | tr -d "\r"); do adb shell cat "/data/anr/$f" | head -400 > "$K/anr-$f.txt"; done; adb logcat -d -v time | grep -E "ANR|Killing.*ilmek|DEBUG|Input.*timed" | tail -40 > "$K/anr.txt"
kayit; if grep -q "FATAL EXCEPTION\|acilamadi" "$K/log.txt"; then echo "OLMADI: çökme" >> "$K/sonuc.txt"; HATA=1; fi
if [ $HATA != 0 ]; then echo "--- kapanma nedeni"; adb shell dumpsys activity exit-info $PK | head -60; cat "$K/anr.txt"; cat "$K/log.txt"; for f in "$K"/anr-*.txt; do [ -f "$f" ] && grep -E -A32 '^Subject|^"(main|GLThread|ses|RenderThread)' "$f" | head -170; done; fi
[ $HATA = 0 ] && echo "TAMAM" >> "$K/sonuc.txt"; adim bitti; cat "$K/sonuc.txt"; exit $HATA
