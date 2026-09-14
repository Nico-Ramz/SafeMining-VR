// @ts-nocheck
import { useMemo, useState } from "react";
import { Download, Filter, Lock, Search, ShieldCheck, SlidersHorizontal, History, Eye } from "lucide-react";
import { useAuth } from "../../contexts/AuthContext";
import { Card, PageHeader, colors } from "../shared";

type AuditEventType = "ALTA" | "MODIFICACION" | "BAJA_LOGICA" | "ASIGNACION" | "REVOCACION" | "CLONACION" | "VERSIONADO" | "BLOQUEO" | "DESBLOQUEO" | "CIERRE";
type EntityType = "Usuario" | "Rol" | "Permiso" | "Empresa" | "Simulación VR" | "Programa" | "Examen" | "Pregunta" | "Configuración" | "Sesión" | "Cuenta";

interface AuditRecord {
  id: string;
  date: string;
  eventType: AuditEventType;
  entityType: EntityType;
  entityName: string;
  company: string;
  responsible: string;
  affectedUser?: string;
  attribute?: string;
  previousValue?: string;
  newValue?: string;
  detail: string;
  severity: "Informativo" | "Control" | "Crítico";
}

import { useEffect } from "react";
import { AuditoriaService, AuditRecordDto } from "../../services/AuditoriaService";

function mapDtoToRecord(dto: AuditRecordDto): AuditRecord {
  return {
    ...dto,
    eventType: dto.eventType as AuditEventType,
    entityType: dto.entityType as EntityType,
    severity: (dto.eventType === "BAJA_LOGICA" || dto.eventType === "BLOQUEO" || dto.eventType === "REVOCACION") ? "Crítico" : (dto.eventType === "ALTA" || dto.eventType === "ASIGNACION" || dto.eventType === "MODIFICACION" ? "Control" : "Informativo"),
  };
}

const all = "Todos";
const eventTypes = [all, "ALTA", "MODIFICACION", "BAJA_LOGICA", "ASIGNACION", "REVOCACION", "CLONACION", "VERSIONADO", "BLOQUEO", "DESBLOQUEO", "CIERRE"];
const entityTypes = [all, "Usuario", "Rol", "Permiso", "Empresa", "Simulación VR", "Programa", "Examen", "Pregunta", "Configuración", "Sesión", "Cuenta"];
const companies = [all, "Minera Andina S.A.", "Cobre Norte Ltda.", "Litio Austral S.A.", "Global"];

const formatDate = (value: string) => new Intl.DateTimeFormat("es-CL", { dateStyle: "medium", timeStyle: "short" }).format(new Date(value));

