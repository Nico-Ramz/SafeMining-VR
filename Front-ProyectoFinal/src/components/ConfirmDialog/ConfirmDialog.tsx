// src/components/ConfirmDialog/ConfirmDialog.tsx
import { Dialog, DialogTitle, DialogContent, DialogContentText, DialogActions, Button, useTheme, useMediaQuery } from '@mui/material';

interface ConfirmDialogProps {
    open: boolean;
    title: string;
    content: string;
    onConfirm: () => void;
    onCancel: () => void;
}

export const ConfirmDialog = ({ open, title, content, onConfirm, onCancel }: ConfirmDialogProps) => {
    const theme = useTheme();
    // No lo hacemos fullScreen, pero hacemos que se adapte mejor con márgenes
    const isMobile = useMediaQuery(theme.breakpoints.down('sm'));

    return (
        <Dialog
            open={open}
            onClose={onCancel}
            PaperProps={{ elevation: 2, sx: { width: '100%', m: isMobile ? 2 : 4 } }}
        >
            <DialogTitle typography="h6">{title}</DialogTitle>
            <DialogContent>
                <DialogContentText>{content}</DialogContentText>
            </DialogContent>
            <DialogActions sx={{ p: 2, flexDirection: isMobile ? 'column' : 'row', gap: 1 }}>
                <Button onClick={onCancel} color="inherit" fullWidth={isMobile} sx={{ m: '0 !important' }}>
                    Cancelar
                </Button>
                <Button onClick={onConfirm} color="error" variant="contained" disableElevation fullWidth={isMobile} sx={{ m: '0 !important' }}>
                    Confirmar
                </Button>
            </DialogActions>
        </Dialog>
    );
};