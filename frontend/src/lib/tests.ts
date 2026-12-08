import { cookies } from "next/headers";
import { notFound, redirect } from "next/navigation";
import { ResponseError, TestTakingApi, TestsApi } from "../generated";
import { apiConfiguration } from "./api";
import { readAccessToken } from "./auth";
import { normalizeInviteCode } from "./invite";

export async function authorTestsApi() {
  const token = readAccessToken(await cookies());
  return token ? new TestsApi(apiConfiguration(token)) : null;
}

export async function getAuthorTest(id: string) {
  const api = await authorTestsApi();
  if (!api) redirect("/");
  return readTest(() => api.getTest({ id }));
}

export async function testTakingApi() {
  const token = readAccessToken(await cookies());
  return token ? new TestTakingApi(apiConfiguration(token)) : null;
}

export async function getTestForTaking(value: string) {
  const code = normalizeInviteCode(value);
  if (!code) notFound();

  const loginPath = `/?invite=${code}`;
  const api = await testTakingApi();
  if (!api) redirect(loginPath);
  try {
    return await readTest(() => api.getTestForTaking({ code }), loginPath);
  } catch (error) {
    if (error instanceof ResponseError && error.response.status === 410) return null;
    throw error;
  }
}

export async function getTestAttempts(id: string) {
  const api = await testTakingApi();
  if (!api) redirect("/");
  return readTest(() => api.listTestAttempts({ id }));
}

async function readTest<T>(request: () => Promise<T>, loginPath = "/") {
  try {
    return await request();
  } catch (error) {
    if (error instanceof ResponseError) {
      if (error.response.status === 401) redirect(loginPath);
      if (error.response.status === 404 || error.response.status === 400) notFound();
    }
    throw error;
  }
}
