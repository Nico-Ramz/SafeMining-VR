import { useState, useEffect } from "react";
import { Plus, ChevronDown, ChevronUp, Pencil, X, Search } from "lucide-react";
import { PageHeader, PrimaryBtn, StatusBadge, colors, Card } from "../shared";
import { SecurityAdminService } from "../../services/SecurityAdminService";
import { CompanyService } from "../../services/CompanyService";
import type { IRole, IPermiso } from "../../types";
import { notify } from "../../shared/utils/notification";

function CreateRoleModal({
  onClose,
  onSave,
  existingNames,
  permisosDisponibles,
  roleToEdit,
  companyName
}: {
  onClose: () => void;
  onSave: (role: any) => void;
  existingNames: string[];
  permisosDisponibles: IPermiso[];
  roleToEdit?: IRole | null;
  companyName?: string;
}) {
  const [name, setName] = useState(roleToEdit?.name || "");
  const [desc, setDesc] = useState(roleToEdit?.descripcion || "");
  const [selectedPermisoIds, setSelectedPermisoIds] = useState<number[]>(
    roleToEdit?.permisos?.map(p => p.id!) || []
  );
  const [permisoSearch, setPermisoSearch] = useState("");
  const [error, setError] = useState("");

  const togglePermiso = (pId: number) => {
    setSelectedPermisoIds(prev => prev.includes(pId) ? prev.filter(id => id !== pId) : [...prev, pId]);
  };

  const filteredPermisos = permisosDisponibles.filter(p => {
    const term = permisoSearch.toLowerCase().trim();
    if (!term) return true;
    return (
      p.modulo.toLowerCase().includes(term) ||
      p.endpoints?.some(ep => ep.path.toLowerCase().includes(term) || ep.metodo.toLowerCase().includes(term))
    );
  });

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

    if (selectedPermisoIds.length === 0) {
      setError("Debe seleccionar al menos un permiso antes de guardar.");
      return;
    }

    const permisosAsignados = permisosDisponibles.filter(p => selectedPermisoIds.includes(p.id!));

    onSave({
      id: roleToEdit?.id,
      name: name.trim(),
      descripcion: desc,
      adminOnly: false,
      permisos: permisosAsignados
    });
  };

  const modalTitle = roleToEdit
    ? (companyName ? `Editar Rol ${companyName}` : "Editar Rol")
    : (companyName ? `Nuevo Rol ${companyName}` : "Nuevo Rol");

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center">
      <div className="absolute inset-0 bg-black/50" onClick={onClose} />
      <div className="relative bg-white rounded-xl shadow-2xl w-[640px] flex flex-col max-h-[85vh]">
        <div className="flex items-center justify-between px-6 py-5 border-b" style={{ borderColor: colors.border }}>
          <h3 className="font-semibold" style={{ color: colors.textPrimary }}>
            {modalTitle}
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
            <input
              value={name}
              onChange={e => { setName(e.target.value); setError(""); }}
              placeholder="ej. Auditor Externo"
              className="w-full px-3 py-2.5 rounded-lg border text-sm outline-none"
              style={{ borderColor: colors.border }}
            />
          </div>

          <div>
            <label className="text-sm font-medium block mb-1" style={{ color: colors.textPrimary }}>Descripción</label>
            <textarea
              value={desc}
              onChange={(e) => setDesc(e.target.value)}
              rows={2}
              className="w-full px-3 py-2 border rounded-lg text-sm outline-none resize-none"
              style={{ borderColor: colors.border }}
              placeholder="Describe el propósito del rol"
            />
          </div>

          <div>
            <div className="flex items-center justify-between mb-3 gap-3 flex-wrap">
              <div className="text-sm font-medium" style={{ color: colors.textPrimary }}>
                Permisos del Rol ({selectedPermisoIds.length} seleccionados)
              </div>
              <div className="relative flex-1 max-w-[220px]">
                <Search size={14} className="absolute left-2.5 top-1/2 -translate-y-1/2 text-gray-400" />
                <input
                  type="text"
                  placeholder="Buscar permiso o endpoint..."
                  value={permisoSearch}
                  onChange={(e) => setPermisoSearch(e.target.value)}
                  className="w-full pl-8 pr-2.5 py-1 text-xs border rounded-lg outline-none"
                  style={{ borderColor: colors.border }}
                />
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 max-h-[260px] overflow-y-auto p-1 border rounded-lg" style={{ borderColor: colors.border }}>
              {filteredPermisos.map((perm) => (
                <label key={perm.id} className="flex items-start gap-2 cursor-pointer p-2.5 border rounded-lg hover:bg-gray-50 transition-colors" style={{ borderColor: colors.border }}>
                  <input
                    type="checkbox"
                    checked={selectedPermisoIds.includes(perm.id!)}
                    onChange={() => { togglePermiso(perm.id!); setError(""); }}
                    style={{ accentColor: colors.primary }}
                    className="mt-1 rounded"
                  />
                  <div className="min-w-0 flex-1">
                    <span className="text-sm font-medium block truncate" style={{ color: colors.textPrimary }}>
                      {perm.modulo}
                    </span>
                    <span className="text-[11px] block mt-0.5" style={{ color: colors.textSecondary }}>
                      {perm.endpoints?.length || 0} endpoints asignados
                    </span>
                  </div>
                </label>
              ))}
              {filteredPermisos.length === 0 && (
                <div className="col-span-full text-sm italic p-4 text-center" style={{ color: colors.textSecondary }}>
                  {permisoSearch ? "No se encontraron permisos que coincidan." : "No hay permisos disponibles."}
                </div>
              )}
            </div>
          </div>
        </div>
        <div className="px-6 py-4 border-t flex justify-end gap-3" style={{ borderColor: colors.border }}>
          <button onClick={onClose} className="px-4 py-2 rounded-lg border text-sm font-medium transition-colors hover:bg-gray-50" style={{ borderColor: colors.border, color: colors.textSecondary }}>Cancelar</button>
          <PrimaryBtn onClick={handleSave}>{roleToEdit ? "Guardar Cambios" : "Crear Rol"}</PrimaryBtn>
        </div>
      </div>
    </div>
  );
}

