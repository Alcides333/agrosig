import { useAuthStore } from '../features/auth/store/authStore';

export const useAuth = () => {
  const { user, isAuthenticated, logout } = useAuthStore();
  return { user, isAuthenticated, logout };
};
