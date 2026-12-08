import { AuthForm } from "../auth-form";
import { normalizeInviteCode } from "../../lib/invite";

export default async function RegisterPage({ searchParams }: { searchParams: Promise<{ invite?: string }> }) {
  const invite = normalizeInviteCode((await searchParams).invite);
  return <AuthForm mode="register" invite={invite} />;
}
