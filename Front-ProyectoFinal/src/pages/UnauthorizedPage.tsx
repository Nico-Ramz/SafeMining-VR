import React from 'react';
import {
  Box,
  Container,
  Card,
  CardContent,
  Typography,
  Button,
  Stack,
  useTheme
} from '@mui/material';
import { useNavigate } from 'react-router-dom';
import { FaLock, FaArrowLeft, FaHome } from 'react-icons/fa';

const UnauthorizedPage: React.FC = () => {
  const navigate = useNavigate();
  const theme = useTheme();

  const handleGoBack = () => {
    navigate(-1);
  };

  const handleGoHome = () => {
    navigate('/');
  };

  return (
    <Box
      sx={{
        minHeight: '100vh',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        bgcolor: 'background.default',
        p: 2
      }}
    >
      <Container maxWidth="sm">
        <Card
          elevation={theme.palette.mode === 'dark' ? 2 : 6}
          sx={{
            borderRadius: 3,
            textAlign: 'center',
            bgcolor: 'background.paper',
            overflow: 'hidden'
          }}
        >
          {/* Tira roja superior para indicar error/bloqueo */}
          <Box sx={{ height: 6, bgcolor: 'error.main' }} />

          <CardContent sx={{ p: { xs: 4, sm: 6 } }}>

            {/* Contenedor del Ícono */}
            <Box
              sx={{
                mb: 3,
                display: 'inline-flex',
                p: 3,
                borderRadius: '50%',
                bgcolor: theme.palette.mode === 'dark' ? 'rgba(211, 47, 47, 0.15)' : 'error.light',
                color: theme.palette.mode === 'dark' ? 'error.light' : 'error.contrastText',
              }}
            >
              <FaLock size={48} />
            </Box>

            {/* Textos */}
            <Typography variant="h4" component="h1" fontWeight="bold" gutterBottom color="text.primary">
              Acceso Denegado
            </Typography>
            <Typography variant="body1" color="text.secondary" sx={{ mb: 4, px: { sm: 2 } }}>
              No tienes permisos para acceder a esta página.
              Contacta al administrador si crees que esto es un error.
            </Typography>

            {/* Botones organizados con Stack */}
            <Stack spacing={2} direction="column" sx={{ px: { sm: 4 } }}>
              <Button
                variant="contained"
                color="primary"
                size="large"
                onClick={handleGoBack}
                startIcon={<FaArrowLeft />}
                sx={{ borderRadius: 2, py: 1.5 }}
              >
                Volver Atrás
              </Button>

              <Button
                variant="outlined"
                color="inherit"
                size="large"
                onClick={handleGoHome}
                startIcon={<FaHome />}
                sx={{
                  borderRadius: 2,
                  py: 1.5,
                  color: 'text.secondary',
                  borderColor: 'divider',
                  '&:hover': {
                    borderColor: 'primary.main',
                    color: 'primary.main'
                  }
                }}
              >
                Ir al Inicio
              </Button>
            </Stack>

          </CardContent>
        </Card>
      </Container>
    </Box>
  );
};

export default UnauthorizedPage;