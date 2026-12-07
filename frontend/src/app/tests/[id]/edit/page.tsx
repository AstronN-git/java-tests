import { getAuthorTest } from "../../../../lib/tests";
import { TestForm } from "../../test-form";

export default async function EditTestPage({ params }: { params: Promise<{ id: string }> }) {
  const test = await getAuthorTest((await params).id);
  return <TestForm key={test.id} test={test} />;
}
