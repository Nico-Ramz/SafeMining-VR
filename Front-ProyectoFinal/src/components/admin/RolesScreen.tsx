import { useState, useEffect } from "react";
import { Plus, ChevronDown, ChevronUp, Pencil, X } from "lucide-react";
import { PageHeader, PrimaryBtn, StatusBadge, colors, Card } from "../shared";
import { SecurityAdminService } from "../../services/SecurityAdminService";
import type { IRole, IPermiso } from "../../types";
import { toast } from "sonner";

function CreateRoleModal({ 
  onClose, 
  onSave, 
  existingNames, 
  permisosDisponibles,
  frontendPathsDisponibles,
  roleToEdit
}: { 
  onClose: () => void, 
  onSave: (role: any) => void, 
  existingNames: string[],
  permisosDisponibles: IPermiso[],
  frontendPathsDisponibles: any[],
  roleToEdit?: IRole | null
}) {
  const [name, setName] = useState(roleToEdit?.name || "");
  const [desc, setDesc] = useState(roleToEdit?.descripcion || "");
  const [selectedPermisoIds, setSelectedPermisoIds] = useState<number[]>(
    roleToEdit?.permisos?.map(p => p.id!) || []
  );
  const [selectedPathIds, setSelectedPathIds] = useState<number[]>(
    roleToEdit?.frontendPaths?.map(p => p.id!) || []
  );
  const [error, setError] = useState("");

  const togglePermiso = (pId: number) => {
    setSelectedPermisoIds(prev => prev.includes(pId) ? prev.filter(id => id !== pId) : [...prev, pId]);
  };

  const togglePath = (pId: number) => {
    setSelectedPathIds(prev => prev.includes(pId) ? prev.filter(id => id !== pId) : [...prev, pId]);
  };

  const handleSave = () => {
    if (!name.trim()) {
      setError("El nombre es requerido.");
      return;
    }
    
    // Check duplication only if name changed
    if (!roleToEdit || roleToEdit.name.toLowerCase() !== name.trim().toLowerCase()) {
      if (existingNames.map(n => n.toLowerCase()).includes(name.trim().toLowerCase())) {
        setError("Ya existe un rol con ese nombre.");
        return;
      }
    }

    if (selectedPermisoIds.length === 0 && selectedPathIds.length === 0) {
      setError("Debe seleccionar al menos un permiso o una ruta visual antes de guardar.");
      return;
    }

    const permisosAsignados = permisosDisponibles.filter(p => selectedPermisoIds.includes(p.id!));
    const pathsAsignados = frontendPathsDisponibles.filter(p => selectedPathIds.includes(p.id!));

    onSave({
      id: roleToEdit?.id,
      name: name.trim(),
      descripcion: desc,
      permisos: permisosAsignados,
      frontendPaths: pathsAsignados
    });
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center">
      <div className="absolute inset-0 bg-black/50" onClick={onClose} />
      <div className="relative bg-white rounded-xl shadow-2xl w-[640px] flex flex-col max-h-[85vh]">
        <div className="flex items-center justify-between px-6 py-5 border-b" style={{ borderColor: colors.border }}>
          <h3 className="font-semibold" style={{ color: colors.textPrimary }}>
            {roleToEdit ? "Editar Rol" : "Nuevo Rol Global"}
          </h3>
          <button onClick={onClose} className="p-1.5 rounded-lg hover:bg-gray-100"><X size={18} /></button>
        </div>
        
        <div className="flex-1 overflow-y-auto p-6 space-y-5">
          {error && (
            <div className="p-3 rounded-lg text-sm bg-red-50 text-red-600 border border-red-200">
              {error}
            </div>
          )}
          
          <div>
            <label className="block text-sm font-medium mb-1" style={{ color: colors.textPrimary }}>Nombre del Rol *</label>
            <input value={name} onChange={e => { setName(e.target.value); setError(""); }} placeholder="ej. Auditor Externo"
              className="w-full px-3 py-2.5 rounded-lg border text-sm outline-none" style={{ borderColor: colors.border }} />
          </div>
          <div>
            <label className="block text-sm font-medium mb-1" style={{ color: colors.textPrimary }}>Descripción</label>
            <textarea value={desc} onChange={e => setDesc(e.target.value)} rows={2}
              className="w-full px-3 py-2.5 rounded-lg border text-sm outline-none resize-none" style={{ borderColor: colors.border }} />
          </div>
          
          <div>
            <div className="text-sm font-medium mb-3" style={{ color: colors.textPrimary }}>Permisos Globales (Endpoints Backend)</div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-x-6 gap-y-4">
              {permisosDisponibles.map((perm) => (
                <label key={perm.id} className="flex items-start gap-2 cursor-pointer p-2 border rounded hover:bg-gray-50" style={{ borderColor: colors.border }}>
                  <input 
                    type="checkbox" 
                    checked={selectedPermisoIds.includes(perm.id!)} 
                    onChange={() => { togglePermiso(perm.id!); setError(""); }} 
                    style={{ accentColor: colors.primary }} 
                    className="mt-1 rounded" 
                  />
                  <div>
                    <span className="text-sm font-medium block" style={{ color: colors.textPrimary }}>
                      {perm.modulo}
                    </span>
                    <span className="text-[10px]" style={{ color: colors.textSecondary }}>
                      {perm.endpoints?.length || 0} endpoints
                    </span>
                  </div>
                </label>
              ))}
              {permisosDisponibles.length === 0 && (
                <div className="col-span-full text-sm italic" style={{ color: colors.textSecondary }}>
                  No hay permisos disponibles. Crea algunos primero en la pantalla de Permisos.
                </div>
              )}
            </div>
          </div>

          <div>
            <div className="text-sm font-medium mb-3 mt-2" style={{ color: colors.textPrimary }}>Rutas Visuales (Botones del Sidebar)</div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-x-6 gap-y-4">
              {frontendPathsDisponibles.map((path) => (
                <label key={path.id} className="flex items-start gap-2 cursor-pointer p-2 border rounded hover:bg-gray-50" style={{ borderColor: colors.border }}>
                  <input 
                    type="checkbox" 
                    checked={selectedPathIds.includes(path.id!)} 
                    onChange={() => { togglePath(path.id!); setError(""); }} 
                    style={{ accentColor: colors.primary }} 
                    className="mt-1 rounded" 
                  />
                  <div>
                    <span className="text-sm font-medium block" style={{ color: colors.textPrimary }}>
                      {path.label}
                    </span>
                    <span className="text-[10px] font-mono text-blue-600">
                      {path.url}
                    </span>
                  </div>
                </label>
              ))}
              {frontendPathsDisponibles.length === 0 && (
                <div className="col-span-full text-sm italic" style={{ color: colors.textSecondary }}>
                  No hay rutas visuales disponibles. Ve a "Rutas UI" y sincroniza el código.
                </div>
              )}
            </div>
          </div>
        </div>
        <div className="px-6 py-4 border-t flex justify-end gap-3" style={{ borderColor: colors.border }}>
          <button onClick={onClose} className="px-4 py-2 rounded-lg border text-sm font-medium transition-colors" style={{ borderColor: colors.border, color: colors.textSecondary }}>Cancelar</button>
          <PrimaryBtn onClick={handleSave}>{roleToEdit ? "Guardar Cambios" : "Crear Rol"}</PrimaryBtn>
        </div>
      </div>
    </div>
  );
}

