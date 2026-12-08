"use client";

import Link from "next/link";
import { useActionState, useState } from "react";
import type { TestForTaking } from "../../../../generated";
import { submitAttempt, type TakeTestState } from "./actions";

const initialState: TakeTestState = {};

export function TakeTestForm({ code, test, submissionId }: {
  code: string; test: TestForTaking; submissionId: string;
}) {
  const [attemptId] = useState(submissionId);
  const [answers, setAnswers] = useState<(number | null)[]>(() => test.questions.map(() => null));
  const [state, action, pending] = useActionState(
    submitAttempt.bind(null, code, test.version, attemptId), initialState,
  );

  return (
    <>
      <Link href="/tests/take" className="text-sm underline">Ввести код</Link>
      <h1 className="my-4 break-words text-2xl font-semibold">{test.title}</h1>
      {state.result ? (
        <p role="status">Правильных ответов: {state.result.correctCount} из {state.result.totalQuestions}.</p>
      ) : (
        <form action={action} className="space-y-5">
          {test.questions.map((question, index) => (
            <fieldset key={index} className="space-y-2">
              <legend className="mb-1 whitespace-pre-wrap break-words font-medium">
                {index + 1}. {question.statement}
              </legend>
              <input type="hidden" name="question" value={index} />
              {question.options.map((option, optionIndex) => (
                <label key={optionIndex} className="flex items-start gap-2 text-sm">
                  <input type="radio" name={`answer-${index}`} value={optionIndex + 1}
                    className="mt-1" required checked={answers[index] === optionIndex + 1}
                    onChange={() => setAnswers((current) =>
                      current.map((choice, position) => position === index ? optionIndex + 1 : choice))} />
                  <span className="min-w-0 break-words">{option}</span>
                </label>
              ))}
            </fieldset>
          ))}
          {state.error && <p role="alert" className="text-sm text-red-700">{state.error}</p>}
          <button type="submit" disabled={pending || state.closed}
            className="rounded bg-zinc-900 px-3 py-2 text-white disabled:opacity-60">Отправить ответы</button>
        </form>
      )}
    </>
  );
}
