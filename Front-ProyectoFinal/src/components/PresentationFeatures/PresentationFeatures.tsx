// @ts-nocheck
import { Box, Card, CardContent, Container, Typography, Grid, useTheme } from '@mui/material';
import { FaMapMarkedAlt, FaRoute, FaChartLine, FaShieldAlt } from 'react-icons/fa';

const features = [
  {
    title: 'Gestión de Inventario',
    description: 'Alta, modificación y baja de neumáticos por código único, con registro de historial y alertas específicas.',
    icon: FaChartLine,
  },
  {
    title: 'Ciclo de Vida y Estados',
    description: 'Control riguroso de transiciones (Mantenimiento, Recauchado, Ubicado, En Viaje, Final) para cada activo.',
    icon: FaRoute,
  },
  {
    title: 'Control de Flota y Posiciones',
    description: 'Configuración de tipos de vehículos y asignación exacta de neumáticos a posiciones físicas en el mapa de ruedas.',
    icon: FaMapMarkedAlt,
  },
  {
    title: 'Auditoría y Trazabilidad IoT',
    description: 'Registro de eventos manuales y lecturas RFID para validar salidas/llegadas y generar alertas ante inconsistencias.',
    icon: FaShieldAlt,
  },
];

export default function PresentationFeatures() {
  const theme = useTheme();

  return (
    <Box sx={{ py: { xs: 8, md: 12 }, bgcolor: 'background.paper' }}>
      <Container maxWidth="lg">
        <Typography
          variant="h6"
          color="secondary.main"
          sx={{ fontWeight: 'bold', mb: 1, textAlign: 'center', textTransform: 'uppercase', letterSpacing: '0.1em' }}
        >
          Características Clave
        </Typography>
        <Typography
          variant="h3"
          sx={{ fontWeight: 800, textAlign: 'center', mb: 8, color: 'text.primary' }}
        >
          Todo lo que necesitas en un solo lugar
        </Typography>

        <Grid container spacing={4}>
          {features.map((feature, index) => {
            const IconComponent = feature.icon;
            return (
              <Grid item xs={12} sm={6} md={3} key={index}>
                <Card
                  sx={{
                    height: '100%',
                    bgcolor: 'transparent',
                    border: '1px solid',
                    borderColor: 'divider',
                    boxShadow: 'none',
                    transition: 'transform 0.3s, box-shadow 0.3s',
                    '&:hover': {
                      transform: 'translateY(-8px)',
                      borderColor: 'primary.light',
                    },
                  }}
                >
                  <CardContent sx={{ p: 4, display: 'flex', flexDirection: 'column', alignItems: 'flex-start' }}>
                    <Box
                      sx={{
                        width: 56,
                        height: 56,
                        borderRadius: '16px',
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'center',
                        bgcolor: 'transparent',
                        color: 'primary.main',
                        mb: 3,
                        fontSize: '1.5rem',
                      }}
                    >
                      <IconComponent />
                    </Box>
                    <Typography variant="h5" sx={{ fontWeight: 700, mb: 2 }}>
                      {feature.title}
                    </Typography>
                    <Typography variant="body1" color="text.secondary" sx={{ lineHeight: 1.6 }}>
                      {feature.description}
                    </Typography>
                  </CardContent>
                </Card>
              </Grid>
            );
          })}
        </Grid>
      </Container>
    </Box>
  );
}
