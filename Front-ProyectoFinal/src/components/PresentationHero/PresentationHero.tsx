import { useState } from 'react';
import { Box, Button, Container, Typography, useTheme } from '@mui/material';
import { FaTruckMoving, FaArrowRight } from 'react-icons/fa';
import DemoPresentation from '../DemoPresentation/DemoPresentation';

export default function PresentationHero() {
  const theme = useTheme();
  const [demoOpen, setDemoOpen] = useState(false);

  return (
    <Box
      sx={{
        position: 'relative',
        bgcolor: 'background.default',
        pt: { xs: 8, md: 16 },
        pb: { xs: 8, md: 12 },
        overflow: 'hidden',
      }}
    >
      <Container maxWidth="lg" sx={{ position: 'relative', zIndex: 1 }}>
        <Box sx={{ maxWidth: 800, mx: 'auto', textAlign: 'center' }}>
          <Box
            sx={{
              display: 'inline-flex',
              alignItems: 'center',
              gap: 1,
              px: 2,
              py: 1,
              borderRadius: '20px',
              bgcolor: theme.palette.mode === 'dark' ? 'rgba(94, 146, 243, 0.1)' : 'rgba(25, 118, 210, 0.1)',
              color: 'primary.main',
              mb: 3,
            }}
          >
            <FaTruckMoving />
            <Typography variant="body2" fontWeight="bold">
              Gestión Integral de Neumáticos
            </Typography>
          </Box>

          <Typography
            variant="h1"
            sx={{
              fontSize: { xs: '2.5rem', md: '3.75rem' },
              fontWeight: 800,
              lineHeight: 1.2,
              mb: 3,
              letterSpacing: '-0.02em',
              background: `linear-gradient(135deg, ${theme.palette.primary.main} 0%, ${theme.palette.secondary.main} 100%)`,
              WebkitBackgroundClip: 'text',
              WebkitTextFillColor: 'transparent',
            }}
          >
            Trazabilidad y Control Total de tus Neumáticos
          </Typography>

          <Typography
            variant="h6"
            color="text.secondary"
            sx={{ mb: 5, fontWeight: 400, fontSize: { xs: '1.1rem', md: '1.25rem' } }}
          >
            Sistema especializado en la gestión integral de neumáticos. Registra el ciclo de vida, controla la asignación exacta en posiciones de vehículos y audita cada evento mediante integración IoT para detectar inconsistencias.
          </Typography>

          <Box sx={{ display: 'flex', gap: 2, justifyContent: 'center', flexWrap: 'wrap' }}>
            <Button
              variant="contained"
              size="large"
              onClick={() => setDemoOpen(true)}
              endIcon={<FaArrowRight />}
              sx={{
                px: 4,
                py: 1.5,
                fontSize: '1.1rem',
                borderRadius: '12px',
                boxShadow: `0 8px 16px ${theme.palette.primary.main}40`,
                transition: 'transform 0.2s',
                '&:hover': {
                  transform: 'translateY(-2px)',
                },
              }}
            >
              Comenzar Ahora
            </Button>
          </Box>
        </Box>
      </Container>
      

      <DemoPresentation open={demoOpen} onClose={() => setDemoOpen(false)} />
    </Box>
  );
}
