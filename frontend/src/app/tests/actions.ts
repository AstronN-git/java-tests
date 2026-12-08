"use server";

import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";
import { ResponseError, type CreateTestRequest } from "../../generated";
import { authorTestsApi } from "../../lib/tests";

export type TestFormState = { error?: string };

function text(value: FormDataEntryValue | null) {
  return typeof value === "string" ? value : "";
}

function readTest(data: FormData): CreateTestRequest {
  const questions = data.getAll("question").map((id) => ({
    statement: text(data.get(`statement-${id}`)),
    options: data.getAll(`option-${id}`).map(text),
    correctAnswer: Number(text(data.get(`correct-${id}`))),
  }));
  return { title: text(data.get("title")), questions };
}

async function saveTest(data: FormData, id?: string): Promise<TestFormState> {
  const api = await authorTestsApi();
  if (!api) return { error: "Войдите снова, чтобы сохранить тест." };

  try {
    const createTestRequest = readTest(data);
    if (id) {
      await api.updateTest({ id, createTestRequest });
    } else {
      await api.createTest({ createTestRequest });
    }
  } catch (error) {
    if (error instanceof ResponseError) {
      switch (error.response.status) {
        case 401:
          return { error: "Войдите снова, чтобы сохранить тест." };
        case 404:
          return { error: "Тест больше недоступен." };
        case 400:
          return { error: "Заполните название, вопросы и варианты. Отметьте правильный ответ у каждого вопроса." };
      }
    }
    return { error: "Не удалось сохранить тест. Попробуйте ещё раз." };
  }

  revalidatePath("/tests");
  if (id) {
    const path = `/tests/${id}`;
    revalidatePath(path);
    revalidatePath(`${path}/edit`);
    redirect(`${path}?updated=1`);
  }
  redirect("/?testCreated=1");
}

export async function createTest(_: TestFormState, data: FormData): Promise<TestFormState> {
  return saveTest(data);
}

export async function updateTest(id: string, _: TestFormState, data: FormData): Promise<TestFormState> {
  return saveTest(data, id);
}

export async function deleteTest(id: string, _: TestFormState): Promise<TestFormState> {
  return changeTestStatus(id, "delete");
}

export async function closeTest(id: string, _: TestFormState): Promise<TestFormState> {
  return changeTestStatus(id, "close");
}

async function changeTestStatus(id: string, operation: "close" | "delete"): Promise<TestFormState> {
  const deleting = operation === "delete";
  const verb = deleting ? "удалить" : "закрыть";
  const api = await authorTestsApi();
  if (!api) return { error: `Войдите снова, чтобы ${verb} тест.` };

  try {
    if (deleting) {
      await api.deleteTest({ id });
    } else {
      await api.closeTest({ id });
    }
  } catch (error) {
    if (error instanceof ResponseError) {
      if (error.response.status === 401) return { error: `Войдите снова, чтобы ${verb} тест.` };
      if (error.response.status === 404) return { error: "Тест больше недоступен." };
    }
    return { error: `Не удалось ${verb} тест. Попробуйте ещё раз.` };
  }

  revalidatePath("/tests");
  revalidatePath(`/tests/${id}`);
  revalidatePath(`/tests/${id}/edit`);
  redirect(deleting ? "/tests?deleted=1" : `/tests/${id}`);
}
