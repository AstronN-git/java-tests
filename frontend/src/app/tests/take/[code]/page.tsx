import { randomUUID } from "node:crypto";
import Link from "next/link";
import { getTestForTaking } from "../../../../lib/tests";
import { TakeTestForm } from "./take-test-form";

export default async function TakeTestPage({ params }: { params: Promise<{ code: string }> }) {
  const { code } = await params;
  const test = await getTestForTaking(code);
  if (!test) {
    return (
      <>
        <h1 className="mb-4 text-2xl font-semibold">Тест закрыт</h1>
        <p className="mb-4">Автор завершил приём ответов.</p>
        <Link href="/tests/take" className="text-sm underline">Ввести другой код</Link>
      </>
    );
  }
  return <TakeTestForm key={`${code}:${test.version}`} code={code} test={test} submissionId={randomUUID()} />;
}
