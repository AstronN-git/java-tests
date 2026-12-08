"use client";

import Link from "next/link";
import { useActionState, useState } from "react";
import { login, register, type AuthFormState } from "./auth-actions";

const initialState: AuthFormState = {};
const inputClass = "block w-full rounded border border-zinc-400 px-3 py-2";

export function AuthForm({ mode, registered = false, invite }: {
  mode: "login" | "register"; registered?: boolean; invite?: string;
}) {
  const isRegister = mode === "register";
  const [state, action, pending] = useActionState(isRegister ? register : login, initialState);
  const [username, setUsername] = useState("");
  const switchPath = isRegister ? "/" : "/register";

  return (
    <>
      <h1 className="mb-5 text-2xl font-semibold">{isRegister ? "Регистрация" : "Вход"}</h1>
      {registered && !state.error && <p className="mb-4 text-sm">Аккаунт создан. Теперь можно войти.</p>}
      {invite && !registered && !isRegister && <p className="mb-4 text-sm">Войдите, чтобы открыть тест.</p>}
      <form action={action} className="space-y-4">
        {invite && <input type="hidden" name="invite" value={invite} />}
        <div>
          <label htmlFor="login" className="mb-1 block text-sm">Логин</label>
          <input id="login" name="login" autoComplete="username" autoCapitalize="none" spellCheck={false}
            value={username} onChange={(event) => setUsername(event.target.value)}
            required minLength={3} maxLength={64} pattern={"\\S+"} className={inputClass} />
        </div>
        <div>
          <label htmlFor="password" className="mb-1 block text-sm">Пароль</label>
          <input id="password" name="password" type="password"
            autoComplete={isRegister ? "new-password" : "current-password"}
            required minLength={8} maxLength={72} className={inputClass} />
        </div>
        {state.error && <p role="alert" className="text-sm text-red-700">{state.error}</p>}
        <button type="submit" disabled={pending}
          className="w-full rounded bg-zinc-900 px-3 py-2 text-white disabled:opacity-60">
          {isRegister ? "Зарегистрироваться" : "Войти"}
        </button>
      </form>
      <Link href={invite ? `${switchPath}?invite=${invite}` : switchPath}
        className="mt-4 inline-block text-sm underline">
        {isRegister ? "Уже есть аккаунт" : "Создать аккаунт"}
      </Link>
    </>
  );
}
