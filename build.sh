#!/bin/sh
set -e
cd "$(dirname "$0")"
SDK=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf build; mkdir -p build/gen build/classes
aapt package -f -m -0 arsc -J build/gen -M AndroidManifest.xml -S res -A assets -I $SDK -F build/unsigned.apk
javac --release 8 -nowarn -Xlint:-options -classpath $SDK -d build/classes build/gen/com/velas/calculadora/R.java src/com/velas/calculadora/MainActivity.java
dalvik-exchange --dex --output=build/classes.dex build/classes
(cd build && aapt add unsigned.apk classes.dex >/dev/null)
zipalign -f -p 4 build/unsigned.apk build/aligned.apk
apksigner sign --ks velas.keystore --out CalculadoraVelas.apk build/aligned.apk
echo "Listo: CalculadoraVelas.apk"
