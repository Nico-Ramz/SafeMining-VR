import { useState, useEffect } from "react";
import { Plus, Pencil, Trash2, Search } from "lucide-react";
import { PageHeader, PrimaryBtn, Card, colors } from "../shared";
import { SecurityAdminService } from "../../services/SecurityAdminService";
import type { IEndpoint } from "../../types";
import { notify } from "../../shared/utils/notification";

export function EndpointsScreen() {
  const [endpoints, setEndpoints] = useState<IEndpoint[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState("");
  const [showModal, setShowModal] = useState(false);
  const [editingEndpoint, setEditingEndpoint] = useState<IEndpoint | null>(null);

  const filteredEndpoints = endpoints.filter(ep => {
    const term = search.toLowerCase().trim();
    if (!term) return true;
    return (
      ep.path.toLowerCase().includes(term) ||
      ep.metodo.toLowerCase().includes(term) ||
      (ep.descripcion && ep.descripcion.toLowerCase().includes(term))
    );
  });

  const [metodo, setMetodo] = useState("GET");
  const [path, setPath] = useState("");
  const [descripcion, setDescripcion] = useState("");

  const loadEndpoints = async () => {
    setLoading(true);
    try {
      const data = await SecurityAdminService.getEndpoints();
      setEndpoints(data);
    } catch (error: any) {
      notify.error(error, "Error al cargar endpoints");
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
      setDescripcion(endpoint.descripcion);
    } else {
      setEditingEndpoint(null);
      setMetodo("GET");
      setPath("");
      setDescripcion("");
    }
    setShowModal(true);
  };

  const handleSave = async () => {
    if (!path.trim()) {
      notify.error("El path es requerido");
      return;
    }

    try {
      const data: IEndpoint = {
        metodo,
        path: path.trim(),
        descripcion: descripcion.trim()
      };

      if (editingEndpoint && editingEndpoint.id) {
        await SecurityAdminService.updateEndpoint(editingEndpoint.id, data);
        notify.success("Endpoint actualizado");
      } else {
        await SecurityAdminService.createEndpoint(data);
        notify.success("Endpoint creado");
      }
      setShowModal(false);
      loadEndpoints();
    } catch (error: any) {
      notify.error(error, "Error al guardar el endpoint");
    }
  };

  const handleDelete = async (id: number) => {
    if (!confirm("¿Está seguro de eliminar este endpoint?")) return;
    try {
      await SecurityAdminService.deleteEndpoint(id);
      notify.success("Endpoint eliminado correctamente");
      loadEndpoints();
    } catch (error: any) {
      notify.error(error, "Error al eliminar el endpoint");
    }
  };

  return (
    <div>
      <PageHeader
        title="Gestión de Endpoints"
        actions={<PrimaryBtn onClick={() => handleOpenModal()}><Plus size={16} /> Nuevo Endpoint</PrimaryBtn>}
      />

      <Card>
        <div className="mb-4 flex items-center justify-between gap-4 flex-wrap">
          <div className="relative flex-1 max-w-md">
            <Search size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" />
            <input
              type="text"
              placeholder="Buscar endpoints por path, método o descripción..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              className="w-full pl-9 pr-3 py-2 text-sm border rounded-lg outline-none"
              style={{ borderColor: colors.border }}
            />
          </div>
          <span className="text-xs font-medium" style={{ color: colors.textSecondary }}>
            {filteredEndpoints.length} de {endpoints.length} endpoints
          </span>
        </div>

        {loading ? (
          <div className="p-8 text-center text-sm" style={{ color: colors.textSecondary }}>Cargando endpoints...</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead>
                <tr style={{ borderBottom: `1px solid ${colors.border}`, color: colors.textSecondary }}>
                  <th className="pb-3 font-medium px-4">Método</th>
                  <th className="pb-3 font-medium px-4">Path</th>
                  <th className="pb-3 font-medium px-4">Descripción</th>
                  <th className="pb-3 font-medium px-4 text-right">Acciones</th>
                </tr>
              </thead>
              <tbody>
                {filteredEndpoints.length === 0 ? (
                  <tr>
                    <td colSpan={4} className="py-8 text-center" style={{ color: colors.textSecondary }}>
                      {search ? "No se encontraron endpoints con el criterio de búsqueda." : "No hay endpoints registrados."}
                    </td>
                  </tr>
                ) : (
                  filteredEndpoints.map((ep) => (
                    <tr key={ep.id} style={{ borderBottom: `1px solid ${colors.border}` }}>
                      <td className="py-3 px-4">
                        <span className="px-2 py-1 bg-gray-100 rounded text-xs font-semibold" style={{ color: colors.textPrimary }}>
                          {ep.metodo}
                        </span>
                      </td>
                      <td className="py-3 px-4 font-mono text-xs">{ep.path}</td>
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
