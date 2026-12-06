import type { Metadata } from "next";
import type { ReactNode } from "react";
import "./globals.css";

export const metadata: Metadata = {
  title: "Сервис для проведения тестов",
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="ru">
      <body className="grid min-h-dvh place-items-center px-6 py-8 text-zinc-900">
        <main className="w-full max-w-xs">{children}</main>
      </body>
    </html>
  );
}
