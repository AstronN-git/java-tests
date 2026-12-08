"use server";

import { redirect } from "next/navigation";
import { normalizeInviteCode, takingPath } from "../../../lib/invite";

export type InviteFormState = { error?: string };

export async function joinTest(_: InviteFormState, data: FormData): Promise<InviteFormState> {
  const code = normalizeInviteCode(data.get("code"));
  if (!code) {
    return { error: "Введите код из 12 знаков. Подойдут цифры и буквы A–F." };
  }
  redirect(takingPath(code));
}
