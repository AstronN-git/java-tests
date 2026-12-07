import { cookies } from "next/headers";
import { notFound, redirect } from "next/navigation";
import { ResponseError, TestsApi } from "../generated";
import { apiConfiguration } from "./api";
import { readAccessToken } from "./auth";

export async function authorTestsApi() {
  const token = readAccessToken(await cookies());
  return token ? new TestsApi(apiConfiguration(token)) : null;
}

export async function getAuthorTest(id: string) {
  const api = await authorTestsApi();
  if (!api) redirect("/");

  try {
    return await api.getTest({ id });
  } catch (error) {
    if (error instanceof ResponseError) {
      if (error.response.status === 401) redirect("/");
      if (error.response.status === 404 || error.response.status === 400) notFound();
    }
    throw error;
  }
}
