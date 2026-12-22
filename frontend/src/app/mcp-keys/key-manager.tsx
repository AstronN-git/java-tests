"use client";

import { useState, useTransition } from "react";
import type { CreatedMcpKey, McpKeySummary } from "../../generated";
import { createKey, revokeKey } from "./actions";

export function KeyManager({ keys }: { keys: McpKeySummary[] }) {
  const [name, setName] = useState("");
  const [created, setCreated] = useState<CreatedMcpKey>();
  const [error, setError] = useState<string>();
  const [copyStatus, setCopyStatus] = useState("");
  const [pending, startTransition] = useTransition();

  function create() {
    setError(undefined);
    startTransition(async () => {
      const result = await createKey(name.trim());
      if (result.created) {
        setName("");
        setCopyStatus("");
        setCreated(result.created);
      } else {
        setError(result.error);
      }
    });
  }

  function revoke(key: McpKeySummary) {
    if (!window.confirm(`Отозвать ключ «${key.name}»? Клиент сразу потеряет доступ к MCP.`)) return;
    setError(undefined);
    startTransition(async () => {
      const message = await revokeKey(key.id);
      if (message) setError(message);
      else if (created?.id === key.id) setCreated(undefined);
    });
  }

  async function copy(value: string) {
    try {
      await navigator.clipboard.writeText(value);
      setCopyStatus("Ключ скопирован.");
    } catch {
      setCopyStatus("Выделите ключ и скопируйте вручную.");
    }
  }

  return (
    <>
      {created ? (
        <div className="space-y-2 text-sm">
          <p>Скопируйте ключ сейчас. Повторно посмотреть его нельзя.</p>
          <code className="block select-all break-all rounded border border-zinc-400 p-2">{created.key}</code>
          <div className="flex gap-4">
            <button type="button" className="underline" onClick={() => copy(created.key)}>Скопировать</button>
            <button type="button" className="underline" onClick={() => setCreated(undefined)}>Скрыть</button>
          </div>
          {copyStatus && <p role="status">{copyStatus}</p>}
        </div>
      ) : (
        <form onSubmit={(event) => { event.preventDefault(); create(); }}>
          <label htmlFor="key-name" className="mb-1 block text-sm">Название ключа</label>
          <input id="key-name" value={name} onChange={(event) => setName(event.target.value)}
            required maxLength={64} disabled={pending} placeholder="Например, ноутбук"
            className="block w-full rounded border border-zinc-400 px-3 py-2" />
          <button type="submit" disabled={pending || !name.trim()}
            className="mt-3 w-full rounded bg-zinc-900 px-3 py-2 text-white disabled:opacity-60">
            Создать ключ
          </button>
        </form>
      )}
      {error && <p role="alert" className="mt-3 text-sm text-red-700">{error}</p>}
      {keys.length > 0 && (
        <ul className="mt-5 divide-y divide-zinc-200">
          {keys.map((key) => (
            <li key={key.id} className="flex items-center justify-between gap-3 py-2">
              <div className="min-w-0">
                <p className="break-words">{key.name}</p>
                <time dateTime={key.createdAt.toISOString()} className="text-sm text-zinc-600">
                  {key.createdAt.toLocaleDateString("ru-RU", { timeZone: "UTC" })}
                </time>
              </div>
              <button type="button" className="text-sm text-red-700 underline disabled:opacity-60"
                disabled={pending} onClick={() => revoke(key)}>Отозвать</button>
            </li>
          ))}
        </ul>
      )}
    </>
  );
}
