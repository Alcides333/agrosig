import axios from 'axios';
import { storage } from './storage';

import { Platform } from 'react-native';

// La URL base sale de EXPO_PUBLIC_API_URL (agrosig-mobile/.env, ver .env.example).
// En web se puede caer a localhost; en dispositivo físico no hay un valor seguro
// por defecto, así que si falta la variable se avisa en consola en vez de fallar en silencio.
const envApiUrl = process.env.EXPO_PUBLIC_API_URL;

if (!envApiUrl && Platform.OS !== 'web') {
  console.warn(
    '[AgroSIG] EXPO_PUBLIC_API_URL no está definida — configura agrosig-mobile/.env ' +
    '(ver .env.example) y reinicia Expo con "expo start -c". Usando localhost:8080 como fallback, ' +
    'que probablemente no funcione en un dispositivo físico.'
  );
}

const API_BASE_URL = envApiUrl || 'http://localhost:8080';

export const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 10000,
});

api.interceptors.request.use(
  async (config) => {
    const token = await storage.getToken();
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    if (error.response?.status === 401) {
      await storage.clearAll();
    }
    return Promise.reject(error);
  }
);
