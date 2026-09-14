import { useMemo, useState, useEffect } from "react";
import { Download, Eye, Search, SlidersHorizontal } from "lucide-react";
import { useAuth } from "../../contexts/AuthContext";
import { Card, PageHeader } from "../shared";
import { AuditoriaService, AuditRecordDto } from "../../services/AuditoriaService";
import { AuditDetailModal } from "../shared/AuditDetailModal";

const all = "Todos";
const eventTypes = [all, "ALTA", "MODIFICACION", "BAJA_LOGICA", "ASIGNACION", "REVOCACION", "CLONACION", "VERSIONADO", "BLOQUEO", "DESBLOQUEO", "CIERRE"];

const formatDate = (value: string) => new Intl.DateTimeFormat("es-CL", { dateStyle: "medium", timeStyle: "short" }).format(new Date(value));

export function CompanyAuditTrail() {
  const [records, setRecords] = useState<AuditRecordDto[]>([]);
  const [loading, setLoading] = useState(true);

  const [details, setDetails] = useState<Record<string, { attribute: string; previousValue: string; newValue: string } | null>>({});
  const [loadingDetails, setLoadingDetails] = useState<Record<string, boolean>>({});
  const [selectedRecordId, setSelectedRecordId] = useState<string | null>(null);

  const viewDetail = (id: string, eventType: string) => {
    if (eventType !== "MODIFICACION") return;
    if (details[id]) {
      setSelectedRecordId(id);
      return;
    }
    
    setLoadingDetails(prev => ({ ...prev, [id]: true }));
    AuditoriaService.getDetalle(id).then(data => {
      setDetails(prev => ({ ...prev, [id]: data || { attribute: "Sin cambios detectables", previousValue: "-", newValue: "-" } }));
      setSelectedRecordId(id);
    }).catch(() => {
      setDetails(prev => ({ ...prev, [id]: { attribute: "Error", previousValue: "-", newValue: "-" } }));
      setSelectedRecordId(id);
    }).finally(() => {
      setLoadingDetails(prev => ({ ...prev, [id]: false }));
    });
  };

  const { user } = useAuth();
  const isCompanyAdmin = user?.role === "company";
  const companyScope = user?.company ?? "Minera Andina S.A.";
  const [eventType, setEventType] = useState(all);
  const [entityType, setEntityType] = useState(all);
  const [company, setCompany] = useState(isCompanyAdmin ? companyScope : all);
  const [responsible, setResponsible] = useState("");
  const [from, setFrom] = useState("");
  const [to, setTo] = useState("");
  const [query, setQuery] = useState("");

  useEffect(() => {
    setLoading(true);
    AuditoriaService.getHistorial(from, to, eventType, entityType, responsible)
      .then((data) => {
        setRecords(data);
        setLoading(false);
      })
      .catch((err) => {
        console.error("Error loading audit records:", err);
        setLoading(false);
      });
  }, [from, to, eventType, entityType, responsible]);

  const uniqueEntityTypes = useMemo(() => {
    const set = new Set(records.map(r => r.entityType));
    return [all, ...Array.from(set).sort()];
  }, [records]);

  const visibleRecords = useMemo(() => records.filter((record) => {
    if (eventType !== all && record.eventType !== eventType) return false;
    if (entityType !== all && record.entityType !== entityType) return false;
    if (!isCompanyAdmin && company !== all && record.company !== company) return false;
    if (responsible && !record.responsible.toLowerCase().includes(responsible.toLowerCase())) return false;
    const haystack = `${record.id} ${record.entityName} ${record.detail}`.toLowerCase();
    return !query || haystack.includes(query.toLowerCase());
  }), [records, company, entityType, eventType, isCompanyAdmin, query, responsible]);

  const exportCsv = () => {
    const header = ["ID", "Fecha", "Tipo", "Entidad", "Nombre", "Empresa", "Responsable", "Detalle"];
    const rows = visibleRecords.map((r) => [r.id, formatDate(r.date), r.eventType, r.entityType, r.entityName, r.company, r.responsible, r.detail]);
    const csv = [header, ...rows].map((row) => row.map((cell) => `"${String(cell).replace(/"/g, '""')}"`).join(",")).join("\n");
    const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = `auditoria-company-${new Date().toISOString().slice(0, 10)}.csv`;
    link.click();
    URL.revokeObjectURL(url);
  };

  const clearFilters = () => {
    setEventType(all);
    setEntityType(all);
    setCompany(isCompanyAdmin ? companyScope : all);
    setResponsible("");
    setFrom("");
    setTo("");
    setQuery("");
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title={`Auditoría: ${companyScope}`}
        subtitle="Monitoreo de eventos y cambios realizados por usuarios de su empresa."
        actions={<button onClick={exportCsv} className="inline-flex items-center gap-2 rounded-lg bg-teal-600 px-4 py-2 text-sm font-semibold text-white shadow-sm transition hover:bg-teal-700"><Download size={17} />Exportar CSV</button>}
      />

      <Card>
        <div className="mb-5 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <SlidersHorizontal size={19} className="text-teal-600" />
            <h2 className="text-lg font-semibold text-slate-900">Filtros de empresa</h2>
          </div>
          <button onClick={clearFilters} className="text-sm font-medium text-slate-500 hover:text-slate-800 transition">Limpiar filtros</button>
        </div>
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-5">
          <FilterSelect label="Tipo de evento" value={eventType} onChange={setEventType} options={eventTypes} />
          <FilterSelect label="Entidad afectada" value={entityType} onChange={setEntityType} options={uniqueEntityTypes} />
          <FilterInput label="Usuario responsable" value={responsible} onChange={setResponsible} placeholder="Ej. Carlos" />
          <FilterInput label="Desde" type="date" value={from} onChange={setFrom} />
          <FilterInput label="Hasta" type="date" value={to} onChange={setTo} />
        </div>
        <div className="mt-4 flex items-center gap-3 rounded-xl border border-slate-200 bg-slate-50 p-2.5">
          <Search size={18} className="text-slate-400" />
          <input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Buscar por ID, entidad, responsable o detalle..."
            className="w-full bg-transparent text-sm text-slate-900 outline-none placeholder:text-slate-500"
          />
        </div>
      </Card>

      <Card className="overflow-hidden p-0">
        <div className="overflow-x-auto">
          <table className="w-full min-w-[1000px] text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50/50 text-xs uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-5 py-3">Evento</th>
                <th className="px-5 py-3">Entidad</th>
                <th className="px-5 py-3">Empresa</th>
                <th className="px-5 py-3">Responsable</th>
                <th className="px-5 py-3">Detalle</th>
              </tr>
            </thead>
            <tbody className={`divide-y divide-slate-100 transition-opacity duration-200 ${loading ? "opacity-50 pointer-events-none" : "opacity-100"}`}>
              {visibleRecords.length === 0 && !loading && (
                <tr>
                  <td colSpan={5} className="px-5 py-8 text-center text-slate-500">
                    No se encontraron registros que coincidan con los filtros.
                  </td>
                </tr>
              )}
              {visibleRecords.map((record) => (
                <tr key={record.id} className="align-top transition-colors hover:bg-slate-50/50">
                  <td className="px-5 py-4">
                    <p className="font-semibold text-slate-900">{record.id}</p>
                    <p className="text-xs text-slate-500">{formatDate(record.date)}</p>
                    <span className="mt-2 inline-flex rounded-full border border-slate-200 bg-slate-50 px-2.5 py-0.5 text-xs font-semibold text-slate-700">
                      {record.eventType.replace("_", " ")}
                    </span>
                  </td>
                  <td className="px-5 py-4"><p className="font-semibold text-slate-900">{record.entityType}</p><p className="max-w-[220px] text-slate-600">{record.entityName}</p></td>
                  <td className="px-5 py-4 text-slate-700">{record.company}</td>
                  <td className="px-5 py-4 text-slate-700">{record.responsible}</td>
                  <td className="px-5 py-4">
                    <p className="max-w-[360px] text-slate-700">{record.detail}</p>
                    
                    {record.eventType === "MODIFICACION" && (
                      <button 
                        onClick={() => viewDetail(record.id, record.eventType)}
                        className="mt-2 flex items-center gap-1 text-xs font-medium text-orange-600 hover:text-orange-700 transition"
                      >
                        <Eye size={14} /> {loadingDetails[record.id] ? "Cargando..." : "Ver cambios"}
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>
      
      {selectedRecordId && details[selectedRecordId] && (
        <AuditDetailModal details={details[selectedRecordId]!} onClose={() => setSelectedRecordId(null)} />
      )}
    </div>
  );
}

function FilterSelect({ label, value, onChange, options, disabled }: { label: string; value: string; onChange: (v: string) => void; options: string[]; disabled?: boolean }) {
  return (
    <label className="block space-y-1 text-sm">
      <span className="text-xs font-medium uppercase tracking-wider text-slate-500">{label}</span>
      <select
        value={value}
        onChange={(e) => onChange(e.target.value)}
        disabled={disabled}
        className="w-full cursor-pointer rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 outline-none transition"
      >
        {options.map((option) => <option key={option} value={option}>{option}</option>)}
      </select>
    </label>
  );
}

function FilterInput({ label, value, onChange, placeholder, type = "text" }: { label: string; value: string; onChange: (v: string) => void; placeholder?: string; type?: string }) {
  return (
    <label className="block space-y-1 text-sm">
      <span className="text-xs font-medium uppercase tracking-wider text-slate-500">{label}</span>
      <input
        type={type}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder={placeholder}
        className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 outline-none transition"
      />
    </label>
  );
}
