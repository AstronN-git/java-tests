import { cookies } from "next/headers";
import Link from "next/link";
import { redirect } from "next/navigation";
import { authApi, readAccessToken } from "../lib/auth";
import { normalizeInviteCode, takingPath } from "../lib/invite";
import { logout } from "./auth-actions";
import { AuthForm } from "./auth-form";

export default async function HomePage({
  searchParams,
}: {
  searchParams: Promise<{ registered?: string; testCreated?: string; invite?: string }>;
}) {
  const token = readAccessToken(await cookies());
  const user = token ? await authApi(token).getCurrentUser().catch(() => null) : null;
  const params = await searchParams;
  const invite = normalizeInviteCode(params.invite);

  if (user && invite) redirect(takingPath(invite));

  return (
    <>
      {user ? (
        <>
          <p className="mb-4 break-words">Вы вошли как <strong>{user.login}</strong>.</p>
          {params.testCreated === "1" && <p role="status" className="mb-4 text-sm">Тест создан.</p>}
          <div className="flex flex-wrap items-center gap-3">
            <Link href="/tests/new" className="rounded bg-zinc-900 px-3 py-2 text-white">Создать тест</Link>
            <Link href="/tests/take" className="rounded border border-zinc-400 px-3 py-2">Пройти тест</Link>
            <Link href="/tests" className="rounded border border-zinc-400 px-3 py-2">Мои тесты</Link>
            <Link href="/mcp-keys" className="rounded border border-zinc-400 px-3 py-2">Ключи MCP</Link>
            <form action={logout}>
              <button type="submit" className="rounded border border-zinc-400 px-3 py-2">Выйти</button>
            </form>
          </div>
        </>
      ) : (
        <AuthForm mode="login" registered={params.registered === "1"} invite={invite} />
      )}
      <a href="/AGENTS" className="mt-4 block w-fit text-sm underline">
        Инструкция для агентов (MCP)
      </a>
    </>
  );
}
