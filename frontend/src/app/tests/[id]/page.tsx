import Link from "next/link";
import { getAuthorTest } from "../../../lib/tests";
import { DeleteTestForm } from "./delete-test-form";

export default async function TestPage({
  params,
  searchParams,
}: {
  params: Promise<{ id: string }>;
  searchParams: Promise<{ updated?: string }>;
}) {
  const test = await getAuthorTest((await params).id);

  return (
    <>
      <Link href="/tests" className="text-sm underline">Мои тесты</Link>
      <h1 className="my-4 break-words text-2xl font-semibold">{test.title}</h1>
      {(await searchParams).updated === "1" && <p role="status" className="mb-4 text-sm">Изменения сохранены.</p>}
      <ol className="mb-6 list-decimal space-y-4 pl-5">
        {test.questions.map((question, index) => (
          <li key={index}>
            <p className="whitespace-pre-wrap break-words">{question.statement}</p>
            <ol className="mt-1 list-decimal space-y-1 pl-5 text-sm">
              {question.options.map((option, optionIndex) => (
                <li key={optionIndex} className="break-words">
                  {option}
                  {question.correctAnswer === optionIndex + 1 && <span className="font-medium"> — правильный ответ</span>}
                </li>
              ))}
            </ol>
          </li>
        ))}
      </ol>
      <div className="flex flex-wrap items-start gap-3">
        <Link href={`/tests/${test.id}/edit`} className="rounded border border-zinc-400 px-3 py-2">
          Редактировать
        </Link>
        <DeleteTestForm id={test.id} />
      </div>
    </>
  );
}
