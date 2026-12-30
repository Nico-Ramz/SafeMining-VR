import { BrowserRouter } from "react-router-dom";
import Aplicacion from "./routes/AppRoutes";
import { Suspense } from "react";
import Loader from "./components/Loader/Loader";
import { AuthProvider } from "./contexts/AuthContext";
import { ThemeContextProvider } from "./contexts/ThemeContext";
import { QueryProvider } from "./shared/providers/QueryProvider";
import { GlobalSnackbar } from "./shared/components/GlobalSnackbar";
function App() {
  return (
    <ThemeContextProvider>
      <QueryProvider>
        <AuthProvider>
          <BrowserRouter>
            <GlobalSnackbar />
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
