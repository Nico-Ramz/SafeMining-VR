import { useState, useEffect } from 'react';
import { 
  Box, Typography, Container, Paper, Tabs, Tab, TextField, Button, 
  Table, TableBody, TableCell, TableContainer, TableHead, TableRow, 
  IconButton, Dialog, DialogTitle, DialogContent, DialogActions, 
  Chip, Snackbar, Alert, FormGroup, FormControlLabel, Checkbox
} from '@mui/material';
import SecurityIcon from '@mui/icons-material/Security';
import EditIcon from '@mui/icons-material/Edit';
import BlockIcon from '@mui/icons-material/Block';
import CheckCircleIcon from '@mui/icons-material/CheckCircle';
import AddIcon from '@mui/icons-material/Add';
import { SecurityAdminService } from '../services/SecurityAdminService';
import type { IUser, IRole } from '../types';

function CustomTabPanel({ children, value, index }: any) {
  return (
    <div hidden={value !== index}>
      {value === index && <Box sx={{ pt: 3 }}>{children}</Box>}
    </div>
  );
}

export const SecurityPage = () => {
  const [tabValue, setTabValue] = useState(0);
  const [users, setUsers] = useState<IUser[]>([]);
  const [roles, setRoles] = useState<IRole[]>([]);
  
  const [snackbar, setSnackbar] = useState<{ open: boolean; message: string; severity: 'success' | 'error' | 'info' }>({
    open: false, message: '', severity: 'info'
  });

  const showNotification = (message: string, severity: 'success' | 'error' | 'info') => {
    setSnackbar({ open: true, message, severity });
  };

  const loadData = async () => {
    try {
      const [usersData, rolesData] = await Promise.all([
        SecurityAdminService.getUsers(),
        SecurityAdminService.getRoles(),
      ]);
      setUsers(usersData);
      setRoles(rolesData);
    } catch (error: any) {
      showNotification('Error al cargar datos del servidor.', 'error');
    }
  };

  useEffect(() => { loadData(); }, []);

  // --- ESTADOS USUARIO ---
  const [openUserModal, setOpenUserModal] = useState(false);
  const [editingUser, setEditingUser] = useState<IUser | null>(null);
  const [userForm, setUserForm] = useState<{ username: string, email: string, password?: string, roles: string[] }>({ 
    username: '', email: '', password: '', roles: [] 
  });

  const handleOpenUserModal = (user?: IUser) => {
    if (user) {
      setEditingUser(user);
      setUserForm({ username: user.username, email: user.email, roles: [...user.roles] });
    } else {
      setEditingUser(null);
      setUserForm({ username: '', email: '', password: '', roles: [] });
    }
    setOpenUserModal(true);
  };

  const handleRoleCheckboxToggle = (roleName: string, isChecked: boolean) => {
    setUserForm(prev => {
      if (isChecked) return { ...prev, roles: [...prev.roles, roleName] };
      return { ...prev, roles: prev.roles.filter(r => r !== roleName) };
    });
  };

  const handleSaveUser = async () => {
    if (userForm.roles.length === 0) {
      showNotification('Debes asignar al menos un rol al usuario.', 'error');
      return;
    }
    try {
      if (editingUser) {
        await SecurityAdminService.updateUser(editingUser.id, { username: userForm.username, email: userForm.email, roles: userForm.roles });
        showNotification('Usuario actualizado exitosamente.', 'success');
      } else {
        await SecurityAdminService.createUser(userForm);
        showNotification('Usuario creado exitosamente.', 'success');
      }
      setOpenUserModal(false);
      loadData();
    } catch (error: any) {
      showNotification(error.message || 'Error al procesar el usuario.', 'error');
    }
  };

  const handleToggleUserStatus = async (id: number) => {
    try {
      await SecurityAdminService.toggleUserStatus(id);
      showNotification('Estado modificado con éxito.', 'success');
      loadData();
    } catch (error: any) {
      showNotification(error.message || 'Error al modificar estado.', 'error');
    }
  };

  // --- ESTADOS ROL ---
  const [openRoleModal, setOpenRoleModal] = useState(false);
  const [editingRole, setEditingRole] = useState<IRole | null>(null);
  const [roleNameForm, setRoleNameForm] = useState('');

  const handleOpenRoleModal = (role?: IRole) => {
    if (role) {
      setEditingRole(role);
      setRoleNameForm(role.name);
    } else {
      setEditingRole(null);
      setRoleNameForm('');
    }
    setOpenRoleModal(true);
  };

  const handleSaveRole = async () => {
    try {
      if (editingRole) {
        await SecurityAdminService.updateRole(editingRole.id, roleNameForm);
        showNotification('Rol actualizado exitosamente.', 'success');
      } else {
        await SecurityAdminService.createRole(roleNameForm);
        showNotification('Rol creado exitosamente.', 'success');
      }
      setOpenRoleModal(false);
      loadData();
    } catch (error: any) {
      showNotification(error.message || 'Error al procesar el rol.', 'error');
    }
  };

  const handleToggleRoleStatus = async (id: number) => {
    try {
      await SecurityAdminService.toggleRoleStatus(id);
      showNotification('Estado del rol modificado con éxito.', 'success');
      loadData();
    } catch (error: any) {
      showNotification(error.message || 'Error al modificar estado.', 'error');
    }
  };

  return (
    <Container maxWidth="lg" sx={{ mt: { xs: 4, md: 6 }, mb: 4 }}>
      <Box sx={{ display: 'flex', alignItems: 'center', mb: 3, gap: 1.5 }}>
        <SecurityIcon color="primary" sx={{ fontSize: 36 }} />
        <Typography variant="h4" component="h1" sx={{ fontWeight: 'bold', color: 'primary.main' }}>
          Gestión de Seguridad Integral
        </Typography>
      </Box>

      <Paper elevation={3} sx={{ borderRadius: 3, overflow: 'hidden' }}>
        <Box sx={{ borderBottom: 1, borderColor: 'divider', bgcolor: 'background.default' }}>
          <Tabs value={tabValue} onChange={(_e, val) => setTabValue(val)} variant="fullWidth">
            <Tab label="Usuarios" />
            <Tab label="Roles del Sistema" />
          </Tabs>
        </Box>

        <Box sx={{ p: { xs: 2, sm: 4 } }}>
          {/* TAB 1: USUARIOS */}
          <CustomTabPanel value={tabValue} index={0}>
            <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 2 }}>
              <Typography variant="h6" sx={{ fontWeight: 600 }}>Directorio de Usuarios</Typography>
              <Button variant="contained" startIcon={<AddIcon />} onClick={() => handleOpenUserModal()}>Nuevo Usuario</Button>
            </Box>
            <TableContainer component={Paper} variant="outlined">
              <Table>
                <TableHead sx={{ bgcolor: 'action.hover' }}>
                  <TableRow>
                    <TableCell>ID</TableCell>
                    <TableCell>Usuario</TableCell>
                    <TableCell>Email</TableCell>
                    <TableCell>Roles</TableCell>
                    <TableCell align="center">Estado</TableCell>
                    <TableCell align="right">Acciones</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {users.map((u) => (
                    <TableRow key={u.id}>
                      <TableCell>{u.id}</TableCell>
                      <TableCell>{u.username}</TableCell>
                      <TableCell>{u.email}</TableCell>
                      <TableCell>
                        <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 0.5 }}>
                          {u.roles.map(r => <Chip key={r} label={r} size="small" color="primary" variant="outlined" />)}
                        </Box>
                      </TableCell>
                      <TableCell align="center">
                        <Chip label={u.fechaHoraBaja ? "Inactivo" : "Activo"} color={u.fechaHoraBaja ? "error" : "success"} size="small" />
                      </TableCell>
                      <TableCell align="right">
                        <IconButton color="primary" onClick={() => handleOpenUserModal(u)}><EditIcon /></IconButton>
                        <IconButton color={u.fechaHoraBaja ? "success" : "error"} onClick={() => handleToggleUserStatus(u.id)}>
                          {u.fechaHoraBaja ? <CheckCircleIcon /> : <BlockIcon />}
                        </IconButton>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableContainer>
          </CustomTabPanel>

          {/* TAB 2: ROLES */}
          <CustomTabPanel value={tabValue} index={1}>
             <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 2 }}>
              <Typography variant="h6" sx={{ fontWeight: 600 }}>Gestión de Permisos</Typography>
              <Button 
                variant="contained" 
                color="warning"
                startIcon={<AddIcon />} 
                onClick={() => handleOpenRoleModal()}
              >
                Nuevo Rol
              </Button>
            </Box>
            <TableContainer component={Paper} variant="outlined">
              <Table>
                <TableHead sx={{ bgcolor: 'action.hover' }}>
                  <TableRow>
                    <TableCell>ID</TableCell>
                    <TableCell>Nombre del Rol</TableCell>
                    <TableCell align="center">Estado</TableCell>
                    <TableCell align="right">Acciones</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {roles.map((r) => (
                    <TableRow key={r.id}>
                      <TableCell>{r.id}</TableCell>
                      <TableCell>
                        <Chip 
                          label={r.name} 
                          size="small" 
                          color="warning" 
                        />
                      </TableCell>
                      <TableCell align="center">
                        <Chip 
                          label={r.fechaHoraBaja ? "Inactivo" : "Activo"} 
                          color={r.fechaHoraBaja ? "error" : "success"} 
                          size="small" 
                          variant="outlined" 
                        />
                      </TableCell>
                      <TableCell align="right">
                        <IconButton color="primary" onClick={() => handleOpenRoleModal(r)}>
                          <EditIcon fontSize="small" />
                        </IconButton>
                        <IconButton color={r.fechaHoraBaja ? "success" : "error"} onClick={() => handleToggleRoleStatus(r.id)}>
                          {r.fechaHoraBaja ? <CheckCircleIcon fontSize="small" /> : <BlockIcon fontSize="small" />}
                        </IconButton>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableContainer>
          </CustomTabPanel>
        </Box>
      </Paper>

      {/* MODAL USUARIO */}
      <Dialog open={openUserModal} onClose={() => setOpenUserModal(false)} fullWidth maxWidth="sm">
        <DialogTitle>{editingUser ? 'Editar Usuario' : 'Crear Nuevo Usuario'}</DialogTitle>
        <DialogContent dividers sx={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
          <TextField label="Usuario" fullWidth value={userForm.username} onChange={e => setUserForm({...userForm, username: e.target.value})} />
          <TextField label="Email" type="email" fullWidth value={userForm.email} onChange={e => setUserForm({...userForm, email: e.target.value})} />
          {!editingUser && (
            <TextField label="Contraseña Temporal" type="password" fullWidth value={userForm.password} onChange={e => setUserForm({...userForm, password: e.target.value})} />
          )}
          
          <Paper variant="outlined" sx={{ p: 2, mt: 1, bgcolor: 'background.default' }}>
            <Typography variant="subtitle2" color="text.secondary" sx={{ mb: 1 }}>
              Roles Asignados
            </Typography>
            <FormGroup row>
              {roles.filter(r => !r.fechaHoraBaja).map((r) => (
                <FormControlLabel
                  key={r.id}
                  control={
                    <Checkbox 
                      checked={userForm.roles.includes(r.name)}
                      onChange={(e) => handleRoleCheckboxToggle(r.name, e.target.checked)}
                      color="primary"
                    />
                  }
                  label={r.name}
                  sx={{ width: '45%' }}
                />
              ))}
            </FormGroup>
          </Paper>

        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button onClick={() => setOpenUserModal(false)}>Cancelar</Button>
          <Button variant="contained" onClick={handleSaveUser}>Guardar</Button>
        </DialogActions>
      </Dialog>

      {/* MODAL ROL */}
      <Dialog open={openRoleModal} onClose={() => setOpenRoleModal(false)} fullWidth maxWidth="xs">
        <DialogTitle>{editingRole ? 'Editar Rol' : 'Crear Nuevo Rol'}</DialogTitle>
        <DialogContent dividers>
          <TextField 
            label="Nombre del Rol (Ej: SUPERVISOR)" 
            fullWidth 
            value={roleNameForm} 
            onChange={e => setRoleNameForm(e.target.value)} 
          />
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button onClick={() => setOpenRoleModal(false)}>Cancelar</Button>
          <Button variant="contained" color="warning" onClick={handleSaveRole}>Guardar</Button>
        </DialogActions>
      </Dialog>

      {/* SNACKBAR */}
      <Snackbar open={snackbar.open} autoHideDuration={6000} onClose={() => setSnackbar(p => ({...p, open: false}))} anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }}>
        <Alert onClose={() => setSnackbar(p => ({...p, open: false}))} severity={snackbar.severity} sx={{ width: '100%' }} variant="filled">
          {snackbar.message}
        </Alert>
      </Snackbar>

    </Container>
  );
};