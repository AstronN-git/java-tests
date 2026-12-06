"use server";

import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { ResponseError, type Credentials } from "../generated";
import { authApi, sessionCookie } from "../lib/auth";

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
    (await cookies()).set(sessionCookie, token.accessToken, {
      httpOnly: true,
      sameSite: "lax",
      secure: process.env.AUTH_COOKIE_SECURE !== "false" && process.env.NODE_ENV === "production",
      path: "/",
      maxAge: token.expiresIn,
    });
  } catch (error) {
    if (error instanceof ResponseError && [400, 401].includes(error.response.status)) {
      return { error: "Неверный логин или пароль." };
    }
    return { error: "Не удалось войти. Попробуйте ещё раз." };
  }

  redirect("/");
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

  redirect("/?registered=1");
}

export async function logout() {
  (await cookies()).delete(sessionCookie);
  redirect("/");
}
