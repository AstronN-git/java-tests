import { AuthApi, Configuration } from "../generated";

export const accessCookie = "test_service_access";
export const refreshCookie = "test_service_refresh";
export const legacySessionCookie = "test_service_session";

export function authCookieOptions(maxAge: number) {
  return {
    httpOnly: true,
    sameSite: "lax" as const,
    secure: process.env.AUTH_COOKIE_SECURE !== "false" && process.env.NODE_ENV === "production",
    path: "/",
    maxAge,
  };
}

export function readAccessToken(store: { get(name: string): { value: string } | undefined }) {
  return store.get(refreshCookie) ? store.get(accessCookie)?.value : store.get(legacySessionCookie)?.value;
}

export function authApi(accessToken?: string) {
  return new AuthApi(new Configuration({
    basePath: process.env.BACKEND_URL ?? "http://127.0.0.1:8080",
    accessToken,
    fetchApi: (url, init) => fetch(url, {
      ...init,
      cache: "no-store",
      signal: AbortSignal.timeout(5000),
    }),
  }));
}
