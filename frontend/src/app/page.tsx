import { connection } from "next/server";
import { Configuration, StatusApi } from "../generated";

export default async function HomePage() {
  await connection();

  const api = new StatusApi(new Configuration({
    basePath: process.env.BACKEND_URL ?? "http://127.0.0.1:8080",
  }));
  const status = await api.getStatus({
    cache: "no-store",
    signal: AbortSignal.timeout(3000),
  }).catch(() => undefined);

  return (
    <main>
      <h1>Сервис для проведения тестов</h1>
      <p>{status?.database === "UP" ? "PostgreSQL подключён." : "Связь с API или PostgreSQL недоступна."}</p>
    </main>
  );
}
