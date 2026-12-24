K=$1; mkdir -p $K; A=$(command -v adb); adb() { timeout 60 $A "$@"; }; PK=com.febihub.ilmek; D=/data/data/$PK/shared_prefs
yaz() { echo "$(date +%T) $* pid=$(adb shell pidof $PK)" | tee -a $K/adim.txt; }
adb root; sleep 4; adb wait-for-device; adb shell wm size 540x1140; adb shell wm density 240; adb shell settings put secure immersive_mode_confirmations confirmed; adb shell settings put system accelerometer_rotation 0; adb logcat -c
adb install -r Ilmek-*.apk; adb shell "mkdir -p $D; echo '<map><string name=\"kayit\">q=6
o=true</string></map>' > $D/ilmek.xml; chown -R \$(stat -c %u:%g /data/data/$PK) $D; chmod 771 $D; chmod 660 $D/ilmek.xml; restorecon -R $D"
adb shell am start -W -n $PK/.AnaEkran; sleep 20; yaz acildi; adb shell input tap 270 750; sleep 15; yaz kosu
for i in 1 2 3 4 5; do
  adb shell input keyevent HOME; sleep 3; adb shell am start -n $PK/.AnaEkran > /dev/null; sleep 8; yaz "$i donus"
  adb shell settings put system user_rotation 1; sleep 10; yaz "$i yatay"; adb exec-out screencap -p > $K/$i-yatay.png
  adb shell settings put system user_rotation 0; sleep 6; adb shell input keyevent BACK; sleep 8; yaz "$i geri"; adb exec-out screencap -p > $K/$i-dik.png
  adb shell ls -la /data/anr | tee -a $K/adim.txt; P=$(adb shell pidof $PK); [ -z "$P" ] && break
done
for f in $(adb shell ls /data/anr); do adb shell cat /data/anr/$f > $K/$f.txt; done
adb logcat -d -v time > /tmp/l.txt; grep -E "ILMEK|ANR|ActivityManager|AndroidRuntime|DEBUG|libc|lowmemory|Input.*timed|Killing" /tmp/l.txt | tail -200 > $K/log.txt; true
