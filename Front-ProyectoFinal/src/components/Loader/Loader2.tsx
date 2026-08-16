// src/components/Loader/Loader.tsx
import { Box, CircularProgress } from '@mui/material';

export const Loader = () => {
    return (
        <Box
            display="flex"
            justifyContent="center"
            alignItems="center"
            minHeight={{ xs: '150px', sm: '200px', md: '300px' }} // Altura adaptable
            width="100%"
        >
            <CircularProgress color="primary" />
        </Box>
    );
};