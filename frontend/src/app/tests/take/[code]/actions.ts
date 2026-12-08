"use server";

import { ResponseError, type TestAttemptResult } from "../../../../generated";
import { testTakingApi } from "../../../../lib/tests";

export type TakeTestState = { error?: string; result?: TestAttemptResult; closed?: boolean };

export async function submitAttempt(
  code: string,
  version: number,
  submissionId: string,
  _: TakeTestState,
  data: FormData,
): Promise<TakeTestState> {
  const api = await testTakingApi();
  if (!api) return { error: "Войдите снова, чтобы отправить ответы." };

  const answers = data.getAll("question").map((index) => Number(data.get(`answer-${index}`)));
  try {
    const result = await api.submitTestAttempt({ code, submitTestAttemptRequest: { submissionId, version, answers } });
    return { result };
  } catch (error) {
    if (error instanceof ResponseError) {
      switch (error.response.status) {
        case 400:
          return { error: "Выберите один вариант для каждого вопроса." };
        case 401:
          return { error: "Войдите снова, чтобы отправить ответы." };
        case 404:
          return { error: "Тест больше недоступен." };
        case 409:
          return { error: "Автор изменил тест. Откройте его заново." };
        case 410:
          return { error: "Автор закрыл тест. Приём ответов завершён.", closed: true };
      }
    }
    return { error: "Не удалось отправить ответы. Попробуйте ещё раз." };
  }
}
