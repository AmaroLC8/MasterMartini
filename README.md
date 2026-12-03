# MasterMartini B2B - Aplicación Móvil de Capacitación Técnica

Aplicación móvil desarrollada en **Android (Kotlin + Jetpack Compose)** para **Master Martini Chile SPA**, orientada a la capacitación técnica, uso de insumos y fidelización de clientes B2B (panaderías, pastelerías, chocolaterías y heladerías).

---

## Descripción del Proyecto

El proyecto entrega contenido técnico (recetas con calculadora de rendimiento, catálogo de insumos, cursos online por módulos, masterclasses en video y preguntas al instructor) con accesibilidad pensada para emprendedores y maestros del rubro, muchos de ellos mayores de 50 años: textos grandes (`>= 15–16 sp`), botones y filas táctiles de al menos `48 dp`, íconos acompañados de texto, colores de alto contraste y mensajes de error claros en cada campo.

---

## Integrantes

- Amaro López
- Maximiliano Mella
- Lukas Meza

**Asignatura:** Desarrollo de Aplicaciones Móviles (DSY1105) · Duoc UC

---

## Arquitectura y Tecnologías Aplicadas

- **Lenguaje:** Kotlin
- **Toolkit de UI:** Jetpack Compose + Material Design 3
- **Patrón arquitectónico:** MVVM (Model - View - ViewModel). Las pantallas solo dibujan el estado y las validaciones viven en los ViewModels.
- **Gestión de estado reactivo:** `StateFlow` / `SharedFlow` y `collectAsState()`
- **Navegación:** Navigation Compose (`NavHost`, `rememberNavController`) con barra inferior de 5 secciones (`Inicio`, `Recetas`, `Cursos`, `Favoritos`, `Perfil`)
- **Backend y seguridad:** Microservicios Spring Boot (`usuarios`, `cursos`, `interacciones`) detrás de un **API Gateway** (puerto `8088`) con autenticación **JWT (`Authorization: Bearer`)**
- **Red:** Retrofit + Gson + OkHttp (`authInterceptor` + manejo global de sesión expirada `401`)
- **API externa:** **Open-Meteo** (`ClimaRepository`) para mostrar temperatura y recomendación técnica del taller en la ubicación de la encuesta (Santiago si no la compartió)
- **Multimedia:** **Media3 ExoPlayer** para reproducción de video remoto y **Coil** para carga de imágenes desde **Cloudinary**
- **Persistencia local:** `SharedPreferences` (`AlmacenamientoLocal`: sesión, JWT y encuesta) y **Room** (con KSP) para favoritos y checklists de ingredientes y pasos por receta
- **Ubicación y cámara:** Google Play Services Location (`FusedLocationProviderClient`) y captura/selección de foto del local con subida a Cloudinary
- **Calidad y cobertura:** Pruebas unitarias con Kotest, MockK y JUnit 5 + verificación de cobertura con **Kover (`>= 80%`)**

---

## Estructura de Paquetes

Paquete base: `com.example.mastermartini`

```
com.example.mastermartini
├── MainActivity.kt   → Punto de entrada: tema, NavHost con rutas, sesión JWT y barra inferior
├── model/            → Modelos de dominio, roles (Rol), Plan Pro (AccesoPlanPro) y CalculadoraRendimiento
├── data/             → Repositorios remotos/locales, AlmacenamientoLocal, CatalogoCache y DatosEmpresa
│   ├── local/        → Room: entidades, DAOs (favoritos y checklists) y MasterMartiniDatabase
│   └── remote/       → RetrofitClient, ReglasSesion, EventosSesion, UrlServidor y APIs
├── viewmodel/        → Estado y lógica de pantallas y paneles de gestión
└── ui/
    ├── screens/      → Login, Registro, Recuperar, Home, Recetas, Detalle, Productos, Cursos, Favoritos, Perfil, PlanPro, Encuesta y paneles por rol
    ├── components/   → Componentes reutilizables (ContactoVentas, TarjetaReceta, TarjetaCandadoPlanPro, InsigniaPro, etc.)
    └── theme/        → Colores corporativos, tipografía y tema Material 3
```

---

## Funcionalidades Implementadas

