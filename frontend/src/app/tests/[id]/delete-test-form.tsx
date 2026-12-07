"use client";

import { useActionState, useRef } from "react";
import { deleteTest, type TestFormState } from "../actions";

const initialState: TestFormState = {};

export function DeleteTestForm({ id }: { id: string }) {
  const [state, action, pending] = useActionState(deleteTest.bind(null, id), initialState);
  const form = useRef<HTMLFormElement>(null);

  return (
    <form action={action} ref={form}>
      <button type="button" disabled={pending}
        onClick={() => {
          if (window.confirm("Удалить тест вместе с результатами?")) form.current?.requestSubmit();
        }}
        className="rounded border border-zinc-400 px-3 py-2 text-red-700 disabled:opacity-60">Удалить</button>
      {state.error && <p role="alert" className="mt-2 text-sm text-red-700">{state.error}</p>}
    </form>
  );
}