export function RolesScreen() {
  const [roles, setRoles] = useState<IRole[]>([]);
  const [permisos, setPermisos] = useState<IPermiso[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState("");
  const [companyName, setCompanyName] = useState<string>("");

  const [expandedRole, setExpandedRole] = useState<number | null>(null);
  const [showCreate, setShowCreate] = useState(false);
  const [editingRole, setEditingRole] = useState<IRole | null>(null);

  const loadData = async () => {
    setLoading(true);
    try {
      const [rolesData, permisosData] = await Promise.all([
        SecurityAdminService.getRoles(),
        SecurityAdminService.getPermisos()
      ]);
      setRoles(rolesData);
      setPermisos(permisosData);
    } catch (error: any) {
      notify.error(error, "Error cargando datos");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
    CompanyService.getMyCompany()
      .then((comp) => {
        if (comp?.razonSocialEmpresa) {
          setCompanyName(comp.razonSocialEmpresa);
        } else if (comp?.nombreComercial) {
          setCompanyName(comp.nombreComercial);
        }
      })
      .catch(() => {
        setCompanyName("");
      });
  }, []);

  const existingNames = roles.map(r => r.name);

  const filteredRoles = roles.filter(r => {
    const term = search.toLowerCase().trim();
    if (!term) return true;
    return (
      r.name.toLowerCase().includes(term) ||
      (r.descripcion && r.descripcion.toLowerCase().includes(term))
    );
  });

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

      const payload = {
        name: newRoleData.name,
        descripcion: newRoleData.descripcion,
        adminOnly: false,
        permisoIds: permisoIds
      };

      if (newRoleData.id) {
        await SecurityAdminService.updateRole(newRoleData.id, payload);
        notify.success("Rol actualizado correctamente");
      } else {
        await SecurityAdminService.createRole(payload);
        notify.success("Rol creado correctamente");
      }
      setShowCreate(false);
      loadData();
    } catch (error: any) {
      notify.error(error, "Error al guardar el rol");
    }
  };

  const handleToggleStatus = async (id: number) => {
    try {
      await SecurityAdminService.toggleRoleStatus(id);
      notify.success("Estado del rol actualizado correctamente");
      loadData();
    } catch (error: any) {
      notify.error(error, "Error al cambiar el estado del rol");
    }
  };

  return (
    <div>
      <PageHeader
        title={companyName ? `Roles (${companyName})` : "Roles del Sistema"}
        actions={<PrimaryBtn onClick={handleOpenCreate}><Plus size={16} /> Nuevo Rol</PrimaryBtn>}
      />

      <Card className="mb-4">
        <div className="flex items-center justify-between gap-4 flex-wrap">
          <div className="relative flex-1 max-w-md">
            <Search size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" />
            <input
              type="text"
              placeholder="Buscar roles por nombre o descripción..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              className="w-full pl-9 pr-3 py-2 text-sm border rounded-lg outline-none"
              style={{ borderColor: colors.border }}
            />
          </div>
          <span className="text-xs font-medium" style={{ color: colors.textSecondary }}>
            {filteredRoles.length} de {roles.length} roles
          </span>
        </div>
      </Card>

      {loading ? (
        <Card><div className="p-8 text-center text-sm" style={{ color: colors.textSecondary }}>Cargando roles...</div></Card>
      ) : (
        <div className="bg-white rounded-xl border overflow-hidden shadow-sm" style={{ borderColor: colors.border }}>
          {filteredRoles.length === 0 ? (
            <div className="p-8 text-center text-sm" style={{ color: colors.textSecondary }}>
              {search ? "No se encontraron roles que coincidan con la búsqueda." : "No hay roles creados."}
            </div>
          ) : (
            filteredRoles.map((role, i) => (
              <div key={role.id} style={{ borderBottom: i < filteredRoles.length - 1 ? `1px solid ${colors.border}` : "none" }}>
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
                  <div className="flex items-center gap-4">
                    <span className="text-xs" style={{ color: colors.textSecondary }}>
                      {role.permisos?.length || 0} permisos
                    </span>
                    <button
                      onClick={(e) => { e.stopPropagation(); handleToggleStatus(role.id!); }}
                      title="Cambiar estado"
                    >
                      <StatusBadge status={role.fechaHoraBaja ? "inactive" : "active"} />
                    </button>
                    <button
                      onClick={(e) => { e.stopPropagation(); handleOpenEdit(role); }}
                      className="p-1 rounded hover:bg-gray-200 text-gray-500"
                      title="Editar rol"
                    >
                      <Pencil size={15} />
                    </button>
                    {expandedRole === role.id ? <ChevronUp size={16} /> : <ChevronDown size={16} />}
                  </div>
                </div>

                {expandedRole === role.id && (
                  <div className="px-6 py-4 bg-gray-50 border-t" style={{ borderColor: colors.border }}>
                    <div className="text-xs font-semibold uppercase tracking-wider mb-2" style={{ color: colors.textSecondary }}>
                      Permisos y Endpoints Autorizados
                    </div>
                    {(!role.permisos || role.permisos.length === 0) ? (
                      <div className="text-sm italic" style={{ color: colors.textSecondary }}>No tiene permisos asignados.</div>
                    ) : (
                      <div className="space-y-3">
                        {role.permisos.map((perm) => (
                          <div key={perm.id} className="bg-white p-3 rounded-lg border text-sm" style={{ borderColor: colors.border }}>
                            <div className="font-medium text-blue-600 mb-1">{perm.modulo}</div>
                            {(!perm.endpoints || perm.endpoints.length === 0) ? (
                              <div className="text-xs" style={{ color: colors.textSecondary }}>Sin endpoints específicos</div>
                            ) : (
                              <div className="flex flex-wrap gap-1 mt-1">
                                {perm.endpoints.map(ep => (
                                  <span key={ep.id} className="inline-flex items-center gap-1 font-mono text-[10px] bg-gray-100 px-1.5 py-0.5 rounded text-gray-700">
                                    <span className="font-bold">{ep.metodo}</span> {ep.path}
                                  </span>
                                ))}
                              </div>
                            )}
                          </div>
                        ))}
                      </div>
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
          roleToEdit={editingRole}
          companyName={companyName}
        />
      )}
    </div>
  );
}
