"use server";

import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { ResponseError, type Credentials } from "../generated";
import { accessCookie, authApi, authCookieOptions, legacySessionCookie, refreshCookie } from "../lib/auth";
import { normalizeInviteCode, takingPath } from "../lib/invite";

export type AuthFormState = { error?: string };

function readCredentials(data: FormData): Credentials | null {
  const login = data.get("login");
  const password = data.get("password");
  return typeof login === "string" && typeof password === "string" ? { login, password } : null;
}

export async function login(_: AuthFormState, data: FormData): Promise<AuthFormState> {
  const credentials = readCredentials(data);
  if (!credentials) {
    return { error: "Введите логин и пароль." };
  }

  try {
    const token = await authApi().login({ credentials });
    const store = await cookies();
    store.set(accessCookie, token.accessToken, authCookieOptions(token.expiresIn));
    store.set(refreshCookie, token.refreshToken, authCookieOptions(token.refreshExpiresIn));
    store.delete(legacySessionCookie);
  } catch (error) {
    if (error instanceof ResponseError && [400, 401].includes(error.response.status)) {
      return { error: "Неверный логин или пароль." };
    }
    return { error: "Не удалось войти. Попробуйте ещё раз." };
  }

  const invite = normalizeInviteCode(data.get("invite"));
  redirect(invite ? takingPath(invite) : "/");
}

export async function register(_: AuthFormState, data: FormData): Promise<AuthFormState> {
  const credentials = readCredentials(data);
  if (!credentials) {
    return { error: "Введите логин и пароль." };
  }

  try {
    await authApi().register({ credentials });
  } catch (error) {
    if (error instanceof ResponseError && error.response.status === 409) {
      return { error: "Этот логин уже занят." };
    }
    if (error instanceof ResponseError && error.response.status === 400) {
      return { error: "Логин должен быть без пробелов, а пароль — не длиннее 72 байт." };
    }
    return { error: "Не удалось зарегистрироваться. Попробуйте ещё раз." };
  }

  const invite = normalizeInviteCode(data.get("invite"));
  redirect(invite ? `/?registered=1&invite=${invite}` : "/?registered=1");
}

export async function logout() {
  const store = await cookies();
  store.delete(accessCookie);
  store.delete(refreshCookie);
  store.delete(legacySessionCookie);
  redirect("/");
}
