import { useState, useEffect } from "react";
import { Plus, Pencil, Trash2 } from "lucide-react";
import { PageHeader, PrimaryBtn, Card, colors } from "../shared";
import { SecurityAdminService } from "../../services/SecurityAdminService";
import type { IEndpoint } from "../../types";
import { toast } from "sonner";

export function EndpointsScreen() {
  const [endpoints, setEndpoints] = useState<IEndpoint[]>([]);
  const [loading, setLoading] = useState(true);
  const [showModal, setShowModal] = useState(false);
  const [editingEndpoint, setEditingEndpoint] = useState<IEndpoint | null>(null);

  // Form state
  const [metodo, setMetodo] = useState("GET");
  const [path, setPath] = useState("");
  const [adminOnly, setAdminOnly] = useState(false);
  const [descripcion, setDescripcion] = useState("");

  const loadEndpoints = async () => {
    setLoading(true);
    try {
      const data = await SecurityAdminService.getEndpoints();
      setEndpoints(data);
    } catch (error) {
      toast.error("Error al cargar endpoints");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadEndpoints();
  }, []);

  const handleOpenModal = (endpoint?: IEndpoint) => {
    if (endpoint) {
      setEditingEndpoint(endpoint);
      setMetodo(endpoint.metodo);
      setPath(endpoint.path);
      setAdminOnly(endpoint.adminOnly);
      setDescripcion(endpoint.descripcion);
    } else {
      setEditingEndpoint(null);
      setMetodo("GET");
      setPath("");
      setAdminOnly(false);
      setDescripcion("");
    }
    setShowModal(true);
  };

  const handleSave = async () => {
    if (!path.trim()) {
      toast.error("El path es requerido");
      return;
    }

    try {
      const data: IEndpoint = {
        metodo,
        path: path.trim(),
        adminOnly,
        descripcion: descripcion.trim()
      };

      if (editingEndpoint && editingEndpoint.id) {
        await SecurityAdminService.updateEndpoint(editingEndpoint.id, data);
        toast.success("Endpoint actualizado");
      } else {
        await SecurityAdminService.createEndpoint(data);
        toast.success("Endpoint creado");
      }
      setShowModal(false);
      loadEndpoints();
    } catch (error: any) {
      toast.error(error.message || "Error al guardar el endpoint");
    }
  };

  const handleDelete = async (id: number) => {
    if (!confirm("¿Está seguro de eliminar este endpoint?")) return;
    try {
      await SecurityAdminService.deleteEndpoint(id);
      toast.success("Endpoint eliminado correctamente");
      loadEndpoints();
    } catch (error: any) {
      toast.error(error.message || "Error al eliminar el endpoint");
    }
  };

  return (
    <div>
      <PageHeader
        title="Gestión de Endpoints"
        actions={<PrimaryBtn onClick={() => handleOpenModal()}><Plus size={16} /> Nuevo Endpoint</PrimaryBtn>}
      />

      <Card>
        {loading ? (
          <div className="p-8 text-center text-sm" style={{ color: colors.textSecondary }}>Cargando endpoints...</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead>
                <tr style={{ borderBottom: `1px solid ${colors.border}`, color: colors.textSecondary }}>
                  <th className="pb-3 font-medium px-4">Método</th>
                  <th className="pb-3 font-medium px-4">Path</th>
                  <th className="pb-3 font-medium px-4">Admin Only</th>
                  <th className="pb-3 font-medium px-4">Descripción</th>
                  <th className="pb-3 font-medium px-4 text-right">Acciones</th>
                </tr>
              </thead>
              <tbody>
                {endpoints.length === 0 ? (
                  <tr>
                    <td colSpan={5} className="py-8 text-center" style={{ color: colors.textSecondary }}>No hay endpoints registrados.</td>
                  </tr>
                ) : (
                  endpoints.map((ep) => (
                    <tr key={ep.id} style={{ borderBottom: `1px solid ${colors.border}` }}>
                      <td className="py-3 px-4">
                        <span className="px-2 py-1 bg-gray-100 rounded text-xs font-semibold" style={{ color: colors.textPrimary }}>
                          {ep.metodo}
                        </span>
                      </td>
                      <td className="py-3 px-4 font-mono text-xs">{ep.path}</td>
                      <td className="py-3 px-4">
                        {ep.adminOnly ? (
                          <span className="text-xs text-red-600 bg-red-50 px-2 py-1 rounded">Sí</span>
                        ) : (
                          <span className="text-xs text-green-600 bg-green-50 px-2 py-1 rounded">No</span>
                        )}
                      </td>
                      <td className="py-3 px-4" style={{ color: colors.textSecondary }}>{ep.descripcion}</td>
                      <td className="py-3 px-4 flex justify-end gap-2">
                        <button onClick={() => handleOpenModal(ep)} className="p-1.5 rounded hover:bg-gray-100" style={{ color: colors.textSecondary }}>
                          <Pencil size={16} />
                        </button>
                        <button onClick={() => handleDelete(ep.id!)} className="p-1.5 rounded hover:bg-gray-100 text-red-500" title="Eliminar">
                          <Trash2 size={16} />
                        </button>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        )}
      </Card>

      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center">
          <div className="absolute inset-0 bg-black/50" onClick={() => setShowModal(false)} />
          <div className="relative bg-white rounded-xl shadow-2xl w-[480px] flex flex-col p-6 gap-4">
            <h3 className="font-semibold text-lg">{editingEndpoint ? "Editar Endpoint" : "Nuevo Endpoint"}</h3>
            
            <div className="flex flex-col gap-1">
              <label className="text-sm font-medium">Método</label>
              <select 
                value={metodo} 
                onChange={e => setMetodo(e.target.value)}
                className="w-full px-3 py-2 border rounded-lg outline-none text-sm"
              >
                <option value="GET">GET</option>
                <option value="POST">POST</option>
                <option value="PUT">PUT</option>
                <option value="DELETE">DELETE</option>
                <option value="PATCH">PATCH</option>
              </select>
            </div>

            <div className="flex flex-col gap-1">
              <label className="text-sm font-medium">Path</label>
              <input 
                value={path} 
                onChange={e => setPath(e.target.value)}
                placeholder="/api/recurso"
                className="w-full px-3 py-2 border rounded-lg outline-none text-sm font-mono"
              />
            </div>

            <div className="flex items-center gap-2 mt-2">
              <input 
                type="checkbox" 
                id="adminOnly"
                checked={adminOnly}
                onChange={e => setAdminOnly(e.target.checked)}
                className="rounded"
              />
              <label htmlFor="adminOnly" className="text-sm cursor-pointer">Solo Administradores (Admin Only)</label>
            </div>

            <div className="flex flex-col gap-1 mt-2">
              <label className="text-sm font-medium">Descripción</label>
              <textarea 
                value={descripcion} 
                onChange={e => setDescripcion(e.target.value)}
                rows={2}
                className="w-full px-3 py-2 border rounded-lg outline-none text-sm resize-none"
              />
            </div>

            <div className="flex justify-end gap-3 mt-4">
              <button onClick={() => setShowModal(false)} className="px-4 py-2 border rounded-lg text-sm font-medium">Cancelar</button>
              <PrimaryBtn onClick={handleSave}>Guardar</PrimaryBtn>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
