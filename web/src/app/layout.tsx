import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "EduManager — Centre de formation",
  description: "Gérez les inscriptions, les cours et le suivi des apprenants.",
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="fr">
      <body>{children}</body>
    </html>
  );
}