export function AuditTrail() {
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
  
  const [records, setRecords] = useState<AuditRecord[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    AuditoriaService.getHistorial(from, to)
      .then((data) => {
        setRecords(data.map(mapDtoToRecord));
        setLoading(false);
      })
      .catch((error) => {
        console.error("Error cargando datos:", error);
        setLoading(false);
      });
  }, [from, to]);

  const visibleRecords = useMemo(() => records.filter((record) => {
    if (isCompanyAdmin && record.company !== companyScope) return false;
    if (eventType !== all && record.eventType !== eventType) return false;
    if (entityType !== all && record.entityType !== entityType) return false;
    if (!isCompanyAdmin && company !== all && record.company !== company) return false;
    if (responsible && !record.responsible.toLowerCase().includes(responsible.toLowerCase())) return false;
    const haystack = `${record.id} ${record.entityName} ${record.detail} ${record.affectedUser ?? ""}`.toLowerCase();
    return !query || haystack.includes(query.toLowerCase());
  }), [records, company, companyScope, entityType, eventType, isCompanyAdmin, query, responsible]);

  if (loading) return <div>Cargando...</div>;

  const exportCsv = () => {
    const header = ["ID", "Fecha", "Tipo", "Entidad", "Nombre", "Empresa", "Responsable", "Usuario afectado", "Atributo", "Valor anterior", "Valor nuevo", "Detalle"];
    const rows = visibleRecords.map((r) => [r.id, formatDate(r.date), r.eventType, r.entityType, r.entityName, r.company, r.responsible, r.affectedUser ?? "", r.attribute ?? "", r.previousValue ?? "", r.newValue ?? "", r.detail]);
    const csv = [header, ...rows].map((row) => row.map((cell) => `"${String(cell).replace(/"/g, '""')}"`).join(",")).join("\n");
    const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = `auditoria-safemining-${new Date().toISOString().slice(0, 10)}.csv`;
    link.click();
    URL.revokeObjectURL(url);
  };

  const severityClass = (severity: AuditRecord["severity"]) => severity === "Crítico" ? "bg-red-50 text-red-700 border-red-200" : severity === "Control" ? "bg-orange-50 text-orange-700 border-orange-200" : "bg-slate-50 text-slate-700 border-slate-200";

  return (
    <div className="space-y-6">
      <PageHeader
        title="Auditoría y Trazabilidad"
        subtitle={isCompanyAdmin ? `Consulta limitada a registros de ${companyScope} según aislamiento multiempresa.` : "Historial completo de eventos críticos del sistema, seguridad, administración y entidades de negocio."}
        actions={<button onClick={exportCsv} className="inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-semibold text-white shadow-sm transition hover:opacity-90" style={{ backgroundColor: colors.secondary }}><Download size={17} />Exportar CSV</button>}
      />

      <Card>
        <div className="mb-5 flex items-center gap-2">
          <SlidersHorizontal size={19} style={{ color: colors.secondary }} />
          <h2 className="text-lg font-semibold" style={{ color: colors.textPrimary }}>Filtros de consulta</h2>
        </div>
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-6">
          <FilterSelect label="Tipo de evento" value={eventType} onChange={setEventType} options={eventTypes} />
          <FilterSelect label="Entidad afectada" value={entityType} onChange={setEntityType} options={entityTypes} />
          <FilterSelect label="Empresa" value={company} onChange={setCompany} options={isCompanyAdmin ? [companyScope] : companies} disabled={isCompanyAdmin} />
          <FilterInput label="Usuario responsable" value={responsible} onChange={setResponsible} placeholder="Ej. Carlos" />
          <FilterInput label="Desde" type="date" value={from} onChange={setFrom} />
          <FilterInput label="Hasta" type="date" value={to} onChange={setTo} />
        </div>
        <div className="mt-4 flex items-center gap-3 rounded-xl border p-2.5 bg-muted/20" style={{ borderColor: colors.border }}>
          <Search size={18} style={{ color: colors.textSecondary }} />
          <input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Buscar por ID, entidad, usuario afectado o detalle del evento..."
            className="w-full bg-transparent text-sm outline-none"
            style={{ color: colors.textPrimary }}
          />
        </div>
      </Card>

      <Card className="overflow-hidden p-0">
        <div className="overflow-x-auto">
          <table className="w-full min-w-[1120px] text-left text-sm">
            <thead className="bg-muted/20 text-xs uppercase tracking-wide" style={{ borderBottom: `1px solid ${colors.border}`, color: colors.textSecondary }}>
              <tr>
                <th className="px-5 py-3">Evento</th>
                <th className="px-5 py-3">Entidad</th>
                <th className="px-5 py-3">Empresa</th>
                <th className="px-5 py-3">Responsable</th>
                <th className="px-5 py-3">Cambio registrado</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-border/50">
              {visibleRecords.map((record) => (
                <tr key={record.id} className="align-top transition-colors hover:bg-muted/40">
                  <td className="px-5 py-4">
                    <p className="font-semibold text-sm" style={{ color: colors.textPrimary }}>{record.id}</p>
                    <p className="text-xs" style={{ color: colors.textSecondary }}>{formatDate(record.date)}</p>
                    <span className={`mt-2 inline-flex rounded-full border px-2.5 py-0.5 text-xs font-semibold ${severityClass(record.severity)}`}>
                      {record.eventType.replace("_", " ")}
                    </span>
                  </td>
                  <td className="px-5 py-4">
                    <p className="font-semibold text-sm" style={{ color: colors.textPrimary }}>{record.entityType}</p>
                    <p className="max-w-[220px] text-xs" style={{ color: colors.textSecondary }}>{record.entityName}</p>
                    {record.affectedUser && <p className="mt-1 text-xs" style={{ color: colors.textSecondary }}>Afectado: {record.affectedUser}</p>}
                  </td>
                  <td className="px-5 py-4 font-medium" style={{ color: colors.textPrimary }}>{record.company}</td>
                  <td className="px-5 py-4 font-mono text-xs" style={{ color: colors.textSecondary }}>{record.responsible}</td>
                  <td className="px-5 py-4">
                    <p className="max-w-[360px] text-sm leading-relaxed" style={{ color: colors.textPrimary }}>{record.detail}</p>
                    {record.attribute && (
                      <div className="mt-2 grid grid-cols-[110px_1fr] gap-y-1 text-xs">
                        <span style={{ color: colors.textSecondary }}>Atributo</span>
                        <span style={{ color: colors.textPrimary }}>{record.attribute}</span>
                        <span style={{ color: colors.textSecondary }}>Anterior</span>
                        <span style={{ color: colors.textSecondary }}>{record.previousValue}</span>
                        <span style={{ color: colors.textSecondary }}>Nuevo</span>
                        <span className="font-semibold" style={{ color: colors.textPrimary }}>{record.newValue}</span>
                      </div>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>
    </div>
  );
}

function FilterSelect({ label, value, onChange, options, disabled }: { label: string; value: string; onChange: (v: string) => void; options: string[]; disabled?: boolean }) {
  return (
    <label className="space-y-1 text-sm block">
      <span className="font-medium text-xs uppercase tracking-wider" style={{ color: colors.textSecondary }}>{label}</span>
      <select
        value={value}
        onChange={(e) => onChange(e.target.value)}
        disabled={disabled}
        className="w-full rounded-lg border bg-card px-3 py-2 text-sm outline-none transition cursor-pointer"
        style={{ borderColor: colors.border, color: colors.textPrimary }}
      >
        {options.map((option) => <option key={option} value={option}>{option}</option>)}
      </select>
    </label>
  );
}

function FilterInput({ label, value, onChange, placeholder, type = "text" }: { label: string; value: string; onChange: (v: string) => void; placeholder?: string; type?: string }) {
  return (
    <label className="space-y-1 text-sm block">
      <span className="font-medium text-xs uppercase tracking-wider" style={{ color: colors.textSecondary }}>{label}</span>
      <input
        type={type}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder={placeholder}
        className="w-full rounded-lg border bg-card px-3 py-2 text-sm outline-none transition"
        style={{ borderColor: colors.border, color: colors.textPrimary }}
      />
    </label>
  );
}
