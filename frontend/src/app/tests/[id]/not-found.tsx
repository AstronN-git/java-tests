import Link from "next/link";

export default function TestNotFound() {
  return (
    <>
      <h1 className="mb-4 text-2xl font-semibold">Тест не найден</h1>
      <Link href="/tests" className="text-sm underline">Мои тесты</Link>
    </>
  );
}
