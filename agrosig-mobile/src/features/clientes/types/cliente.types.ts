export interface Cliente {
  id: number;
  nombre: string;
  telefono: string | null;
  activo: boolean;
}

export interface ClienteRequest {
  nombre: string;
  telefono?: string;
}
