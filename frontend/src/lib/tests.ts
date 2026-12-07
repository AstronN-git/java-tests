import { cookies } from "next/headers";
import { notFound, redirect } from "next/navigation";
import { ResponseError, TestTakingApi, TestsApi } from "../generated";
import { apiConfiguration } from "./api";
import { readAccessToken } from "./auth";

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

export async function getTestForTaking(code: string) {
  const api = await testTakingApi();
  if (!api) redirect("/");
  return readTest(() => api.getTestForTaking({ code }));
}

export async function getTestAttempts(id: string) {
  const api = await testTakingApi();
  if (!api) redirect("/");
  return readTest(() => api.listTestAttempts({ id }));
}

async function readTest<T>(request: () => Promise<T>) {
  try {
    return await request();
  } catch (error) {
    if (error instanceof ResponseError) {
      if (error.response.status === 401) redirect("/");
      if (error.response.status === 404 || error.response.status === 400) notFound();
    }
    throw error;
  }
}
