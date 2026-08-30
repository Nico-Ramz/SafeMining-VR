// src/theme/theme.ts
import { createTheme } from "@mui/material";
import type { PaletteMode } from "@mui/material";

const getDesignTokens = (mode: PaletteMode) => ({
  palette: {
    mode,
    primary: {
      main: mode === "dark" ? "#3B82F6" : "#18365F",
      light: mode === "dark" ? "#60A5FA" : "#2A52BE",
      dark: mode === "dark" ? "#1D4ED8" : "#0F2440",
    },
    secondary: {
      main: mode === "dark" ? "#F97316" : "#EA580C",
      light: mode === "dark" ? "#FB923C" : "#F97316",
      dark: mode === "dark" ? "#C2410C" : "#9A3412",
    },
    background: {
      default: mode === "dark" ? "#0A0F1D" : "#F7F8F3",
      paper: mode === "dark" ? "#131D32" : "#FFFFFF",
    },
    divider: mode === "dark" ? "rgba(255, 255, 255, 0.08)" : "rgba(0, 0, 0, 0.08)",
    text: {
      primary: mode === "dark" ? "#F8FAFC" : "#0F172A",
      secondary: mode === "dark" ? "#94A3B8" : "#64748B",
    },
  },
  shape: {
    borderRadius: 8,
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