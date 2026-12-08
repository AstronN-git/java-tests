export function normalizeInviteCode(value: unknown): string | undefined {
  const code = typeof value === "string" ? value.trim().toUpperCase() : "";
  return /^[0-9A-F]{6}-?[0-9A-F]{6}$/.test(code) ? code.replace("-", "") : undefined;
}

export function takingPath(code: string) {
  return `/tests/take/${encodeURIComponent(code)}`;
}