### 1. Autenticación, Roles y Recuperación de Contraseña
- **Registro y edición de perfil:** validaciones en `RegistroViewModel` (nombre `>= 3`, RUT con módulo 11, correo, celular chileno de 9 dígitos, contraseña `>= 4`), foto del local y vibración háptica.
- **Login con JWT:** ingreso por RUT o correo + contraseña contra `/api/usuarios/login`; el token JWT se adjunta automáticamente en las peticiones protegidas y cierra sesión si expira (`401`).
- **Recuperación de contraseña:** flujo de solicitud de código y restablecimiento desde `RecuperarPasswordScreen`.
- **4 roles con paneles dedicados:**
  - `CLIENTE`: acceso a recetas, productos, cursos, favoritos, encuesta y estado de Plan Pro.
  - `INSTRUCTOR`: crear/editar cursos y responder preguntas pendientes (con prioridad para alumnos Plan Pro).
  - `VENTAS`: gestión de clientes y activación/desactivación del **Plan Pro**.
  - `ADMINISTRADOR`: gestión completa de usuarios, roles, cursos y preguntas.

### 2. Recetas, Productos y Calculadora de Rendimiento
- **Catálogo de recetas e insumos:** consumo remoto vía API Gateway (`/api/recetas`, `/api/productos`), búsqueda, filtros y enlace directo entre cada receta y su insumo Master Martini.
- **Checklists persistentes en Room:** ingredientes marcados y pasos completados se guardan localmente por receta.
- **Calculadora de rendimiento:** ajusta automáticamente las cantidades de ingredientes según unidades deseadas o multiplicadores (`x0,5`, `x1`, `x2`, `x3`) para facilitar cotizaciones B2B con Ventas (`ContactoVentas` por WhatsApp, correo o llamada).

### 3. Academia B2B (Cursos Online) y Plan Pro
- **Cursos por módulos y lecciones:** inscripción remota, avance porcentual por lección, **Certificado B2B** al 100 % y sección de preguntas al instructor.
- **Plan Pro:** acceso a cursos intermedios/avanzados, recetas exclusivas `PLAN PRO` y respuesta prioritaria en preguntas (`$9.990/mes` o activado sin costo por Ventas para clientes con compra mensual recurrente).

### 4. Favoritos, Encuesta GPS y Clima del Taller
- **Favoritos en Room:** contador reactivo en la barra superior y pantalla dedicada.
- **Encuesta de Preferencias y Ubicación (GPS):** selección de intereses (`Checkbox`), nivel técnico (`RadioButton`) y captura de ubicación con `FusedLocationProviderClient`.
- **Condiciones del taller (Open-Meteo):** muestra en Perfil la temperatura actual en la ubicación del taller (coordenadas del GPS de la encuesta; Santiago si se respondió sin GPS) con recomendación técnica para templado de chocolate o manejo de cremas.

### 5. Multimedia en la Nube
- Reproducción de videos de recetas y cursos con **Media3 ExoPlayer** e imágenes desde **Cloudinary** con **Coil**.

### 6. Privacidad
- **Política de privacidad** (`PoliticaPrivacidadScreen`, ruta `privacidad`): qué datos pedimos, para qué los usamos y tus derechos (versión 1.0). Se abre desde el Registro y el Perfil.
- **Consentimiento al registrarse:** casilla obligatoria "Acepto la política de privacidad"; la app envía `aceptaPrivacidad: true`.
- **Ubicación explicada:** antes de pedir el permiso de GPS en la encuesta se explica para qué se usa; se puede guardar la encuesta sin compartirla.
- **Eliminar mi cuenta** (Perfil, salvo Administrador): confirma escribiendo `ELIMINAR`, llama a `DELETE api/usuarios/yo` y borra todo lo del celular (sesión, token, encuesta, foto y favoritos).

> **Importante:** el texto de la política de privacidad (`data/PoliticaPrivacidad.kt`) es una **base** con fines académicos y **debe validarlo el equipo legal de la empresa** antes de publicarse.

---

## Requisitos

- Android Studio reciente (con soporte para AGP 9 y `compileSdk` 37).
- `minSdk` 24 (Android 7.0) y `targetSdk` 36.
- Emulador o dispositivo físico con Google Play Services (para GPS).

