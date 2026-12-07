"use client";

import { useActionState, useState } from "react";
import { joinTest, type InviteFormState } from "./actions";

const initialState: InviteFormState = {};

export function InviteForm() {
  const [state, action, pending] = useActionState(joinTest, initialState);
  const [code, setCode] = useState("");

  return (
    <form action={action} className="mb-5 space-y-3">
      <label className="block text-sm">
        Код теста
        <input name="code" value={code} onChange={(event) => setCode(event.target.value)}
          required autoCapitalize="characters" spellCheck={false} autoComplete="off"
          placeholder="A1B2C3-D4E5F6" className="mt-1 block w-full rounded border border-zinc-400 px-3 py-2" />
      </label>
      {state.error && <p role="alert" className="text-sm text-red-700">{state.error}</p>}
      <button type="submit" disabled={pending}
        className="rounded bg-zinc-900 px-3 py-2 text-white disabled:opacity-60">Открыть тест</button>
    </form>
  );
}
