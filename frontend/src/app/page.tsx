import { cookies } from "next/headers";
import { authApi, sessionCookie } from "../lib/auth";
import { logout } from "./auth-actions";
import { AuthForm } from "./auth-form";

export default async function HomePage({ searchParams }: { searchParams: Promise<{ registered?: string }> }) {
  const token = (await cookies()).get(sessionCookie)?.value;
  const user = token ? await authApi(token).getCurrentUser().catch(() => null) : null;

  if (!user) {
    return <AuthForm mode="login" registered={(await searchParams).registered === "1"} />;
  }

  return (
    <>
      <p className="mb-4 break-words">Вы вошли как <strong>{user.login}</strong>.</p>
      <form action={logout}>
        <button type="submit" className="rounded border border-zinc-400 px-3 py-2">Выйти</button>
      </form>
    </>
  );
}
