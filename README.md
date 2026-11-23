# Front-End Gestor de Cursos

Aplicación móvil Android para que estudiantes y docentes consulten cursos, inscripciones, actividades, recursos, calificaciones y evaluaciones. Consume la API REST del [backend](https://github.com/AndresContreras1034/backend_GestorCursos).

## Tecnologías

- Java (compatibilidad de compilación configurada en Java 11).
- Android Gradle Plugin 9.0.1 y Gradle Wrapper 9.2.1.
- Android SDK 36.1; versión mínima de Android: API 24.
- Retrofit 2.11, Gson y OkHttp para las comunicaciones HTTP.

## Requisitos

- Android Studio compatible con Android Gradle Plugin 9.
- JDK 17 o posterior para ejecutar Gradle.
- Android SDK Platform 36.1 y un emulador o dispositivo Android con API 24 o posterior.
- El backend iniciado y accesible desde el dispositivo.

## Ejecutar

1. Clona el repositorio y ábrelo en Android Studio:

   ```powershell
   git clone https://github.com/AndresContreras1034/Front-End-Gestor-Cursos.git
   cd Front-End-Gestor-Cursos
   ```

2. Sincroniza Gradle y ejecuta la configuración `app` desde Android Studio, o compila el APK de depuración:

   ```powershell
   .\gradlew.bat :app:assembleDebug
   ```

   El APK se genera en `app/build/outputs/apk/debug/app-debug.apk`.

## Conexión con el backend

La URL base se configura en `app/src/main/java/com/example/backendcursos/api/RetrofitClient.java`. El valor predeterminado es `http://10.0.2.2:3000/api/`, que permite al emulador Android acceder al puerto 3000 del equipo anfitrión.

Para usar un dispositivo físico, cambia `10.0.2.2` por la dirección IP del equipo que ejecuta el backend y asegúrate de que ambos dispositivos puedan comunicarse por la red. Inicia el backend siguiendo las instrucciones de su README.

La configuración actual permite HTTP sin TLS para desarrollo local. Para una publicación real, configura HTTPS y una URL segura.

## Estructura principal

- `app/src/main/java/com/example/backendcursos/activities`: pantallas y flujos de la aplicación.
- `app/src/main/java/com/example/backendcursos/api`: cliente Retrofit y contratos de API.
- `app/src/main/java/com/example/backendcursos/models`: modelos de datos.
- `app/src/main/java/com/example/backendcursos/repositories`: acceso a datos y coordinación con la API.
- `app/src/main/res`: recursos y diseños Android.

