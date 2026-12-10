# App Salud Ame

Proyecto de Android Studio para registrar manualmente lecturas de salud.
La aplicación se muestra como **RitmoVital** en el teléfono.

## Funciones

- Varias lecturas al día, con fecha, hora y una nota opcional.
- Registro de presión arterial (sistólica y diastólica), glucosa y oxigenación en sangre.
- Historial por fecha con opciones para agregar, editar y eliminar registros.
- Promedios diarios y estadísticas mensuales con gráficas por medición.
- Bienvenida inicial y pantalla de presentación.
- Almacenamiento local con Room; funciona sin conexión a Internet.

## Abrir el proyecto

1. Descarga el repositorio desde **Code → Download ZIP** y descomprímelo, o clónalo:
   ```bash
   git clone https://github.com/ameicastt/App-Salud-Ame.git
   ```
2. En Android Studio, elige **Open** y selecciona la carpeta raíz que contiene
   `settings.gradle.kts`. No abras solamente la carpeta `app`.
3. Usa el JDK incluido con Android Studio e instala Android SDK **API 37**.
   El proyecto utiliza Android Gradle Plugin **9.3.3** y Gradle **9.9.1**.
4. Espera a que Gradle sincronice las dependencias. La primera sincronización
   necesita Internet.
5. Selecciona un emulador o teléfono con Android **8.0 (API 26)** o posterior
   y ejecuta la configuración **app**.

`local.properties` es específico de cada computadora; Android Studio lo genera
con la ruta del SDK. El proyecto incluye Gradle Wrapper.

## Tecnologías

Kotlin, Jetpack Compose, Material 3, Room, ViewModel, Flow, Hilt,
Navigation Compose y DataStore Preferences.

Los registros se guardan exclusivamente en el dispositivo. El repositorio
contiene el esquema de Room, no una base de datos con lecturas personales.

## Guía del proyecto

Consulta [LEEME.txt](LEEME.txt) para conocer las pantallas, la estructura del código
y los cálculos de promedios.

Referencias utilizadas en la materia:

- [Ejemplo de Room](https://github.com/Instituto-Tecnologico-de-la-Laguna/room)
- [Ejemplo de onboarding](https://github.com/jmot4/OnBoardingApp)
- [Prácticas de Android](https://github.com/Instituto-Tecnologico-de-la-Laguna/myapp)
