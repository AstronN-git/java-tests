import { AuthApi, Configuration } from "../generated";

export const sessionCookie = "test_service_session";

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
