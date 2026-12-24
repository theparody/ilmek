K=$1; mkdir -p $K; A=$(command -v adb); adb() { timeout 30 $A "$@"; }
adb shell wm size 720x1520; adb shell wm density 320; adb shell settings put secure immersive_mode_confirmations confirmed; adb logcat -c
adb install -r Ilmek-*.apk; adb shell am start -W -n com.febihub.ilmek/.AnaEkran | tee $K/sonuc.txt
for i in 1 2 3 4 5 6; do sleep 12; date +%T | tee -a $K/sonuc.txt; adb logcat -d -v time -s ILMEK:V AndroidRuntime:E > $K/l.txt && cp $K/l.txt $K/log.txt; adb exec-out screencap -p > $K/$i.png; ls -l $K/$i.png | tee -a $K/sonuc.txt; [ $i = 3 ] && adb shell input tap 360 1000; done
cat $K/log.txt; true
