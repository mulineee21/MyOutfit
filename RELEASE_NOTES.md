# 🎉 MyOutfit v2.1.0 - Comercios Locales Cercanos, Tiendas Online y Rediseño Editorial

Nueva versión oficial de **MyOutfit**, desarrollada por **Joel Molina** ([@mulineee21](https://github.com/mulineee21)). Esta actualización estrena un **buscador de ropa enfocado en el comercio local cercano** (con tiendas online integradas en segundo plano) y renueva por completo la experiencia visual del **Armario Digital**, el **Lookbook de Inspiraciones** y el **Recomendador con IA**.

---

## ✨ Novedades principales en la v2.1.0

### 🏪 1. Buscador de Ropa: Comercio Local Primero + Tiendas Online
- **Prioridad al comercio local cercano:** Busca cualquier prenda (por ejemplo *"botas negras"*, *"abrigo lana"* o *"bolso negro"*) y descubre primero las **zapaterías, boutiques, tiendas de ropa, vintage/2ª mano y deportes cercanos** a tu ubicación real usando OpenStreetMap (sin necesidad de claves de pago).
- **Ranking inteligente local-first:** Detecta automáticamente el tipo de prenda que buscas y prioriza comercios locales independientes especializados cerca de ti, con filtro rápido **"Solo comercio local"**, distancia exacta, dirección, horarios y botón **"Cómo llegar"** en Google Maps.
- **GPS o búsqueda manual por ciudad/barrio:** Usa tu ubicación actual o escribe cualquier ciudad, barrio o código postal con radio ajustable (`1 km`, `3 km`, `5 km`, `10 km`).
- **Tiendas online en segundo plano:** Debajo de las opciones cercanas, accede con un toque a búsquedas ya preparadas en **Amazon, SHEIN, Zalando, Vinted, Zara, ASOS, El Corte Inglés y Google Shopping**.
- **Hub Tiendas + Mis Deseos:** La 4ª pestaña integra de forma fluida **Buscar tiendas** y **Mis deseos**, permitiendo guardar cualquier tienda física o búsqueda online en tu Lista de Deseos y saltar desde cualquier deseo guardado directamente al buscador de tiendas.

### 🎨 2. Rediseño Editorial del Recomendador con IA
- **Tarjeta de estilista renovada:** Interfaz mucho más limpia, estilizada y atractiva para elegir tu plan del día, estilo deseado y activar la inspiración de tu Lookbook.
- **Tarjetas de outfits recomendados mejoradas:** Presentación tipo editorial de las prendas seleccionadas de tu propio armario con mejor jerarquía visual, contraste y acciones rápidas para guardar, probar o registrar tu outfit.

### 📸 3. Nueva experiencia al subir ropa e inspiraciones de famosos
- **Subida guiada por tarjetas en Armario Digital y Lookbook:** Flujo visual renovado y más atractivo para añadir o editar prendas de tu armario y looks de inspiración, con tarjetas secundarias claras para fotografía, categoría, color, estilo y notas.

---

## 🛠️ Mejoras Técnicas y Calidad
- **Suite de pruebas ampliada:** **58/58 tests unitarios** pasando, incluyendo cobertura completa del motor de búsqueda local/online (`ShopDiscoveryTest`), parser OpenStreetMap y ViewModel.
- **Permisos de ubicación responsables:** Declaración de `ACCESS_COARSE_LOCATION` y `ACCESS_FINE_LOCATION` solicitados solo bajo demanda y con alternativa manual por ciudad.
- **Empaquetado oficial firmado:** APK firmado con el certificado oficial de MyOutfit (`keystore/myoutfit-joelmolina.jks`) para actualizar directamente sobre versiones anteriores sin perder datos.

---

## 📱 Requisitos técnicos y compatibilidad
- **Versión mínima:** Android 11 (API 30).
- **Versión objetivo:** Android 17 / API 37.
- **Diseño:** Material Design 3 con modo claro/oscuro adaptativo en Jetpack Compose.

---

## 📦 Archivos descargables
- **`MyOutfit-JoelMolina-v2.1.0.apk`**: APK oficial firmado y listo para instalar en cualquier dispositivo Android 11+.
