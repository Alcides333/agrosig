// Formatea un numero entero como pesos con separador de miles mientras se escribe: 95000 -> "95.000"
export function formatearMiles(valor: number): string {
  if (valor === null || valor === undefined || Number.isNaN(valor)) return '';
  return new Intl.NumberFormat('es-CO').format(valor);
}

// Convierte el texto que el usuario escribe (con puntos, comas o espacios) a un numero entero limpio.
// "95.000" -> 95000, "" -> 0. Nunca deja pasar separadores al backend.
export function parsearMiles(texto: string): number {
  const soloDigitos = texto.replace(/[^\d]/g, '');
  return soloDigitos ? parseInt(soloDigitos, 10) : 0;
}
