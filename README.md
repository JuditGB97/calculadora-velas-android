# Calculadora de velas (Android)

App Android que muestra la calculadora de velas aromáticas (`assets/index.html`) en un WebView, sin conexión.

## Compilar (Ubuntu)

    apt-get install android-sdk-platform-23 aapt dalvik-exchange zipalign apksigner
    ./build.sh

La clave de firma (`velas.keystore`) no está en el repositorio: guárdala aparte y ponla en esta carpeta antes de compilar.
