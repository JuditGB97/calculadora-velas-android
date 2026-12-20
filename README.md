# Calculadora de velas (Android)

App Android que muestra la calculadora de velas aromáticas (`assets/index.html`) en un WebView, sin conexión.

## Compilar (Ubuntu)

    apt-get install android-sdk-platform-23 aapt dalvik-exchange zipalign apksigner
    ./build.sh

La clave de firma (`velas.keystore`) no está en el repositorio: guárdala aparte y ponla en esta carpeta antes de compilar.

## Actualizaciones automáticas

Desde la versión 1.6, la app descarga la calculadora (`assets/index.html`) de la rama `main` de este repositorio (tiene que ser público) al abrirse, y avisa con «Hay una versión nueva → Actualizar».

Para publicar un cambio de la calculadora sin generar APK:

1. Sube en `assets/index.html` el número de `<meta name="web-version" content="N">`.
2. Fusiona el cambio en `main`.

Solo hace falta un APK nuevo si cambia la parte Android (`MainActivity.java`, el manifiesto o los iconos). Si la página nueva necesita algo de esa parte, sube `NATIVE_VERSION` en `MainActivity.java` y `<meta name="min-native">` en la página: los móviles con un APK antiguo no la descargarán hasta actualizar el APK.

Si una página descargada no arranca en 8 segundos, la app la borra y vuelve a la que trae el APK.
