import { api } from '../../../lib/axios';
import { LoginRequest, AuthResponse, ApiRespuesta } from '../types/auth.types';

export const authService = {
  async login(data: LoginRequest): Promise<AuthResponse> {
    const response = await api.post<ApiRespuesta<AuthResponse>>('/api/auth/login', data);
    return response.data.datos;
  },
};
