"use server";

import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { ResponseError, TestsApi } from "../../../generated";
import { apiConfiguration } from "../../../lib/api";
import { readAccessToken } from "../../../lib/auth";

export type TestFormState = { error?: string };

function text(value: FormDataEntryValue | null) {
  return typeof value === "string" ? value : "";
}

export async function createTest(_: TestFormState, data: FormData): Promise<TestFormState> {
  const token = readAccessToken(await cookies());
  if (!token) {
    return { error: "Войдите снова, чтобы создать тест." };
  }

  const questions = data.getAll("question").map((id) => ({
    statement: text(data.get(`statement-${id}`)),
    options: data.getAll(`option-${id}`).map(text),
    correctAnswer: Number(text(data.get(`correct-${id}`))),
  }));
  const api = new TestsApi(apiConfiguration(token));

  try {
    await api.createTest({ createTestRequest: { title: text(data.get("title")), questions } });
  } catch (error) {
    if (error instanceof ResponseError && error.response.status === 401) {
      return { error: "Войдите снова, чтобы создать тест." };
    }
    if (error instanceof ResponseError && error.response.status === 400) {
      return { error: "Заполните название, вопросы и варианты. Отметьте правильный ответ у каждого вопроса." };
    }
    return { error: "Не удалось создать тест. Попробуйте ещё раз." };
  }

  redirect("/?testCreated=1");
}
