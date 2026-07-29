"use client";

import { createContext, useContext, useState, useEffect, useCallback, ReactNode } from "react";
import { api, AuthResponse, User, setTokens, clearTokens } from "@/lib/api";

interface AuthContextType {
  user: User | null;
  login: (email: string, password: string) => Promise<void>;
  logout: () => void;
  can: (capability: string) => boolean;
  loading: boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUserState] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);

  // On mount, call /auth/me to get authoritative identity from the server
  useEffect(() => {
    const token = localStorage.getItem("accessToken");
    if (!token) {
      setLoading(false);
      return;
    }

    api.get<AuthResponse>("/api/auth/me")
      .then((res) => {
        const u: User = {
          id: res.userId,
          email: res.email,
          name: res.name,
          role: res.role,
          active: true,
          capabilities: res.capabilities,
        };
        setUserState(u);
        localStorage.setItem("user", JSON.stringify(u));
      })
      .catch(() => {
        // Token invalid — clear and let user log in again
        clearTokens();
      })
      .finally(() => setLoading(false));
  }, []);

  const login = async (email: string, password: string) => {
    const res = await api.post<AuthResponse>("/api/auth/login", { email, password }, { noAuth: true });
    if (res.accessToken && res.refreshToken) {
      setTokens(res.accessToken, res.refreshToken);
    }
    const u: User = {
      id: res.userId,
      email: res.email,
      name: res.name,
      role: res.role,
      active: true,
      capabilities: res.capabilities,
    };
    setUserState(u);
    localStorage.setItem("user", JSON.stringify(u));
  };

  const logout = useCallback(() => {
    clearTokens();
    setUserState(null);
  }, []);

  const can = useCallback((capability: string) => {
    if (!user?.capabilities) return false;
    return user.capabilities.includes(capability);
  }, [user]);

  return (
    <AuthContext.Provider value={{ user, login, logout, can, loading }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("useAuth must be used within AuthProvider");
  return ctx;
}
