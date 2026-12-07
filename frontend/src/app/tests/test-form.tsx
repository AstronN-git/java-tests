"use client";

import Link from "next/link";
import { useActionState, useRef, useState } from "react";
import type { TestDetails } from "../../generated";
import { createTest, updateTest, type TestFormState } from "./actions";

type Option = { id: number; text: string };
type Question = { id: number; statement: string; options: Option[]; correctId: number | null };

const initialState: TestFormState = {};
const inputClass = "block w-full rounded border border-zinc-400 px-3 py-2";

function initialQuestions(test?: TestDetails): Question[] {
  let nextId = 0;
  const questions = test?.questions ?? [{ statement: "", options: ["", ""], correctAnswer: 0 }];
  return questions.map((question) => {
    const id = nextId++;
    const options = question.options.map((text) => ({ id: nextId++, text }));
    return {
      id,
      statement: question.statement,
      options,
      correctId: options[question.correctAnswer - 1]?.id ?? null,
    };
  });
}

export function TestForm({ test }: { test?: TestDetails }) {
  const [state, action, pending] = useActionState(test ? updateTest.bind(null, test.id) : createTest, initialState);
  const [title, setTitle] = useState(test?.title ?? "");
  const [questions, setQuestions] = useState(() => initialQuestions(test));
  const nextId = useRef(questions.reduce((count, question) => count + question.options.length + 1, 0));

  function addQuestion() {
    const id = nextId.current++;
    const options = [{ id: nextId.current++, text: "" }, { id: nextId.current++, text: "" }];
    setQuestions((current) => [...current, { id, statement: "", options, correctId: null }]);
  }

  function editQuestion(id: number, edit: (question: Question) => Question) {
    setQuestions((current) => current.map((question) => question.id === id ? edit(question) : question));
  }

  function addOption(questionId: number) {
    const option = { id: nextId.current++, text: "" };
    editQuestion(questionId, (question) => ({ ...question, options: [...question.options, option] }));
  }

  function removeOption(questionId: number, optionId: number) {
    editQuestion(questionId, (question) => ({
      ...question,
      options: question.options.filter((option) => option.id !== optionId),
      correctId: question.correctId === optionId ? null : question.correctId,
    }));
  }

  return (
    <>
      <h1 className="mb-5 text-2xl font-semibold">{test ? "Редактировать тест" : "Создать тест"}</h1>
      <form action={action} className="space-y-5">
        <label className="block text-sm">
          Название
          <input name="title" value={title} onChange={(event) => setTitle(event.target.value)}
            required maxLength={200} className={`mt-1 ${inputClass}`} />
        </label>

        {questions.map((question, questionIndex) => (
          <fieldset key={question.id} className="space-y-3 rounded border border-zinc-300 p-3">
            <legend className="px-1 text-sm font-medium">Вопрос {questionIndex + 1}</legend>
            <input type="hidden" name="question" value={question.id} />
            <label className="block text-sm">
              Текст вопроса
              <textarea name={`statement-${question.id}`} value={question.statement}
                onChange={(event) => {
                  const statement = event.target.value;
                  editQuestion(question.id, (current) => ({ ...current, statement }));
                }}
                required rows={2} className={`mt-1 ${inputClass}`} />
            </label>

            <p className="text-sm">Отметьте правильный вариант.</p>
            {question.options.map((option, optionIndex) => (
              <div key={option.id} className="flex items-center gap-2">
                <input type="radio" name={`correct-${question.id}`} value={optionIndex + 1}
                  aria-label={`Отметить вариант ${optionIndex + 1} правильным`}
                  checked={question.correctId === option.id} required
                  onChange={() => editQuestion(question.id, (current) => ({ ...current, correctId: option.id }))} />
                <input name={`option-${question.id}`} value={option.text}
                  aria-label={`Вариант ${optionIndex + 1}`} placeholder={`Вариант ${optionIndex + 1}`}
                  onChange={(event) => {
                    const text = event.target.value;
                    editQuestion(question.id, (current) => ({
                      ...current,
                      options: current.options.map((item) => item.id === option.id ? { ...item, text } : item),
                    }));
                  }}
                  required className={`min-w-0 ${inputClass}`} />
                {question.options.length > 2 && (
                  <button type="button" className="text-sm underline"
                    aria-label={`Удалить вариант ${optionIndex + 1}`}
                    onClick={() => removeOption(question.id, option.id)}>Убрать</button>
                )}
              </div>
            ))}

            <div className="flex flex-wrap gap-3 text-sm">
              <button type="button" className="underline" onClick={() => addOption(question.id)}>
                Добавить вариант
              </button>
              {questions.length > 1 && (
                <button type="button" className="underline"
                  onClick={() => setQuestions((current) => current.filter((item) => item.id !== question.id))}>
                  Удалить вопрос
                </button>
              )}
            </div>
          </fieldset>
        ))}

        <button type="button" className="block text-sm underline" onClick={addQuestion}>Добавить вопрос</button>
        {state.error && <p role="alert" className="text-sm text-red-700">{state.error}</p>}
        <div className="flex items-center gap-3">
          <button type="submit" disabled={pending}
            className="rounded bg-zinc-900 px-3 py-2 text-white disabled:opacity-60">Сохранить</button>
          <Link href={test ? `/tests/${test.id}` : "/"} className="text-sm underline">Отмена</Link>
        </div>
      </form>
    </>
  );
}
