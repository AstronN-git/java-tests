import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { McpKeysApi } from "../generated";
import { apiConfiguration } from "./api";
import { readAccessToken } from "./auth";

export async function mcpKeysApi() {
  const token = readAccessToken(await cookies());
  if (!token) redirect("/");
  return new McpKeysApi(apiConfiguration(token));
}
