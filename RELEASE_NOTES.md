# 🎉 MyOutfit v2.3.0 - Nuevo Estudio Visual en «Mis Deseos» con Tarjetas por Pasos

Nueva actualización de **MyOutfit**, desarrollada por **Joel Molina** ([@mulineee21](https://github.com/mulineee21)). Esta versión rediseña por completo la tarjeta para **añadir y editar prendas en «Mis Deseos»**, unificándola con el estilo editorial por pasos del **Armario Digital** y el **Lookbook de Inspiraciones**.

---

## ✨ Novedades principales en la v2.3.0

### 🎁 1. Rediseño Editorial de la Tarjeta «Nuevo Deseo» y «Editar Deseo»
- **Modal visual en 3 pasos guiados (`WishlistStudioModal`):** Cabecera degradada, píldoras interactivas de progreso (**Foto y link → Prenda → Estilo**) y barra inferior fija con acceso directo **«Guardar ya»** cuando la IA rellena los datos.
- **Paso 1 — Enlace inteligente + Estudio de foto:**
  - Pega cualquier enlace (SHEIN, Zara, Amazon, Vinted…) y deja que la IA extraiga automáticamente foto, tienda, precio, categoría y estilo, con resumen inmediato y botón **«Revisar →»**.
  - **Ahora también con Cámara y Galería:** Sube fotos reales de prendas que hayas visto en un escaparate o comercio cercano (se guardan localmente y se conservan al pasarlas a tu Armario Digital), o pega una URL de imagen manualmente.
- **Paso 2 — Prenda, tienda, categoría y muestras visuales de color:**
  - Tarjetas secundarias limpias para nombre, tienda (con chips rápidos como *Tienda local, Zara, SHEIN, Amazon, Vinted, Zalando*) y precio.
  - Selector visual de **categorías** y **muestras circulares de color** idénticas al Armario Digital + campo para tonos o estampados personalizados.
- **Paso 3 — Etiquetas de estilo, notas y vista previa en vivo:**
  - Chips interactivos (`#Streetwear`, `#Casual`, `#Vintage`, `#Gótico`, `#Elegante`…), botón para añadir estilos propios, notas personales y **tarjeta resumen en directo** antes de guardar.

---

## 🛠️ Mejoras Técnicas y Calidad
- **Soporte completo de fotos locales en «Mis Deseos»:** Tanto las tarjetas de la lista como la acción **«Mover al Armario»** detectan automáticamente si la foto es local o remota sin perder la imagen.
- **Pruebas y compilación verificadas:** **64/64 tests unitarios** pasando y APK firmado con el certificado oficial de MyOutfit (`keystore/myoutfit-joelmolina.jks`) para actualizar sin perder datos.

---

## 📱 Requisitos técnicos y compatibilidad
- **Versión mínima:** Android 11 (API 30).
- **Versión objetivo:** Android 17 / API 37.
- **Diseño:** Material Design 3 con modo claro/oscuro adaptativo en Jetpack Compose.

---

## 📦 Archivos descargables
- **`MyOutfit-JoelMolina-v2.3.0.apk`**: APK oficial firmado y listo para instalar en cualquier dispositivo Android 11+.
