import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { readAccessToken } from "../../../lib/auth";
import { TestForm } from "../test-form";

export default async function NewTestPage() {
  if (!readAccessToken(await cookies())) {
    redirect("/");
  }
  return <TestForm />;
}
