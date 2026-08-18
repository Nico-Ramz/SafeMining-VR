import { BrowserRouter } from "react-router-dom";
import Aplicacion from "./routes/AppRoutes";
import { Suspense } from "react";
import Loader from "./components/Loader/Loader";
import { AuthProvider } from "./contexts/AuthContext";
import { ThemeContextProvider } from "./contexts/ThemeContext";
import { QueryProvider } from "./shared/providers/QueryProvider";
import { Toaster } from "./components/ui/sonner";
function App() {
  return (
    <ThemeContextProvider>
      <QueryProvider>
        <AuthProvider>
          <BrowserRouter>
            <Toaster />
            <div className="min-h-screen w-full p-0">
              <Suspense fallback={<Loader variant="container" />}>
                <Aplicacion />
              </Suspense>
            </div>
          </BrowserRouter>
        </AuthProvider>
      </QueryProvider>
    </ThemeContextProvider >
  );
}

export default App;
