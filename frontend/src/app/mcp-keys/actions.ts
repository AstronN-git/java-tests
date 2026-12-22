"use server";

import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";
import { ResponseError } from "../../generated";
import { mcpKeysApi } from "../../lib/mcp-keys";

export async function createKey(name: string) {
  const api = await mcpKeysApi();
  try {
    const created = await api.createMcpKey({ createMcpKeyRequest: { name } });
    revalidatePath("/mcp-keys");
    return { created };
  } catch (error) {
    if (error instanceof ResponseError) {
      if (error.response.status === 401) redirect("/");
      if (error.response.status === 400) return { error: "Введите название от 1 до 64 символов." };
      if (error.response.status === 409) return { error: "У вас уже есть ключ с таким названием." };
    }
    return { error: "Не удалось получить ключ. Обновите список перед повторной попыткой." };
  }
}

export async function revokeKey(id: string) {
  const api = await mcpKeysApi();
  try {
    await api.revokeMcpKey({ id });
  } catch (error) {
    if (error instanceof ResponseError && error.response.status === 401) redirect("/");
    if (!(error instanceof ResponseError && error.response.status === 404)) {
      return "Не удалось отозвать ключ. Попробуйте ещё раз.";
    }
  }
  revalidatePath("/mcp-keys");
}
