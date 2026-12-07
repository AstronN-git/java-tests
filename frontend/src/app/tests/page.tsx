import Link from "next/link";
import { redirect } from "next/navigation";
import { ResponseError } from "../../generated";
import { authorTestsApi } from "../../lib/tests";

export default async function MyTestsPage({ searchParams }: { searchParams: Promise<{ deleted?: string }> }) {
  const api = await authorTestsApi();
  if (!api) redirect("/");

  const tests = await api.listTests().catch((error) => {
    if (error instanceof ResponseError && error.response.status === 401) redirect("/");
    throw error;
  });

  return (
    <>
      <h1 className="mb-5 text-2xl font-semibold">Мои тесты</h1>
      {(await searchParams).deleted === "1" && <p role="status" className="mb-4 text-sm">Тест удалён.</p>}
      {tests.length === 0 ? (
        <p className="mb-5">Вы пока не создали ни одного теста.</p>
      ) : (
        <ul className="mb-5 space-y-3">
          {tests.map((test) => (
            <li key={test.id}>
              <Link href={`/tests/${test.id}`} className="break-words underline">{test.title}</Link>
            </li>
          ))}
        </ul>
      )}
      <div className="flex flex-wrap items-center gap-3">
        <Link href="/tests/new" className="rounded bg-zinc-900 px-3 py-2 text-white">Создать тест</Link>
        <Link href="/" className="text-sm underline">На главную</Link>
      </div>
    </>
  );
}
