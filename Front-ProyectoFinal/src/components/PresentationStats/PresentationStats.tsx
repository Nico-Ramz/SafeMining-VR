// @ts-nocheck
import { Box, Container, Grid, Typography } from '@mui/material';

const stats = [
  { value: 'Inventario', label: 'Registro con código único' },
  { value: 'Flota', label: 'Mapeo de posiciones físicas' },
  { value: 'Eventos', label: 'Historial auditable' },
  { value: 'IoT', label: 'Validación automatizada' },
];

export default function PresentationStats() {
  return (
    <Box
      sx={{
        py: 8,
        bgcolor: 'primary.dark',
        color: 'primary.contrastText',
      }}
    >
      <Container maxWidth="lg">
        <Grid container spacing={4} justifyContent="center" alignItems="center">
          {stats.map((stat, index) => (
            <Grid item xs={6} sm={3} key={index}>
              <Box sx={{ textAlign: 'center' }}>
                <Typography
                  variant="h4"
                  sx={{
                    fontWeight: 900,
                    mb: 1,
                    color: 'common.white',
                    display: 'flex',
                    justifyContent: 'center',
                  }}
                >
                  {stat.value}
                </Typography>
                <Typography variant="subtitle1" sx={{ fontWeight: 500, color: 'primary.light' }}>
                  {stat.label}
                </Typography>
              </Box>
            </Grid>
          ))}
        </Grid>
      </Container>
    </Box>
  );
}
