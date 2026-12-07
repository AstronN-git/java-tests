import Link from "next/link";
import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { readAccessToken } from "../../../lib/auth";
import { InviteForm } from "./invite-form";

export default async function TestInvitePage() {
  if (!readAccessToken(await cookies())) redirect("/");

  return (
    <>
      <h1 className="mb-5 text-2xl font-semibold">Пройти тест</h1>
      <InviteForm />
      <Link href="/" className="text-sm underline">На главную</Link>
    </>
  );
}
