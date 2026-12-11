set -e
cd ~/gd-mod/player1000
rm -rf res.zip classes out unsigned.apk aligned.apk Bitwise.apk classes.dex
mkdir -p classes out/lib/arm64-v8a
if [ -f jni/player.c ]; then
  ST_BRIDGE="$HOME/gd-mod/soundtouch-bridge-test/libSoundTouch-test.so"
  test -f "$ST_BRIDGE"
  test -f "$PREFIX/lib/libc++_shared.so"
  cp "$ST_BRIDGE" out/lib/arm64-v8a/libSoundTouch.so
  cp "$PREFIX/lib/libc++_shared.so" out/lib/arm64-v8a/libc++_shared.so
  clang -shared -fPIC -O2 -I ~/gd-mod/soxr-src/src \
      -o out/lib/arm64-v8a/libplayer.so jni/player.c \
      ~/gd-mod/soxr-src/build/src/libsoxr.a \
      -Lout/lib/arm64-v8a -lSoundTouch \
      -L"$PREFIX/lib" -lc++_shared -lm -ldl \
      -Wl,--no-undefined -Wl,-z,max-page-size=16384 -Wl,-rpath-link,"$PREFIX/lib"
else
  cp libplayer-from-apk.so out/lib/arm64-v8a/libplayer.so
fi
# Проверка под телефоны с 16 КБ страницами (Android 15+): у каждой .so выравнивание сегментов >= 0x4000
for so in out/lib/arm64-v8a/*.so; do
  for a in $(readelf -lW "$so" 2>/dev/null | awk '/LOAD/{print $NF}'); do
    if [ $((a)) -lt 16384 ]; then echo "WARN 16KB: $so align=$a"; break; fi
  done
done
proot-distro login debian --bind ~/gd-mod:/work -- bash -lc 'cd /work/player1000 && javac -encoding UTF-8 -source 8 -target 8 -bootclasspath /work/toggle/android.jar -d classes src/com/flacplay/player/*.java 2>&1 | grep -v "^Note\|warning"; test -f classes/com/flacplay/player/MainActivity.class'
dx --dex --output=classes.dex classes
aapt2 compile --dir res -o res.zip
aapt2 link res.zip --manifest AndroidManifest.xml -I ~/gd-mod/toggle/android.jar --min-sdk-version 26 --target-sdk-version 30 --version-code 5 --version-name 3.0.1 -o unsigned.apk
cp classes.dex out/
(cd out && zip -q -r ../unsigned.apk classes.dex lib)
zipalign -p -f 4 unsigned.apk aligned.apk
if [ "${SIGN_APK:-0}" = "1" ]; then
    proot-distro login debian --bind ~/gd-mod:/work -- bash -lc 'cd /work/player1000 && apksigner sign --ks /root/noclip.keystore --ks-key-alias noclip --out Bitwise.apk aligned.apk'
    cp Bitwise.apk ~/storage/downloads/Bitwise_groupselect.apk
else
    echo "SIGN_SKIPPED=1"
    ls -lh aligned.apk
fi
