export interface Categoria {
  id: number;
  nombre: string;
  descripcion: string | null;
  activa: boolean;
}

export interface CategoriaRequest {
  nombre: string;
  descripcion?: string;
}
