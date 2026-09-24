import { api } from '../../../lib/axios';
import { LoginRequest, RegistroRequest, AuthResponse, ApiRespuesta } from '../types/auth.types';

export const authService = {
  async login(data: LoginRequest): Promise<AuthResponse> {
    const response = await api.post<ApiRespuesta<AuthResponse>>('/api/auth/login', data);
    return response.data.datos;
  },

  async registrar(data: RegistroRequest): Promise<AuthResponse> {
    const response = await api.post<ApiRespuesta<AuthResponse>>('/api/auth/registro', data);
    return response.data.datos;
  },
};
