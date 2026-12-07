import { Configuration } from "../generated";

export function apiConfiguration(accessToken?: string) {
  return new Configuration({
    basePath: process.env.BACKEND_URL ?? "http://127.0.0.1:8080",
    accessToken,
    fetchApi: (url, init) => fetch(url, {
      ...init,
      cache: "no-store",
      signal: AbortSignal.timeout(5000),
    }),
  });
}
