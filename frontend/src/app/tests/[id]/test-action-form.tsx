"use client";

import { useActionState, useRef } from "react";
import { closeTest, deleteTest, type TestFormState } from "../actions";

const initialState: TestFormState = {};

export function TestActionForm({ id, operation }: { id: string; operation: "close" | "delete" }) {
  const deleting = operation === "delete";
  const submit = deleting ? deleteTest : closeTest;
  const [state, action, pending] = useActionState(submit.bind(null, id), initialState);
  const form = useRef<HTMLFormElement>(null);
  const confirmation = deleting ? "Удалить тест вместе с результатами?" : "Закрыть тест для новых ответов?";

  return (
    <form action={action} ref={form}>
      <button type="button" disabled={pending}
        onClick={() => {
          if (window.confirm(confirmation)) form.current?.requestSubmit();
        }}
        className={`rounded border border-zinc-400 px-3 py-2 disabled:opacity-60 ${deleting ? "text-red-700" : ""}`}>
        {deleting ? "Удалить" : "Закрыть тест"}
      </button>
      {state.error && <p role="alert" className="mt-2 text-sm text-red-700">{state.error}</p>}
    </form>
  );
}
