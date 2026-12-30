import { useState } from 'react';
import { Box, Button, Container, Typography, useTheme } from '@mui/material';
import DemoPresentation from '../DemoPresentation/DemoPresentation';

export default function PresentationCTA() {
  const theme = useTheme();
  const [demoOpen, setDemoOpen] = useState(false);

  return (
    <Box sx={{ py: { xs: 8, md: 12 }, bgcolor: 'background.default' }}>
      <Container maxWidth="md">
        <Box
          sx={{
            textAlign: 'center',
            p: { xs: 4, md: 8 },
            borderRadius: '24px',
            background: `linear-gradient(135deg, ${
              theme.palette.mode === 'dark' ? theme.palette.background.paper : theme.palette.common.white
            } 0%, ${theme.palette.mode === 'dark' ? theme.palette.background.default : '#f0f4f8'} 100%)`,
            border: '1px solid',
            borderColor: 'divider',
            boxShadow: `0 20px 40px ${theme.palette.mode === 'dark' ? 'rgba(0,0,0,0.4)' : 'rgba(0,0,0,0.05)'}`,
          }}
        >
          <Typography variant="h3" sx={{ fontWeight: 800, mb: 3 }}>
            ¿Listo para Transformar el Control de tus Neumáticos?
          </Typography>
          <Typography variant="h6" color="text.secondary" sx={{ mb: 5, fontWeight: 400 }}>
            Optimiza tu inventario, controla cada estado del ciclo de vida y recibe alertas automáticas de anomalías con Tracker Truck.
          </Typography>
          <Button
            variant="contained"
            color="secondary"
            size="large"
            onClick={() => setDemoOpen(true)}
            sx={{
              px: 6,
              py: 2,
              fontSize: '1.2rem',
              borderRadius: '12px',
              fontWeight: 'bold',
              boxShadow: `0 8px 16px ${theme.palette.secondary.main}50`,
              transition: 'transform 0.2s',
              '&:hover': {
                transform: 'scale(1.05)',
              },
            }}
          >
            Comenzar Ahora
          </Button>
        </Box>
      </Container>
      <DemoPresentation open={demoOpen} onClose={() => setDemoOpen(false)} />
    </Box>
  );
}
