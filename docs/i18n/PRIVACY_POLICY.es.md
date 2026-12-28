# Política de Privacidad — CoatCrew

**Fecha de vigencia:** 28 de diciembre de 2026  
**Editor:** Northfield Software LTD (`89 Queens Head Road, Birmingham, UK`)  
**Contacto:** `maanindersinghsidhu@gmail.com`

## 1. Funcionamiento Local y Sin Conexión
CoatCrew almacena tus presupuestos de pintura, medidas de estancias, ajustes de sustratos y pinturas personalizadas localmente en tu dispositivo mediante Room y Jetpack DataStore. No se requiere ninguna cuenta ni conexión a internet para el calculador principal, exportación de CSV o cronógrafo de obra.

## 2. Sincronización Cloud y Funciones IA Opcionales (Pro)
- **Inicio de sesión opcional con Google:** Si decides iniciar sesión con Google en los ajustes, tus presupuestos y ajustes previos se sincronizan exclusivamente bajo tu registro privado en nuestra base de datos segura en la nube Firestore (`coat-crew` en el proyecto de Firebase `fleet-04-maani`).
- **Evaluador IA por Foto:** Cuando seleccionas una foto mediante el selector de fotos de Android para su inspección Pro por IA, la imagen redimensionada se envía de forma segura a Firebase AI Logic (`gemini-2.5-flash`) únicamente para devolver estimaciones estructuradas de capas y preparación. CoatCrew nunca lee tu galería en segundo plano.
- **Google Play Billing:** Las suscripciones y desbloqueos vitalicios se procesan directamente a través de Google Play. CoatCrew no recopila ni almacena números de tarjetas de pago.

## 3. Permisos y Eliminación de Datos
CoatCrew solicita cero permisos peligrosos en tiempo de ejecución (sin ubicación en segundo plano, sin contactos, sin permisos de cámara). Puedes eliminar presupuestos locales en cualquier momento desde Ofertas Guardadas, cerrar sesión en Ajustes o enviar un correo a `maanindersinghsidhu@gmail.com` para solicitar la eliminación de registros en la nube.