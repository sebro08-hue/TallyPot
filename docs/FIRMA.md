# Firma de la app (release)

Android solo deja **actualizar** una app si la versión nueva está firmada con la **misma clave**
que la instalada. Si la clave se pierde, ya no se puede actualizar TallyPot en el teléfono:
habría que desinstalarla, y **eso borra los datos**.

## 1. Crear la clave (una sola vez)

Guárdela **fuera** del proyecto (nunca en git):

```bash
mkdir -p ~/claves
keytool -genkeypair -v -keystore ~/claves/tallypot-release.jks -alias tallypot -keyalg RSA -keysize 4096 -validity 10000
```

`keytool` pide una contraseña y unos datos (nombre, organización, país: `CR`). Los datos pueden ser simples.

## 2. Decirle a Gradle dónde está

Copie el ejemplo y complete los valores:

```bash
cp keystore.properties.example keystore.properties
```

```properties
storeFile=/home/USUARIO/claves/tallypot-release.jks
storePassword=la-contraseña
keyAlias=tallypot
keyPassword=la-contraseña
```

`keystore.properties`, `*.jks` y `*.keystore` están en `.gitignore`.

## 3. Compilar el APK firmado

```bash
./gradlew assembleRelease
```

Queda en `app/build/outputs/apk/release/app-release.apk`. Sin `keystore.properties`, Gradle genera
`app-release-unsigned.apk`, que **no se puede instalar**. A propósito no se usa la clave de debug como
respaldo: una app firmada con otra clave no se puede actualizar después.

## 4. Respaldar la clave ⚠️

Guarde **el archivo `.jks` y la contraseña** en al menos dos lugares, por ejemplo un gestor de
contraseñas y una memoria USB o la nube personal. Sin ellos no hay actualizaciones.

## Antes de cada versión nueva

En `app/build.gradle.kts` suba `versionCode` (1 → 2 → 3…) y ajuste `versionName`.
Android no instala encima una versión con un `versionCode` igual o menor.
