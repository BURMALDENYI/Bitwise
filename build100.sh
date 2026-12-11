set -e
cd ~/gd-mod/player100
rm -rf classes out unsigned.apk aligned.apk Bitwise.apk classes.dex
mkdir -p classes out/lib/arm64-v8a
if [ -f jni/player.c ]; then
  clang -shared -fPIC -O2 -I ~/gd-mod/soxr-src/src -o out/lib/arm64-v8a/libplayer.so jni/player.c ~/gd-mod/soxr-src/build/src/libsoxr.a -lm -ldl
else
  cp libplayer-from-apk.so out/lib/arm64-v8a/libplayer.so
fi
proot-distro login debian --bind ~/gd-mod:/work -- bash -lc 'cd /work/player100 && javac -encoding UTF-8 -source 8 -target 8 -bootclasspath /work/toggle/android.jar -d classes src/com/flacplay/player/*.java 2>&1 | grep -v "^Note\|warning"; test -f classes/com/flacplay/player/MainActivity.class'
dx --dex --output=classes.dex classes
aapt2 link --manifest AndroidManifest.xml -I ~/gd-mod/toggle/android.jar --min-sdk-version 26 --target-sdk-version 30 --version-code 4 --version-name 3.0 -o unsigned.apk
cp classes.dex out/
(cd out && zip -q -r ../unsigned.apk classes.dex lib)
zipalign -p -f 4 unsigned.apk aligned.apk
proot-distro login debian --bind ~/gd-mod:/work -- bash -lc 'cd /work/player100 && apksigner sign --ks /root/noclip.keystore --ks-key-alias noclip --out Bitwise.apk aligned.apk && echo SIGN_OK'
cp Bitwise.apk ~/storage/downloads/Bitwise_multiselect.apk
ls -l ~/storage/downloads/Bitwise_multiselect.apk
