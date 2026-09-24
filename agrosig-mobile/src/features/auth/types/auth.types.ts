export interface LoginRequest {
  email: string;
  contrasena: string;
}

export interface RegistroRequest {
  nombre: string;
  email: string;
  contrasena: string;
  nombreNegocio?: string;
}

export interface AuthResponse {
  token: string;
  tipo: string;
  id: number;
  nombre: string;
  email: string;
  nombreNegocio: string | null;
}

export interface ApiRespuesta<T> {
  exito: boolean;
  mensaje: string;
  datos: T;
}
