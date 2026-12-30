import { BrowserRouter } from "react-router-dom";
import Aplicacion from "./routes/AppRoutes";
import { Suspense } from "react";
import Loader from "./components/Loader/Loader";
import { AuthProvider } from "./contexts/AuthContext";
import { ThemeContextProvider } from "./contexts/ThemeContext";
import { QueryProvider } from "./shared/providers/QueryProvider";
import { BrandingProvider } from "./contexts/BrandingContext";
import { Toaster } from "./components/ui/sonner";
function App() {
  return (
    <ThemeContextProvider>
      <QueryProvider>
        <AuthProvider>
          <BrandingProvider>
            <BrowserRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
              <Toaster position="top-right" richColors />
              <div className="min-h-screen w-full p-0 bg-background text-foreground" style={{ backgroundColor: "var(--background)", color: "var(--foreground)" }}>
                <Suspense fallback={<Loader variant="container" />}>
                  <Aplicacion />
                </Suspense>
              </div>
            </BrowserRouter>
          </BrandingProvider>
        </AuthProvider>
      </QueryProvider>
    </ThemeContextProvider >
  );
}

export default App;
