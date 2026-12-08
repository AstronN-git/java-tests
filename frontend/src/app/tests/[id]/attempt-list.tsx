import type { TestAttemptDetails } from "../../../generated";

const attemptTime = new Intl.DateTimeFormat("ru-RU", {
  dateStyle: "short", timeStyle: "medium", timeZone: "UTC",
});

export function AttemptList({ attempts }: { attempts: TestAttemptDetails[] }) {
  return (
    <section className="mt-6">
      <h2 className="mb-3 text-lg font-semibold">Кто прошёл</h2>
      {attempts.length === 0 ? (
        <p className="text-sm">Пока нет ответов.</p>
      ) : (
        <ul className="space-y-3">
          {attempts.map((attempt) => (
            <li key={attempt.id}>
              <details className="text-sm">
                <summary className="cursor-pointer break-words">
                  <strong>{attempt.participantLogin}</strong> — {attempt.correctCount} из {attempt.answers.length}
                  <time className="ml-2 text-zinc-600" dateTime={attempt.submittedAt.toISOString()}>
                    {attemptTime.format(attempt.submittedAt)} UTC
                  </time>
                </summary>
                <ol className="mt-2 list-decimal space-y-2 pl-5">
                  {attempt.answers.map((answer, index) => (
                    <li key={index} className="break-words">
                      <p className="whitespace-pre-wrap">{answer.statement}</p>
                      <p>Ответ: {answer.options[answer.selectedAnswer - 1]}</p>
                      {answer.selectedAnswer !== answer.correctAnswer && (
                        <p>Правильный ответ: {answer.options[answer.correctAnswer - 1]}</p>
                      )}
                    </li>
                  ))}
                </ol>
              </details>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
