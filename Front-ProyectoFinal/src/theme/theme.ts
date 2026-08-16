// src/theme/theme.ts
import { createTheme } from "@mui/material";
import type { PaletteMode } from "@mui/material";

const getDesignTokens = (mode: PaletteMode) => ({
  palette: {
    mode,
    primary: {
      // Un azul más técnico/industrial
      main: mode === "dark" ? "#5e92f3" : "#1976d2",
      light: mode === "dark" ? "#8ebaf8" : "#42a5f5",
      dark: mode === "dark" ? "#2b5fb3" : "#1565c0",
    },
    secondary: {
      // Ámbar/Naranja para contraste, ideal para estados de flota o alertas
      main: mode === "dark" ? "#ffb74d" : "#f57c00",
      light: mode === "dark" ? "#ffe0b2" : "#ff9800",
      dark: mode === "dark" ? "#f57c00" : "#e65100",
    },
    background: {
      default: mode === "dark" ? "#0b0f19" : "#f4f6f8",
      paper: mode === "dark" ? "#111827" : "#ffffff", // Tonos ligeramente más grisáceos para reducir fatiga visual
    },
    divider: mode === "dark" ? "rgba(255,255,255,0.08)" : "rgba(0,0,0,0.06)",
  },
  shape: {
    borderRadius: 8, // Bajé un poco el border radius para que se vea más como software de gestión
  },
  typography: {
    fontFamily: '"Inter", "Segoe UI", "Roboto", "Helvetica", "Arial", sans-serif',
    h6: { fontWeight: 600 },
    button: { textTransform: "none" as const, fontWeight: 600 },
  },
  components: {
    MuiButton: {
      styleOverrides: {
        root: { borderRadius: 8 },
      },
    },
    MuiPaper: {
      styleOverrides: {
        root: { backgroundImage: "none" },
      },
    },
    MuiAppBar: {
      styleOverrides: {
        root: {
          backgroundImage: "none",
          boxShadow: "none",
          borderBottom: "1px solid",
          borderColor: "divider",
        },
      },
    },
  },
});

export const createAppTheme = (mode: PaletteMode) =>
  createTheme(getDesignTokens(mode));