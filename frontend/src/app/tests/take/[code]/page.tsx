import { randomUUID } from "node:crypto";
import { getTestForTaking } from "../../../../lib/tests";
import { TakeTestForm } from "./take-test-form";

export default async function TakeTestPage({ params }: { params: Promise<{ code: string }> }) {
  const { code } = await params;
  const test = await getTestForTaking(code);
  return <TakeTestForm key={`${code}:${test.version}`} code={code} test={test} submissionId={randomUUID()} />;
}
