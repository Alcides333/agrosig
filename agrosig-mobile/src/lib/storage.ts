import { Platform } from 'react-native';
import * as SecureStore from 'expo-secure-store';

// tsconfig no incluye la lib "dom" (es una app React Native), pero en Platform.OS==='web'
// el runtime de Expo sí provee el localStorage real del navegador.
declare const localStorage: {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  removeItem(key: string): void;
};

const TOKEN_KEY = 'agrosig_jwt_token';
const USER_KEY = 'agrosig_user';

// En web usa localStorage, en nativo usa SecureStore
const get = async (key: string): Promise<string | null> => {
  if (Platform.OS === 'web') return localStorage.getItem(key);
  return SecureStore.getItemAsync(key);
};

const set = async (key: string, value: string): Promise<void> => {
  if (Platform.OS === 'web') { localStorage.setItem(key, value); return; }
  await SecureStore.setItemAsync(key, value);
};

const remove = async (key: string): Promise<void> => {
  if (Platform.OS === 'web') { localStorage.removeItem(key); return; }
  await SecureStore.deleteItemAsync(key);
};

export const storage = {
  async saveToken(token: string): Promise<void> {
    await set(TOKEN_KEY, token);
  },
  async getToken(): Promise<string | null> {
    return get(TOKEN_KEY);
  },
  async removeToken(): Promise<void> {
    await remove(TOKEN_KEY);
  },
  async saveUser(user: object): Promise<void> {
    await set(USER_KEY, JSON.stringify(user));
  },
  async getUser(): Promise<object | null> {
    const data = await get(USER_KEY);
    return data ? JSON.parse(data) : null;
  },
  async removeUser(): Promise<void> {
    await remove(USER_KEY);
  },
  async clearAll(): Promise<void> {
    await remove(TOKEN_KEY);
    await remove(USER_KEY);
  },
};
