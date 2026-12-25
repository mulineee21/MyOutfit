# 🎉 MyOutfit v2.2.0 - Registro de Compras con Auto-Armario, Búsqueda Estilo Google Maps y Filtro Antibazares

Nueva actualización de **MyOutfit**, desarrollada por **Joel Molina** ([@mulineee21](https://github.com/mulineee21)). Esta versión da un gran salto de precisión y utilidad en el **Buscador de Tiendas Locales y Online**, incorporando resultados mucho más precisos (libres de bazares multiprecio), soporte opcional en vivo de **Google Places API (Google Maps)** y un nuevo sistema para **registrar visitas y compras en tiendas con guardado automático en tu Armario Digital**.

---

## ✨ Novedades principales en la v2.2.0

### 🛍️ 1. Registro de Visitas y Compras + Guardado Automático en el Armario
- **Botón «Compré aquí» en cada tienda:** Disponible tanto en las tarjetas de **comercios locales cercanos** como en las de **tiendas online** (Amazon, SHEIN, Zalando, Vinted, Zara, ASOS, El Corte Inglés…), además de un acceso directo **`Registrar compra`** para añadir cualquier tienda manualmente.
- **Autocompletado inteligente:** A partir de tu búsqueda actual (por ejemplo *"botas negras"* o *"abrigo camel"*), la app sugiere automáticamente el nombre de la prenda, la categoría del armario y el color.
- **Guardado automático en el Armario Digital:** Al registrar la compra, puedes hacer una foto con cámara o subirla desde la galería, añadir precio, estilo y notas, y con la opción **Guardar automáticamente en mi Armario Digital** activada, la prenda pasa directamente a tu armario lista para combinarse con la IA.
- **Historial de compras y visitas:** Consulta cuántas compras has hecho en comercios locales frente a tiendas online, identifica al instante las prendas que ya están en tu armario o añádelas con un toque más adelante.

### 🎯 2. Filtro Estricto de Moda (Adiós Bazares y Multiprecio)
- **Limpieza inteligente de resultados cercanos:** Se ha endurecido el motor de filtrado (`StoreQueryMatcher.isValidFashionStore`) para descartar bazares chinos, tiendas multiprecio, "todo a 100", ferreterías, arreglos de ropa, ropa laboral y grandes almacenes genéricos que se colaban en los resultados de OpenStreetMap.
- **Búsqueda fiel por categoría:** Cuando buscas algo específico (como *"botas negras"*), ya no se rellenan resultados con tiendas de categorías que no encajan.

### 🗺️ 3. Integración con Google Places API (New) — Resultados Reales de Google Maps
- **Motor híbrido (`HybridNearbyStoreService`):** Permite conectar opcionalmente una clave de **Google Places API (New)** desde la app (o `local.properties`) para obtener **los mismos comercios reales, valoraciones, reseñas y estado «Abierto ahora» que Google Maps**.
- **Respaldo gratuito automático:** Si no configuras clave de Google Places o se alcanza la cuota, la app sigue funcionando con OpenStreetMap mejorado con el nuevo filtro estricto de tiendas de moda.
- **Acceso directo a Google Maps:** Banner rápido para abrir la búsqueda exacta de tu prenda y zona directamente en Google Maps cuando quieras explorar aún más comercios.

---

## 🛠️ Mejoras Técnicas y Calidad
- **Migración segura de base de datos (`Room v2 → v3`):** Añadida `MIGRATION_2_3` no destructiva con la nueva tabla `store_purchases`, preservando el 100% de tus prendas, outfits, lookbook y lista de deseos al actualizar.
- **Suite de pruebas ampliada:** **64/64 tests unitarios** pasando, cubriendo filtro antibazares, parser de Google Places, inferencia de categoría/color y flujo completo de registro de compras con auto-armario.
- **APK oficial firmado:** Firmado con el certificado oficial de MyOutfit (`keystore/myoutfit-joelmolina.jks`) para actualizar sobre `v2.1.0` o anteriores sin reinstalar.

---

## 📱 Requisitos técnicos y compatibilidad
- **Versión mínima:** Android 11 (API 30).
- **Versión objetivo:** Android 17 / API 37.
- **Diseño:** Material Design 3 con modo claro/oscuro adaptativo en Jetpack Compose.

---

## 📦 Archivos descargables
- **`MyOutfit-JoelMolina-v2.2.0.apk`**: APK oficial firmado y listo para instalar en cualquier dispositivo Android 11+.
