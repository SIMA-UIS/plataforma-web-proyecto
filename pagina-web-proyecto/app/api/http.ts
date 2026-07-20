// ============================================================================
// Cliente HTTP central de la plataforma.
//
// Unifica lo que hoy se repite a mano en cada componente:
//   - baseURL desde process.env.NEXT_PUBLIC_API_URL
//   - header Authorization: Bearer <token> tomando el JWT de la cookie "token"
//
// Uso solo en el cliente (componentes "use client"): js-cookie lee document.cookie,
// que no existe en el render de servidor. Para llamadas desde el servidor habría
// que leer el token con cookies() de next/headers (fuera del alcance de la Fase 4).
// ============================================================================

import axios from "axios";
import Cookies from "js-cookie";

export const http = axios.create({
  baseURL: process.env.NEXT_PUBLIC_API_URL,
  headers: { "Content-Type": "application/json" },
});

// Inyecta el JWT en cada petición si existe la cookie de sesión.
http.interceptors.request.use((config) => {
  const token = Cookies.get("token");
  if (token) {
    config.headers.set("Authorization", `Bearer ${token}`);
  }
  return config;
});

export default http;