export function RolesScreen() {
  const [roles, setRoles] = useState<IRole[]>([]);
  const [permisos, setPermisos] = useState<IPermiso[]>([]);
  const [frontendPaths, setFrontendPaths] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);

  const [expandedRole, setExpandedRole] = useState<number | null>(null);
  const [showCreate, setShowCreate] = useState(false);
  const [editingRole, setEditingRole] = useState<IRole | null>(null);

  const loadData = async () => {
    setLoading(true);
    try {
      const [rolesData, permisosData, pathsData] = await Promise.all([
        SecurityAdminService.getRoles(),
        SecurityAdminService.getPermisos(),
        SecurityAdminService.getFrontendPaths()
      ]);
      setRoles(rolesData);
      setPermisos(permisosData);
      setFrontendPaths(pathsData);
    } catch (error) {
      toast.error("Error cargando datos");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const existingNames = roles.map(r => r.name);

  const handleOpenCreate = () => {
    setEditingRole(null);
    setShowCreate(true);
  };

  const handleOpenEdit = (role: IRole) => {
    setEditingRole(role);
    setShowCreate(true);
  };

  const handleSaveRole = async (newRoleData: any) => {
    try {
      const permisoIds = newRoleData.permisos?.map((p: any) => p.id) || [];
      const frontendPathIds = newRoleData.frontendPaths?.map((p: any) => p.id) || [];
      
      const payload = {
        name: newRoleData.name,
        descripcion: newRoleData.descripcion,
        permisoIds: permisoIds,
        frontendPathIds: frontendPathIds
      };

      if (newRoleData.id) {
        await SecurityAdminService.updateRole(newRoleData.id, payload);
        toast.success("Rol actualizado correctamente");
      } else {
        await SecurityAdminService.createRole(payload);
        toast.success("Rol creado correctamente");
      }
      setShowCreate(false);
      loadData();
    } catch (error: any) {
      toast.error(error.message || "Error al guardar el rol");
    }
  };

  const handleToggleStatus = async (id: number) => {
    try {
      await SecurityAdminService.toggleRoleStatus(id);
      toast.success("Estado del rol actualizado correctamente");
      loadData();
    } catch (error: any) {
      toast.error(error.message || "Error al cambiar el estado del rol");
    }
  };

  return (
    <div>
      <PageHeader
        title="Roles del Sistema"
        actions={<PrimaryBtn onClick={handleOpenCreate}><Plus size={16} /> Nuevo Rol</PrimaryBtn>}
      />

      {loading ? (
        <Card><div className="p-8 text-center text-sm" style={{ color: colors.textSecondary }}>Cargando roles...</div></Card>
      ) : (
        <div className="bg-white rounded-xl border overflow-hidden shadow-sm" style={{ borderColor: colors.border }}>
          {roles.length === 0 ? (
            <div className="p-8 text-center text-sm" style={{ color: colors.textSecondary }}>No hay roles creados.</div>
          ) : (
            roles.map((role, i) => (
              <div key={role.id} style={{ borderBottom: i < roles.length - 1 ? `1px solid ${colors.border}` : "none" }}>
                <div
                  className="flex items-center justify-between px-6 py-4 cursor-pointer hover:bg-gray-50 transition-colors"
                  onClick={() => setExpandedRole(expandedRole === role.id ? null : role.id!)}
                >
                  <div className="flex items-center gap-4">
                    <div>
                      <div className="font-medium" style={{ color: colors.textPrimary }}>{role.name}</div>
                      <div className="text-xs mt-0.5" style={{ color: colors.textSecondary }}>{role.descripcion || "Sin descripción"}</div>
                    </div>
                  </div>
                  <div className="flex items-center gap-5">
                    <span className="text-sm" style={{ color: colors.textSecondary }}>{role.permisos?.length || 0} permisos</span>
                    <StatusBadge status={role.fechaHoraBaja ? "inactivo" : "activo"} />
                    <button className="p-1.5 rounded-lg hover:bg-gray-200 transition-colors" onClick={e => { e.stopPropagation(); handleOpenEdit(role); }}>
                      <Pencil size={14} style={{ color: colors.textSecondary }} />
                    </button>
                    <button className="p-1.5 rounded-lg hover:bg-gray-200 transition-colors text-xs font-semibold" onClick={e => { e.stopPropagation(); handleToggleStatus(role.id!); }}>
                      <span className={role.fechaHoraBaja ? "text-green-600" : "text-red-500"}>
                        {role.fechaHoraBaja ? "Activar" : "Baja"}
                      </span>
                    </button>
                    {expandedRole === role.id ? <ChevronUp size={16} style={{ color: colors.textSecondary }} /> : <ChevronDown size={16} style={{ color: colors.textSecondary }} />}
                  </div>
                </div>

                {expandedRole === role.id && (
                  <div className="px-6 pb-5 border-t pt-4" style={{ backgroundColor: "#fafafa", borderColor: colors.border }}>
                    <div className="text-xs font-semibold mb-3 uppercase tracking-wide" style={{ color: colors.textSecondary }}>
                      Permisos Asignados
                    </div>
                    {role.permisos && role.permisos.length > 0 ? (
                      <div className="flex flex-wrap gap-2">
                        {role.permisos.map(perm => (
                          <div key={perm.id} className="bg-white border rounded px-3 py-1.5 text-xs font-medium shadow-sm" style={{ borderColor: colors.border, color: colors.textPrimary }}>
                            {perm.modulo}
                          </div>
                        ))}
                      </div>
                    ) : (
                      <div className="text-sm italic" style={{ color: colors.textSecondary }}>Ningún permiso asignado.</div>
                    )}
                  </div>
                )}
              </div>
            ))
          )}
        </div>
      )}

      {showCreate && (
        <CreateRoleModal
          onClose={() => setShowCreate(false)}
          onSave={handleSaveRole}
          existingNames={existingNames}
          permisosDisponibles={permisos}
          frontendPathsDisponibles={frontendPaths}
          roleToEdit={editingRole}
        />
      )}
    </div>
  );
}
