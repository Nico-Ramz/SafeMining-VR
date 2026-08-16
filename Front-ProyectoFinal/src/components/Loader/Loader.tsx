import React from 'react';
import Box from '@mui/material/Box';
import CircularProgress from '@mui/material/CircularProgress';
import Typography from '@mui/material/Typography';

// Definimos las variantes posibles para el Loader
type LoaderVariant = 'fullscreen' | 'container' | 'inline';

interface LoaderProps {
  variant?: LoaderVariant;
  text?: string; // Por si en algún momento quieres pasarle un mensaje de "Cargando..."
}

const Loader: React.FC<LoaderProps> = ({ variant = 'container', text }) => {
  // 1. Variante: Inline (Solo el spinner, ideal para botones o pequeños rincones)
  if (variant === 'inline') {
    return <CircularProgress size={24} color="inherit" />;
  }

  // 2. Variante: Fullscreen (Cubre toda la pantalla, ideal para transiciones globales)
  if (variant === 'fullscreen') {
    return (
      <Box
        sx={{
          position: 'fixed',
          top: 0,
          left: 0,
          width: '100vw',
          height: '100vh',
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          justifyContent: 'center',
          backgroundColor: 'background.default',
          zIndex: (theme) => theme.zIndex.drawer + 2, // Asegura que quede por encima de todo
        }}
      >
        <CircularProgress size={60} />
        {text && (
          <Typography variant="h6" color="text.secondary" sx={{ mt: 2 }}>
            {text}
          </Typography>
        )}
      </Box>
    );
  }

  // 3. Variante: Container (La que usas en el Suspense, se adapta al padre)
  return (
    <Box
      sx={{
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        width: '100%',
        height: '100%',
        minHeight: '200px', // Un alto mínimo por si el padre no tiene altura definida
        flexGrow: 1,
      }}
    >
      <CircularProgress />
      {text && (
        <Typography variant="body1" color="text.secondary" sx={{ mt: 2 }}>
          {text}
        </Typography>
      )}
    </Box>
  );
};

export default Loader;