import Link from "next/link";

export default function InviteNotFound() {
  return (
    <>
      <h1 className="mb-4 text-2xl font-semibold">Тест по этому коду не найден</h1>
      <Link href="/tests/take" className="text-sm underline">Ввести код</Link>
    </>
  );
}
