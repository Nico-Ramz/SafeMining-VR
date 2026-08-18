import { useState, useEffect } from "react";
import { Plus, Pencil } from "lucide-react";
import { PageHeader, PrimaryBtn, Card, colors } from "../shared";
import { SecurityAdminService } from "../../services/SecurityAdminService";
import type { IPermiso, IEndpoint } from "../../types";
import { toast } from "sonner";

export function PermissionsScreen() {
  const [permisos, setPermisos] = useState<IPermiso[]>([]);
  const [endpoints, setEndpoints] = useState<IEndpoint[]>([]);
  const [loading, setLoading] = useState(true);
  
  const [showModal, setShowModal] = useState(false);
  const [editingPermiso, setEditingPermiso] = useState<IPermiso | null>(null);

  // Form state
  const [modulo, setModulo] = useState("");
  const [selectedEndpoints, setSelectedEndpoints] = useState<number[]>([]);

  const loadData = async () => {
    setLoading(true);
    try {
      const [permData, epData] = await Promise.all([
        SecurityAdminService.getPermisos(),
        SecurityAdminService.getEndpoints()
      ]);
      setPermisos(permData);
      setEndpoints(epData);
    } catch (error) {
      toast.error("Error al cargar datos");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleOpenModal = (permiso?: IPermiso) => {
    if (permiso) {
      setEditingPermiso(permiso);
      setModulo(permiso.modulo);
      setSelectedEndpoints(permiso.endpoints?.map(e => e.id!) || []);
    } else {
      setEditingPermiso(null);
      setModulo("");
      setSelectedEndpoints([]);
    }
    setShowModal(true);
  };

  const toggleEndpoint = (epId: number) => {
    setSelectedEndpoints(prev => 
      prev.includes(epId) ? prev.filter(id => id !== epId) : [...prev, epId]
    );
  };

  const handleSave = async () => {
    if (!modulo.trim()) {
      toast.error("El módulo es requerido");
      return;
    }

    try {
      if (editingPermiso && editingPermiso.id) {
        await SecurityAdminService.updatePermiso(editingPermiso.id, {
          modulo: modulo.trim(),
          endpointIds: selectedEndpoints
        });
        toast.success("Permiso actualizado");
      } else {
        await SecurityAdminService.createPermiso({
          modulo: modulo.trim(),
          endpointIds: selectedEndpoints
        });
        toast.success("Permiso creado");
      }
      setShowModal(false);
      loadData();
    } catch (error: any) {
      toast.error(error.message || "Error al guardar el permiso");
    }
  };

  const handleToggleStatus = async (id: number) => {
    try {
      await SecurityAdminService.togglePermisoStatus(id);
      toast.success("Estado del permiso actualizado");
      loadData();
    } catch (error: any) {
      toast.error(error.message || "Error al cambiar el estado");
    }
  };

  return (
    <div>
      <PageHeader
        title="Gestión de Permisos"
        actions={<PrimaryBtn onClick={() => handleOpenModal()}><Plus size={16} /> Nuevo Permiso</PrimaryBtn>}
      />

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {loading ? (
          <div className="col-span-full p-8 text-center text-sm" style={{ color: colors.textSecondary }}>Cargando permisos...</div>
        ) : permisos.length === 0 ? (
          <div className="col-span-full p-8 text-center text-sm" style={{ color: colors.textSecondary }}>No hay permisos registrados.</div>
        ) : (
          permisos.map((permiso) => (
            <Card key={permiso.id}>
              <div className="flex items-start justify-between mb-3 border-b pb-3" style={{ borderColor: colors.border }}>
                <div>
                  <div className="flex items-center gap-2">
                    <h4 className="font-semibold text-lg" style={{ color: colors.textPrimary }}>{permiso.modulo}</h4>
                    {permiso.fechaBajaPermiso && (
                      <span className="text-[10px] bg-red-100 text-red-600 px-1.5 py-0.5 rounded">Inactivo</span>
                    )}
                  </div>
                  <p className="text-xs" style={{ color: colors.textSecondary }}>
                    {permiso.endpoints?.length || 0} endpoints asignados
                  </p>
                </div>
                <div className="flex items-center gap-1">
                  <button onClick={() => handleOpenModal(permiso)} className="p-1.5 rounded hover:bg-gray-100" style={{ color: colors.textSecondary }}>
                    <Pencil size={16} />
                  </button>
                  <button onClick={() => handleToggleStatus(permiso.id!)} className={`p-1.5 rounded hover:bg-gray-100 ${permiso.fechaBajaPermiso ? "text-green-600" : "text-red-500"}`} title={permiso.fechaBajaPermiso ? "Activar" : "Desactivar"}>
                    <span className="text-xs font-semibold">{permiso.fechaBajaPermiso ? "Activar" : "Baja"}</span>
                  </button>
                </div>
              </div>
              <div className="space-y-2 max-h-[150px] overflow-y-auto pr-2">
                {permiso.endpoints && permiso.endpoints.length > 0 ? (
                  permiso.endpoints.map(ep => (
                    <div key={ep.id} className="flex items-center gap-2 text-xs">
                      <span className="font-mono bg-gray-100 px-1.5 py-0.5 rounded text-[10px] font-bold">{ep.metodo}</span>
                      <span className="truncate flex-1" title={ep.path}>{ep.path}</span>
                    </div>
                  ))
                ) : (
                  <div className="text-xs italic" style={{ color: colors.textSecondary }}>Sin endpoints</div>
                )}
              </div>
            </Card>
          ))
        )}
      </div>

      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center">
          <div className="absolute inset-0 bg-black/50" onClick={() => setShowModal(false)} />
          <div className="relative bg-white rounded-xl shadow-2xl w-[600px] max-h-[85vh] flex flex-col">
            <div className="p-6 border-b" style={{ borderColor: colors.border }}>
              <h3 className="font-semibold text-lg">{editingPermiso ? "Editar Permiso" : "Nuevo Permiso"}</h3>
            </div>
            
            <div className="p-6 flex-1 overflow-y-auto flex flex-col gap-5">
              <div className="flex flex-col gap-1">
                <label className="text-sm font-medium">Nombre del Módulo (Agrupador)</label>
                <input 
                  value={modulo} 
                  onChange={e => setModulo(e.target.value)}
                  placeholder="Ej. Usuarios, Reportes, etc."
                  className="w-full px-3 py-2 border rounded-lg outline-none text-sm"
                />
              </div>

              <div>
                <label className="text-sm font-medium block mb-2">Asignar Endpoints</label>
                <div className="border rounded-lg p-1 max-h-[300px] overflow-y-auto" style={{ borderColor: colors.border }}>
                  {endpoints.length === 0 ? (
                    <div className="p-4 text-center text-sm" style={{ color: colors.textSecondary }}>No hay endpoints disponibles.</div>
                  ) : (
                    endpoints.map(ep => (
                      <label key={ep.id} className="flex items-start gap-3 p-2 hover:bg-gray-50 rounded cursor-pointer border-b last:border-0" style={{ borderColor: colors.border }}>
                        <input 
                          type="checkbox" 
                          className="mt-1 rounded"
                          checked={selectedEndpoints.includes(ep.id!)}
                          onChange={() => toggleEndpoint(ep.id!)}
                        />
                        <div className="flex-1 min-w-0">
                          <div className="flex items-center gap-2">
                            <span className="font-mono bg-gray-100 px-1.5 py-0.5 rounded text-[10px] font-bold">{ep.metodo}</span>
                            <span className="font-mono text-sm truncate">{ep.path}</span>
                            {ep.adminOnly && <span className="text-[10px] bg-red-100 text-red-700 px-1.5 py-0.5 rounded">Admin</span>}
                          </div>
                          <div className="text-xs mt-0.5" style={{ color: colors.textSecondary }}>{ep.descripcion}</div>
                        </div>
                      </label>
                    ))
                  )}
                </div>
              </div>
            </div>

            <div className="p-6 border-t flex justify-end gap-3" style={{ borderColor: colors.border }}>
              <button onClick={() => setShowModal(false)} className="px-4 py-2 border rounded-lg text-sm font-medium">Cancelar</button>
              <PrimaryBtn onClick={handleSave}>Guardar Permiso</PrimaryBtn>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
