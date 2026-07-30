import type { Metadata } from "next";
import { Archivo, Public_Sans } from "next/font/google";
import "./globals.css";

/*
 * Self-hosted at build time via next/font, replacing a raw Google Fonts <link> in <head>. That
 * pattern is render-blocking, adds a third-party request on every page, and causes a layout shift
 * as the fallback swaps out.
 */
const archivo = Archivo({
  subsets: ["latin"],
  weight: ["400", "500", "700", "800", "900"],
  variable: "--font-archivo",
  display: "swap",
});

const publicSans = Public_Sans({
  subsets: ["latin"],
  weight: ["300", "400", "500", "600", "700"],
  variable: "--font-public-sans",
  display: "swap",
});
import { AuthProvider } from "@/lib/auth-context";
import AppLayout from "@/components/AppLayout";

export const metadata: Metadata = {
  title: "MARTA Onboarding",
  description: "MARTA Technology Intern Onboarding Portal",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en" className={`${archivo.variable} ${publicSans.variable}`}>
      {/* `font-public` was never a generated utility — the theme token is --font-public-sans. */}
      <body className="antialiased font-public-sans text-marta-slate-900">
        <AuthProvider>
          <AppLayout>{children}</AppLayout>
        </AuthProvider>
      </body>
    </html>
  );
}