---

## Pasos para Ejecutar el Proyecto

1. **Clonar el repositorio:**
   ```bash
   git clone https://github.com/AmaroLC8/MasterMartini.git
   ```
2. **Abrir el proyecto en Android Studio:** `File → Open` y seleccionar la carpeta `MasterMartini`.
3. **Esperar el Sync de Gradle:** Android Studio descarga las dependencias automáticamente. Si no parte solo, usar `File → Sync Project with Gradle Files`.
4. **Crear o elegir un emulador:** `Device Manager → Create Virtual Device`, o conectar un celular/tablet con la depuración USB activada.
5. **Ejecutar:** seleccionar el dispositivo y presionar **Run** (▶) o `Shift + F10`.

### Formas de conectar la app en debug

La conexión se elige en `local.properties` (en la raíz del proyecto, no se sube a Git). Después de cambiarlo, hacer **Sync** y volver a ejecutar.

| Modo | Qué poner en `local.properties` | A dónde se conecta |
|---|---|---|
| **1. AWS (por defecto)** | Nada | API Gateway en AWS EC2 (`http://23.21.158.137:8088/`) |
| **2. Docker local** | `servidor.url=http://10.0.2.2:8088/` | API Gateway del `docker compose` en el PC (puerto 8088) |
| **3. Microservicios en IntelliJ** | `servidor.url=http://10.0.2.2:8088/` | API Gateway corriendo en IntelliJ (puerto 8088), igual que con Docker |

- `10.0.2.2` es la dirección del PC vista desde el emulador.
- **Modo 3:** levantar en IntelliJ los **4 servicios**: usuarios (9091), cursos (9092), interacciones (9093) y el **API Gateway (8088)**. Usuarios y gateway necesitan la variable de entorno `JWT_SECRET` con el **mismo valor**, porque usuarios firma el token y el gateway lo revisa. Se define en **Run → Edit Configurations → Environment variables** de cada uno.
- Para volver a AWS, borrar la línea `servidor.url`.
- La app agrega el token JWT (`Authorization: Bearer ...`) en cada petición, salvo en login, registro y recuperar contraseña. El gateway revisa el token y agrega `X-Usuario-Id` al reenviar la petición a cada microservicio. Si el servidor responde 401 a una petición con token, la sesión se cierra y la app vuelve al login con el aviso "Tu sesión expiró, vuelve a iniciar sesión".

> **Nota sobre `servidor.host`:** esa propiedad conecta la app directo a los puertos 9091-9093, sin pasar por el gateway. Como la app ya no manda `X-Usuario-Id` y sin gateway nadie lo agrega, **solo sirve para probar endpoints públicos** (por ejemplo, ver cursos, recetas y productos). Todo lo que necesita sesión falla. Si existe, manda sobre `servidor.url`, así que hay que borrarla para usar los modos 1, 2 o 3.

### Probar en un dispositivo físico

El celular no ve `10.0.2.2`. En los modos 2 y 3 (gateway en el PC, puerto 8088) se redirige ese puerto por USB y se usa `localhost`:

1. En el celular: **Ajustes → Acerca del teléfono**, tocar 7 veces "Número de compilación" y luego activar **Opciones de desarrollador → Depuración USB**.
2. Conectar el celular por USB y aceptar el aviso de depuración.
3. En PowerShell, ejecutar (cambiar `TU_USUARIO` si el SDK está en otra ruta):
   ```
   & "C:\Users\TU_USUARIO\AppData\Local\Android\Sdk\platform-tools\adb.exe" reverse tcp:8088 tcp:8088
   ```
   Hay que repetirlo cada vez que se desconecta el celular.
4. En `local.properties`:
   ```
   servidor.url=http://localhost:8088/
   ```

**Opción por Wi-Fi:** con el celular y el PC en la misma red, usar la IP del PC (se ve con `ipconfig`):
```
servidor.url=http://192.168.1.15:8088/
```
Luego hacer **Sync** y volver a ejecutar. Para volver a AWS, borrar la línea.

