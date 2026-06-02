import { api } from '../../../lib/axios';
import { VentaRequest, VentaResponse } from '../types/venta.types';

export const ventasService = {
  async registrar(data: VentaRequest, usuarioId: number): Promise<VentaResponse> {
    const response = await api.post(`/api/ventas?usuarioId=${usuarioId}`, data);
    return response.data.datos;
  },

  async listar(usuarioId: number): Promise<VentaResponse[]> {
    const response = await api.get(`/api/ventas?usuarioId=${usuarioId}`);
    return response.data.datos;
  },
};
