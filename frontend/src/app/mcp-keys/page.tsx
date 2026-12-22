import Link from "next/link";
import { redirect } from "next/navigation";
import { ResponseError } from "../../generated";
import { mcpKeysApi } from "../../lib/mcp-keys";
import { KeyManager } from "./key-manager";

export default async function McpKeysPage() {
  const api = await mcpKeysApi();
  const keys = await api.listMcpKeys().catch((error) => {
    if (error instanceof ResponseError && error.response.status === 401) redirect("/");
    throw error;
  });

  return (
    <>
      <h1 className="mb-4 text-2xl font-semibold">Ключи MCP</h1>
      <p className="mb-4 text-sm">
        Ключ позволяет создавать тесты от вашего имени и действует до отзыва.{" "}
        <a href="/AGENTS" className="underline">Как подключить</a>
      </p>
      <KeyManager keys={keys} />
      <Link href="/" className="mt-5 inline-block text-sm underline">На главную</Link>
    </>
  );
}
