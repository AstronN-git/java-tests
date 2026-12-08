"use client";

import { useState } from "react";
import { takingPath } from "../../../lib/invite";

export function CopyInviteLink({ code }: { code: string }) {
  const [copied, setCopied] = useState(false);
  const [manualLink, setManualLink] = useState<string>();

  async function copy() {
    const url = new URL(takingPath(code), window.location.origin).href;
    try {
      await navigator.clipboard.writeText(url);
      setCopied(true);
      setManualLink(undefined);
    } catch {
      setCopied(false);
      setManualLink(url);
    }
  }

  return (
    <div className="mb-4 space-y-2 text-sm">
      <button type="button" className="underline" onClick={copy}>Скопировать ссылку</button>
      {copied && <p role="status">Ссылка скопирована.</p>}
      {manualLink && (
        <input aria-label="Ссылка на тест" value={manualLink} readOnly
          onFocus={(event) => event.currentTarget.select()}
          className="block w-full rounded border border-zinc-400 px-3 py-2" />
      )}
    </div>
  );
}
