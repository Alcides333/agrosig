---
name: pantalla-movil
description: Procedimiento para agregar una pantalla nueva en agrosig-mobile (estados cargando/vacío/error, anti doble envío, montos en pesos, llamadas Axios), siguiendo los patrones ya usados en inventario/ventas/créditos. Úsala antes de escribir una pantalla nueva.
---

Las reglas de UX para el usuario del campo (tamaños de botón, teclado, confirmaciones, vocabulario del negocio, etc.) están en **`CLAUDE.md`, sección "Experiencia de uso para el campo"** — léela ahí, esta skill no la repite. Esto describe solo la mecánica de construcción, tomada de las pantallas ya escritas (`app/(app)/inventario.tsx`, `app/(app)/producto/formulario.tsx`, `app/(app)/venta/registrar.tsx`, `app/(app)/venta/historial.tsx`, `app/(app)/venta/[id].tsx`, `app/(app)/categorias/index.tsx`).

## Estructura de archivos

- Pantalla: `app/(app)/<modulo>/<nombre>.tsx` (o `app/(auth)/...` si es de login/registro). `[id].tsx` para rutas con parámetro dinámico (`useLocalSearchParams`), `?id=` en la query para "crear y editar en la misma pantalla" (ver `producto/formulario.tsx`).
- Tipos: `src/features/<modulo>/types/<modulo>.types.ts`.
- Servicio: `src/features/<modulo>/services/<modulo>Service.ts` — **siempre** usa la instancia de `src/lib/axios.ts` (nunca `fetch` ni una instancia nueva de axios), y siempre retorna `response.data.datos` (el envelope es `{ exito, mensaje, datos, timestamp }`, ver `ApiRespuesta` del backend).

## Componentes a reutilizar (`src/components/ui/`)

- `AppInput` — soporta `isPassword` (mostrar/ocultar ya resuelto) y `error?: string` (borde rojo + texto de ayuda). No dupliques ese comportamiento en la pantalla.
- `AppButton` — prop `loading` desactiva el botón y muestra el spinner; úsala para el anti doble envío (nunca un `disabled` manual aparte). Variantes: `primary` (default), `secondary`, `outline` (texto en color primario, no blanco).
- `AppCard` — contenedor con sombra; `style` acepta arrays (`StyleProp<ViewStyle>`), se puede combinar condicionalmente (`style={[styles.card, condicion && styles.otraCosa]}`).
- `CurrencyText` — formatea pesos colombianos; `style` también acepta arrays.

## Montos en pesos (nunca a mano)

Usa `formatearMiles`/`parsearMiles` de `src/lib/currency.ts` en cualquier `AppInput` de dinero:
```tsx
<AppInput keyboardType="numeric" value={formatearMiles(precio)} onChangeText={(t) => setPrecio(parsearMiles(t))} />
```
El estado de React siempre guarda un `number` limpio (se parsea en cada tecla); nunca debe llegar un string con puntos al backend. Si agregas un campo de dinero nuevo, pruébalo explícitamente (ver la prueba de `formatearMiles`/`parsearMiles` documentada en `docs/PROGRESO.md`, bloque 2).

## Estados de una lista (cargando / vacío / error)

Patrón exacto de `inventario.tsx`/`historial.tsx`: tres ramas antes del `FlatList`, con `ActivityIndicator` para cargando (nunca un `<Text>Cargando...</Text>` suelto), ícono + mensaje + acción sugerida para vacío, mensaje + botón "Reintentar" para error. `RefreshControl` en el `FlatList` para pull-to-refresh. Recarga al volver a la pantalla con `useFocusEffect` — importado de **`@react-navigation/native`, no de `expo-router`** (`expo-router` no lo re-exporta en esta versión; ya nos equivocamos una vez con esto).

## Anti doble envío

El estado `loading` (o `guardando`) que controla `AppButton loading={...}` debe además **cortar en seco** al inicio del handler:
```ts
const handleGuardar = async () => {
  if (loading) return; // no solo el AppButton — el handler mismo también se protege
  ...
};
```
Ver `venta/registrar.tsx` y `producto/formulario.tsx`.

## Manejo de errores del backend

```ts
} catch (error: unknown) {
  const axiosError = error as { response?: { data?: { mensaje?: string } } };
  const mensaje = axiosError?.response?.data?.mensaje || 'No hay conexión. Revisa tu señal e inténtalo de nuevo.';
  Alert.alert('Error', mensaje);
}
```
Si el error es de un campo específico (ej. nombre duplicado, correo repetido), muéstralo en el `error` de ese `AppInput` en vez de un `Alert.alert` genérico (ver `registro.tsx`).

## Antes de dar la pantalla por terminada

- [ ] `npx tsc --noEmit` sin errores nuevos.
- [ ] `npx expo export --platform android` bundlea sin errores (o `expo start` real si hay forma de probarlo).
- [ ] Revisada contra la sección "Experiencia de uso para el campo" de `CLAUDE.md` (tildes, vocabulario, tamaños, confirmaciones).
- [ ] Si no se pudo probar en celular/emulador, decirlo explícitamente al reportar — nunca asumir que "se ve bien".
