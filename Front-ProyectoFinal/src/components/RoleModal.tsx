import { useState, useEffect } from "react";
import Dialog from "@mui/material/Dialog";
import DialogTitle from "@mui/material/DialogTitle";
import DialogContent from "@mui/material/DialogContent";
import DialogActions from "@mui/material/DialogActions";
import Button from "@mui/material/Button";
import TextField from "@mui/material/TextField";
import Box from "@mui/material/Box";
import IconButton from "@mui/material/IconButton";
import { MdClose } from "react-icons/md";

export type RoleItem = { key: string; displayName: string; color: string };

interface RoleModalProps {
  show: boolean;
  initial?: RoleItem | null;
  onSave: (role: RoleItem, isEdit: boolean) => void;
  onClose: () => void;
}

export default function RoleModal({
  show,
  initial = null,
  onSave,
  onClose,
}: RoleModalProps) {
  const [key, setKey] = useState(initial?.key ?? "");
  const [displayName, setDisplayName] = useState(initial?.displayName ?? "");
  const [color, setColor] = useState(initial?.color ?? "#1976d2");

  useEffect(() => {
    setKey(initial?.key ?? "");
    setDisplayName(initial?.displayName ?? "");
    setColor(initial?.color ?? "#1976d2");
  }, [initial, show]);

  const isEdit = !!initial;

  const handleSave = () => {
    if (!key.trim()) return;
    if (!/^[A-Z0-9_]+$/.test(key.trim())) return;
    if (!displayName.trim()) return;
    onSave({ key: key.trim(), displayName: displayName.trim(), color }, isEdit);
  };

  return (
    <Dialog open={show} onClose={onClose} maxWidth="xs" fullWidth>
      <DialogTitle sx={{ display: "flex", alignItems: "center", justifyContent: "space-between", pr: 1 }}>
        {isEdit ? `Editar rol ${initial?.key}` : "Nuevo rol"}
        <IconButton size="small" onClick={onClose} aria-label="cerrar">
          <MdClose size={20} />
        </IconButton>
      </DialogTitle>
      <DialogContent dividers>
        <Box sx={{ display: "flex", flexDirection: "column", gap: 2, pt: 0.5 }}>
          <TextField
            label="Clave del rol"
            value={key}
            onChange={(e) => setKey(e.target.value)}
            disabled={isEdit}
            placeholder="ROLE_XYZ"
            size="small"
            fullWidth
            helperText="Solo mayúsculas, números y guión bajo."
          />
          <TextField
            label="Nombre a mostrar"
            value={displayName}
            onChange={(e) => setDisplayName(e.target.value)}
            placeholder="Ej: Administrador"
            size="small"
            fullWidth
          />
          <Box sx={{ display: "flex", alignItems: "center", gap: 2 }}>
            <Box
              component="input"
              type="color"
              value={color}
              onChange={(e: React.ChangeEvent<HTMLInputElement>) =>
                setColor(e.target.value)
              }
              sx={{
                width: 40,
                height: 40,
                border: "none",
                borderRadius: 1,
                cursor: "pointer",
                p: 0,
              }}
            />
            <TextField
              label="Color (hex)"
              value={color}
              onChange={(e) => setColor(e.target.value)}
              size="small"
              sx={{ flex: 1 }}
            />
          </Box>
        </Box>
      </DialogContent>
      <DialogActions sx={{ px: 2, py: 1.5 }}>
        <Button onClick={onClose}>Cancelar</Button>
        <Button variant="contained" onClick={handleSave} disabled={!key.trim() || !displayName.trim()}>
          {isEdit ? "Guardar" : "Agregar"}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
