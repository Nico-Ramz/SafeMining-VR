import { useState, useEffect } from "react";
import { Plus, Pencil, Search } from "lucide-react";
import { PageHeader, PrimaryBtn, colors, Card } from "../shared";
import { SecurityAdminService } from "../../services/SecurityAdminService";
import type { IPermiso, IEndpoint } from "../../types";
import { notify } from "../../shared/utils/notification";

export function PermissionsScreen() {
  const [permisos, setPermisos] = useState<IPermiso[]>([]);
  const [endpoints, setEndpoints] = useState<IEndpoint[]>([]);
  const [loading, setLoading] = useState(true);
  
  const [showModal, setShowModal] = useState(false);
  const [editingPermiso, setEditingPermiso] = useState<IPermiso | null>(null);

  // Form state
  const [modulo, setModulo] = useState("");
  const [adminOnly, setAdminOnly] = useState(false);
  const [selectedEndpoints, setSelectedEndpoints] = useState<number[]>([]);
  const [selectedPaths, setSelectedPaths] = useState<number[]>([]);
  const [endpointSearch, setEndpointSearch] = useState("");
  const [pathSearch, setPathSearch] = useState("");

  const [frontendPaths, setFrontendPaths] = useState<any[]>([]);

  const filteredEndpoints = endpoints.filter(ep => {
    const term = endpointSearch.toLowerCase().trim();
    if (!term) return true;
    return (
      ep.path.toLowerCase().includes(term) ||
      ep.metodo.toLowerCase().includes(term) ||
      (ep.descripcion && ep.descripcion.toLowerCase().includes(term))
    );
  });

  const filteredPaths = frontendPaths.filter(p => {
    const term = pathSearch.toLowerCase().trim();
    if (!term) return true;
    return (
      p.label.toLowerCase().includes(term) ||
      p.url.toLowerCase().includes(term)
    );
  });

  const loadData = async () => {
    setLoading(true);
    try {
      const [permData, epData, pathData] = await Promise.all([
        SecurityAdminService.getPermisos(),
        SecurityAdminService.getEndpoints(),
        SecurityAdminService.getFrontendPaths()
      ]);
      setPermisos(permData);
      setEndpoints(epData);
      setFrontendPaths(pathData);
    } catch (error: any) {
      notify.error(error, "Error al cargar datos");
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
      setAdminOnly(permiso.adminOnly || false);
      setSelectedEndpoints(permiso.endpoints?.map(e => e.id!) || []);
      setSelectedPaths(permiso.frontendPaths?.map(p => p.id!) || []);
    } else {
      setEditingPermiso(null);
      setModulo("");
      setAdminOnly(false);
      setSelectedEndpoints([]);
      setSelectedPaths([]);
    }
    setEndpointSearch("");
    setPathSearch("");
    setShowModal(true);
  };

  const toggleEndpoint = (epId: number) => {
    setSelectedEndpoints(prev => 
      prev.includes(epId) ? prev.filter(id => id !== epId) : [...prev, epId]
    );
  };

  const togglePath = (pathId: number) => {
    setSelectedPaths(prev => 
      prev.includes(pathId) ? prev.filter(id => id !== pathId) : [...prev, pathId]
    );
  };

  const handleSave = async () => {
    if (!modulo.trim()) {
      notify.error("El módulo es requerido");
      return;
    }

    try {
      if (editingPermiso && editingPermiso.id) {
        await SecurityAdminService.updatePermiso(editingPermiso.id, {
          modulo: modulo.trim(),
          endpointIds: selectedEndpoints,
          frontendPathIds: selectedPaths,
          adminOnly: adminOnly
        });
        notify.success("Permiso actualizado");
      } else {
        await SecurityAdminService.createPermiso({
          modulo: modulo.trim(),
          endpointIds: selectedEndpoints,
          frontendPathIds: selectedPaths,
          adminOnly: adminOnly
        });
        notify.success("Permiso creado");
      }
      setShowModal(false);
      loadData();
    } catch (error: any) {
      notify.error(error, "Error al guardar el permiso");
    }
  };

  const handleToggleStatus = async (id: number) => {
    try {
      await SecurityAdminService.togglePermisoStatus(id);
      notify.success("Estado del permiso actualizado");
      loadData();
    } catch (error: any) {
      notify.error(error, "Error al cambiar el estado");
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
              <div className="flex items-start justify-between mb-3 border-b pb-3 gap-2" style={{ borderColor: colors.border }}>
                <div className="flex-1 min-w-0">
                  <div className="flex flex-wrap items-center gap-2">
                    <h4 className="font-semibold text-lg break-all" style={{ color: colors.textPrimary }}>
                      {permiso.modulo}
                    </h4>
                    {permiso.fechaBajaPermiso && (
                      <span className="text-[10px] bg-red-100 text-red-600 px-1.5 py-0.5 rounded flex-shrink-0">Inactivo</span>
                    )}
                  </div>
                  <p className="text-xs mt-1" style={{ color: colors.textSecondary }}>
                    <span className="font-semibold">{permiso.endpoints?.length || 0}</span> endpoints | <span className="font-semibold">{permiso.frontendPaths?.length || 0}</span> rutas UI
                  </p>
                </div>
                <div className="flex items-center gap-1 flex-shrink-0">
                  <button onClick={() => handleOpenModal(permiso)} className="p-1.5 rounded hover:bg-gray-100" style={{ color: colors.textSecondary }}>
                    <Pencil size={16} />
                  </button>
                  <button onClick={() => handleToggleStatus(permiso.id!)} className={`p-1.5 rounded hover:bg-gray-100 ${permiso.fechaBajaPermiso ? "text-green-600" : "text-red-500"}`} title={permiso.fechaBajaPermiso ? "Activar" : "Desactivar"}>
                    <span className="text-xs font-semibold">{permiso.fechaBajaPermiso ? "Activar" : "Baja"}</span>
                  </button>
                </div>
              </div>

              <div className="flex flex-col gap-3">
                {/* Endpoints */}
                <div>
                  <div className="text-[10px] font-bold text-gray-400 uppercase tracking-wider mb-1">Endpoints Backend</div>
                  <div className="space-y-1.5 max-h-[100px] overflow-y-auto pr-1">
                    {permiso.endpoints && permiso.endpoints.length > 0 ? (
                      permiso.endpoints.map(ep => (
                        <div key={ep.id} className="flex items-center gap-2 text-xs">
                          <span className="font-mono bg-gray-100 px-1.5 py-0.5 rounded text-[10px] font-bold">{ep.metodo}</span>
                          <span className="truncate flex-1 text-gray-600" title={ep.path}>{ep.path}</span>
                        </div>
                      ))
                    ) : (
                      <div className="text-xs italic" style={{ color: colors.textSecondary }}>Ninguno</div>
                    )}
                  </div>
                </div>

                {/* Rutas UI */}
                <div>
                  <div className="text-[10px] font-bold text-gray-400 uppercase tracking-wider mb-1">Rutas UI (Sidebar)</div>
                  <div className="space-y-1.5 max-h-[80px] overflow-y-auto pr-1">
                    {permiso.frontendPaths && permiso.frontendPaths.length > 0 ? (
                      permiso.frontendPaths.map(path => (
                        <div key={path.id} className="flex items-center gap-2 text-xs">
                          <span className="truncate font-medium text-gray-700" title={path.label}>{path.label}</span>
                          <span className="truncate text-[10px] text-blue-500 font-mono">{path.url}</span>
                        </div>
                      ))
                    ) : (
                      <div className="text-xs italic" style={{ color: colors.textSecondary }}>Ninguna</div>
                    )}
                  </div>
                </div>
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

              <div className="flex items-center gap-2">
                <input 
                  type="checkbox" 
                  id="adminOnlyPermiso" 
                  checked={adminOnly} 
                  onChange={(e) => setAdminOnly(e.target.checked)} 
                  className="rounded"
                  style={{ accentColor: colors.primary }}
                />
                <label htmlFor="adminOnlyPermiso" className="text-sm font-medium" style={{ color: colors.textPrimary }}>
                  Permiso exclusivo para Administradores
                </label>
              </div>

              <div>
                <div className="flex items-center justify-between mb-2 gap-3 flex-wrap">
                  <label className="text-sm font-medium">
                    Asignar Endpoints {selectedEndpoints.length > 0 && `(${selectedEndpoints.length} seleccionados)`}
                  </label>
                  <div className="relative flex-1 max-w-[240px]">
                    <Search size={14} className="absolute left-2.5 top-1/2 -translate-y-1/2 text-gray-400" />
                    <input
                      type="text"
                      placeholder="Buscar por path, método..."
                      value={endpointSearch}
                      onChange={(e) => setEndpointSearch(e.target.value)}
                      className="w-full pl-8 pr-2.5 py-1 text-xs border rounded-lg outline-none"
                      style={{ borderColor: colors.border }}
                    />
                  </div>
                </div>
                <div className="border rounded-lg p-1 max-h-[260px] overflow-y-auto" style={{ borderColor: colors.border }}>
                  {filteredEndpoints.length === 0 ? (
                    <div className="p-4 text-center text-sm" style={{ color: colors.textSecondary }}>
                      {endpointSearch ? "No se encontraron endpoints con esa búsqueda." : "No hay endpoints disponibles."}
                    </div>
                  ) : (
                    filteredEndpoints.map(ep => (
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
                          </div>
                          <div className="text-xs mt-0.5" style={{ color: colors.textSecondary }}>{ep.descripcion}</div>
                        </div>
                      </label>
                    ))
                  )}
                </div>
              </div>

              <div>
                <div className="flex items-center justify-between mb-2 mt-2 gap-3 flex-wrap">
                  <label className="text-sm font-medium">
                    Asignar Rutas UI (Menú) {selectedPaths.length > 0 && `(${selectedPaths.length} seleccionadas)`}
                  </label>
                  <div className="relative flex-1 max-w-[240px]">
                    <Search size={14} className="absolute left-2.5 top-1/2 -translate-y-1/2 text-gray-400" />
                    <input
                      type="text"
                      placeholder="Buscar por nombre o URL..."
                      value={pathSearch}
                      onChange={(e) => setPathSearch(e.target.value)}
                      className="w-full pl-8 pr-2.5 py-1 text-xs border rounded-lg outline-none"
                      style={{ borderColor: colors.border }}
                    />
                  </div>
                </div>
                <div className="border rounded-lg p-1 max-h-[180px] overflow-y-auto" style={{ borderColor: colors.border }}>
                  {filteredPaths.length === 0 ? (
                    <div className="p-4 text-center text-sm" style={{ color: colors.textSecondary }}>
                      {pathSearch ? "No se encontraron rutas con esa búsqueda." : "No hay rutas visuales disponibles."}
                    </div>
                  ) : (
                    filteredPaths.map(path => (
                      <label key={path.id} className="flex items-center gap-3 p-2 hover:bg-gray-50 rounded cursor-pointer border-b last:border-0" style={{ borderColor: colors.border }}>
                        <input 
                          type="checkbox" 
                          className="rounded"
                          checked={selectedPaths.includes(path.id!)}
                          onChange={() => togglePath(path.id!)}
                        />
                        <div className="flex-1 min-w-0 flex items-center gap-2">
                          <span className="font-medium text-sm text-gray-800">{path.label}</span>
                          <span className="font-mono text-xs text-blue-600 truncate">{path.url}</span>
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