En **release** la app siempre usa el API Gateway de AWS (`URL_SERVIDOR` en `app/build.gradle.kts`).

### Generar APK Release firmado

1. En Android Studio ir a **Build → Generate App Bundles / APKs → Generate APKs** (o **Generate Signed App Bundle / APK → APK**).
2. Crear o seleccionar un archivo keystore `.jks` (`Create new...`) con su alias y contraseñas (no subir el `.jks` a Git).
3. Seleccionar el build variant **release** y generar `app-release.apk`.

---

## Cómo Usar la App

1. **Login / Registro:** iniciar sesión con un usuario de prueba (`cliente@example.com`, `instructor@example.com`, `ventas@example.com`, `admin@example.com`, contraseña `Demo1234`) o registrar un nuevo emprendedor.
2. **Inicio y Recetas:** acceder al catálogo de productos, explorar recetas técnicas e insumos, marcar favoritos y calcular ingredientes según el tamaño del pedido.
3. **Cursos:** inscribirse en cursos gratuitos o del Plan Pro, marcar lecciones completadas, hacer preguntas al instructor y descargar/ver el certificado al 100 %.
4. **Perfil y Encuesta:** ver las condiciones del taller (Open-Meteo), completar la encuesta con GPS, revisar beneficios del Plan Pro y acceder a los paneles según el rol.

### Simular la ubicación en el emulador

1. En la barra lateral del emulador, abrir **⋯ (Extended Controls) → Location**.
2. Escribir una latitud y longitud (por ejemplo, Santiago: `-33.4489`, `-70.6693`) o elegir un punto en el mapa.
3. Presionar **Set Location**.
4. Volver a la app y tocar "Usar mi ubicación actual": aparecen las coordenadas.

---

## Pruebas unitarias

Las pruebas están en `app/src/test` y usan **Kotest** (StringSpec), **MockK** y **kotlinx-coroutines-test**. La cobertura se mide con **Kover**. No necesitan emulador ni backend, porque Retrofit, Room y SharedPreferences se simulan con MockK.

**Ejecutar las pruebas y generar el reporte de cobertura** (en Windows, desde la raíz del proyecto):

```
.\gradlew.bat testDebugUnitTest koverHtmlReportDebug
```

**Ver el reporte:** abrir `app/build/reports/kover/htmlDebug/index.html` en el navegador.

**Revisar el mínimo de 80 % de líneas:** `.\gradlew.bat koverVerifyDebug` (falla si la cobertura queda bajo el 80 %; `gradlew build` también lo revisa).

Kover mide solo la lógica (`viewmodel`, `data` y `model`). Esto queda fuera del cálculo:

| Exclusión | Motivo |
|---|---|
| `ui.*` (pantallas, componentes y `theme`) | Son composables visuales y se prueban con pruebas de interfaz, no unitarias. |
| `MainActivity` | Solo arranca Compose y la navegación, no tiene lógica de negocio. |
| `*_Impl` | Código que Room genera automáticamente, no lo escribimos nosotros. |
| `data.remote.*Api` y `*ApiService` | Son interfaces de Retrofit: solo declaran los endpoints y no tienen código. |
| `RetrofitClient` | Solo configura Retrofit y OkHttp. En las pruebas se reemplaza con `mockkObject`. |
| `MasterMartiniDatabase` | Solo crea la base de datos Room, y para eso necesita un dispositivo Android. |
| `FotoRepository` | Solo envuelve la cámara y la galería de Android. |
| `UbicacionRepository` | Solo envuelve el GPS de Google Play Services. |
| `CloudinaryRepository` | Solo lee el archivo del dispositivo y lo sube con Retrofit. |
| `CertificadoGenerador` | Solo dibuja el certificado con `Canvas` y lo guarda con `PdfDocument`, `Bitmap`, `MediaStore` y `FileProvider`, que necesitan un dispositivo Android. Sus datos (fecha, código, nombre de archivo y texto) están en `model/Certificado.kt` y sí se prueban. |

---

## Nota

Todos los datos de la aplicación (usuarios, cursos, recetas, insumos y perfiles) son **sintéticos** y el proyecto tiene **fines exclusivamente académicos** para la asignatura DSY1105 de Duoc UC.
