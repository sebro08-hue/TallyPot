# TallyPot 🍲

[![Android CI](https://github.com/sebro08-hue/TallyPot/actions/workflows/android-ci.yml/badge.svg)](https://github.com/sebro08-hue/TallyPot/actions/workflows/android-ci.yml)

<img src="docs/icon-preview.svg" alt="Ícono de TallyPot" width="360">

App Android para pequeños negocios de comida casera: calcula **cuánto cobrar** por cada producto
a partir de su receta, y lleva el control de **pedidos y pagos** de los clientes.

Pensada para Costa Rica: precios en colones, redondeados hacia arriba a ₡100, y SINPE Móvil como método de pago.

## Funciones

**Fase 1 — Productos (lista)**
- Catálogo de ingredientes con lo que se compra y su precio (se actualiza una vez y todos los productos se recalculan).
- Receta por producto: ingredientes con conversión de unidades (g, kg, lb, ml, L, cdta, cda, taza, unidad).
- Otros costos: empaque (por unidad), gas/electricidad (por tanda) y mano de obra (minutos × valor de la hora).
- Precio sugerido con margen configurable (40 % por defecto) y opción de fijar un precio propio, mostrando la ganancia real.

**Fase 2 — Clientes y pedidos (lista)**
- Clientes con teléfono opcional y cuánto debe cada uno.
- Pedidos con varios productos y total automático; el cliente se puede crear desde el mismo pedido.
- Estado de pago (pendiente/pagado) y método: SINPE Móvil, efectivo, transferencia u otro.
- Resumen de lo que está por cobrar y de las ventas y ganancia del mes; filtro por cobrar / pagados / todos.
- El precio y el costo se congelan en cada venta para que el historial no cambie.

**Fase 3 — Extras (lista)**
- Cobro por WhatsApp: un botón arma el recordatorio con lo que pidió, el total y el número de SINPE Móvil (configurable en Ajustes).
- Lista de compras para los pedidos pendientes: calcula tandas completas y suma los ingredientes en la unidad en que se compran, con costo estimado.
- Resumen de ventas por mes: vendido, ganancia, pedidos, lo que falta cobrar y los productos más vendidos.

## Cómo se calcula el precio

```
costoTanda    = Σ ingredientes + otros costos + (minutos / 60 × valor hora)
costoUnitario = costoTanda / unidades que rinde
precio        = costoUnitario / (1 − margen)   → redondeado hacia arriba a ₡100
```

El margen se calcula **sobre el precio de venta**: con 40 %, de cada ₡1.000 que se cobran, ₡400 son ganancia.

## Stack

| | |
|---|---|
| Lenguaje | Kotlin 2.4 |
| UI | Jetpack Compose + Material 3 |
| Arquitectura | MVVM + Repository, StateFlow |
| Inyección de dependencias | Hilt |
| Base de datos | Room (SQLite local; el esquema se exporta a `app/schemas/`) |
| Navegación | Navigation Compose con rutas tipadas (kotlinx.serialization) |
| Pruebas | JUnit 4 |

Requisitos: Android 8.0 (API 26) o superior.

## Estructura

```
app/src/main/java/com/tallypot/app/
├── domain/            # Lógica pura, sin Android: unidades, precios y totales de pedidos
├── data/
│   ├── local/         # Room: entidades, DAOs, base de datos
│   └── repository/    # Fuente única de datos para los ViewModels
├── di/                # Módulos de Hilt
└── ui/
    ├── common/        # Componentes y formato de colones
    ├── navigation/    # Rutas y barra inferior
    ├── products/      # Lista, editor y ajustes
    ├── ingredients/   # Catálogo de ingredientes
    ├── customers/     # Clientes
    └── orders/        # Lista de pedidos y nuevo pedido
```

## Instalar

Descargue el APK de la [última versión](https://github.com/sebro08-hue/TallyPot/releases/latest).
Guía paso a paso: [docs/INSTALAR.md](docs/INSTALAR.md).

## Desarrollo

Abrir el proyecto en Android Studio y presionar **Run**, o desde la terminal:

```bash
./gradlew assembleDebug        # compilar el APK
./gradlew testDebugUnitTest    # pruebas unitarias
```

Cada push a `main` y cada pull request corre en GitHub Actions: pruebas unitarias, lint y compilación.
El APK de cada corrida queda descargable en la pestaña **Actions** (artifact `tallypot-debug-apk`).

### Versión firmada

La firma de release se lee de `keystore.properties` (fuera de git). Cómo crear la clave,
compilar y respaldarla: [docs/FIRMA.md](docs/FIRMA.md).
