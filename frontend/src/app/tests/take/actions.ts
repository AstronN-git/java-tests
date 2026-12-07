"use server";

import { redirect } from "next/navigation";

export type InviteFormState = { error?: string };

export async function joinTest(_: InviteFormState, data: FormData): Promise<InviteFormState> {
  const value = data.get("code");
  const code = typeof value === "string" ? value.trim().toUpperCase() : "";
  if (!/^[0-9A-F]{6}-?[0-9A-F]{6}$/.test(code)) {
    return { error: "Введите код из 12 знаков. Подойдут цифры и буквы A–F." };
  }
  redirect(`/tests/take/${code.replace("-", "")}`);
}
