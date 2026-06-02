import { api } from '../../../lib/axios';
import { ReporteResumen } from '../types/reporte.types';

export const reportesService = {
  async obtenerResumen(usuarioId: number, periodo: string): Promise<ReporteResumen> {
    const response = await api.get(`/api/reportes/resumen?usuarioId=${usuarioId}&periodo=${periodo}`);
    return response.data.datos;
  },
};
