import { useMemo, useState, useEffect } from "react";
import { Download, Eye, Search, RotateCcw } from "lucide-react";
import { useAuth } from "../../contexts/AuthContext";
import { Card, PageHeader, colors, OutlinedBtn } from "../shared";
import {
  AuditoriaService,
  AuditRecordDto,
} from "../../services/AuditoriaService";
import { AuditDetailModal } from "../shared/AuditDetailModal";
import { notify } from "../../shared/utils/notification";
import { getDefaultDateRange } from "../../shared/utils/dateFilters";

const all = "Todos";
const eventTypes = [
  all,
  "ALTA",
  "MODIFICACION",
  "BAJA_LOGICA",
  "ASIGNACION",
  "REVOCACION",
  "CLONACION",
  "VERSIONADO",
  "BLOQUEO",
  "DESBLOQUEO",
  "CIERRE",
];
const entityTypesList = [
  all,
  "Usuario",
  "Rol",
  "Permiso",
  "Empresa",
  "Examen",
  "Pregunta",
  "Programa",
  "Programa Examen",
  "Programa Capacitación",
  "Coordinador",
  "Capacitado",
  "Configuración Global",
];

const formatDate = (value: string) =>
  new Intl.DateTimeFormat("es-CL", {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(new Date(value));

export function AdminAuditTrail() {
  const { startDate: defaultFrom, endDate: defaultTo } = getDefaultDateRange();
  const [records, setRecords] = useState<AuditRecordDto[]>([]);
  const [loading, setLoading] = useState(true);

  const [details, setDetails] = useState<
    Record<
      string,
      { attribute: string; previousValue: string; newValue: string } | null
    >
  >({});
  const [loadingDetails, setLoadingDetails] = useState<Record<string, boolean>>(
    {},
  );
  const [selectedRecordId, setSelectedRecordId] = useState<string | null>(null);

  const viewDetail = (id: string, eventType: string) => {
    if (eventType !== "MODIFICACION" && eventType !== "BAJA_LOGICA") return;
    if (details[id]) {
      setSelectedRecordId(id);
      return;
    }

    setLoadingDetails((prev) => ({ ...prev, [id]: true }));
    AuditoriaService.getDetalle(id)
      .then((data) => {
        setDetails((prev) => ({
          ...prev,
          [id]: data || {
            attribute: "Sin cambios detectables",
            previousValue: "-",
            newValue: "-",
          },
        }));
        setSelectedRecordId(id);
      })
      .catch(() => {
        setDetails((prev) => ({
          ...prev,
          [id]: { attribute: "Error", previousValue: "-", newValue: "-" },
        }));
        setSelectedRecordId(id);
      })
      .finally(() => {
        setLoadingDetails((prev) => ({ ...prev, [id]: false }));
      });
  };

  const { user } = useAuth();
  const isCompanyAdmin = user?.role === "company";
  const companyScope = user?.company ?? "Minera Andina S.A.";
  const [eventType, setEventType] = useState(all);
  const [entityType, setEntityType] = useState(all);
  const [company, setCompany] = useState(isCompanyAdmin ? companyScope : all);
  const [responsible, setResponsible] = useState("");
  const [from, setFrom] = useState(defaultFrom);
  const [to, setTo] = useState(defaultTo);
  const [query, setQuery] = useState("");

  const isDateRangeInvalid = Boolean(from && to && from > to);

  const handleFromChange = (val: string) => {
    setFrom(val);
    if (to && val && val > to) {
      notify.warning(
        "La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.",
      );
    }
  };

  const handleToChange = (val: string) => {
    setTo(val);
    if (from && val && val < from) {
      notify.warning(
        "La fecha 'Hasta' no puede ser anterior a la fecha 'Desde'.",
      );
    }
  };

  useEffect(() => {
    if (from && to && from > to) {
      notify.warning(
        "La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.",
      );
      return;
    }
    setLoading(true);
    AuditoriaService.getHistorial(from, to, eventType, entityType, responsible)
      .then((data) => {
        setRecords(data);
        setLoading(false);
      })
      .catch((err) => {
        console.error("Error loading audit records:", err);
        notify.error(err, "Error al cargar registros de auditoría");
        setLoading(false);
      });
  }, [from, to, eventType, entityType, responsible]);

  const uniqueCompanies = useMemo(() => {
    const set = new Set(records.map((r) => r.company));
    return [all, ...Array.from(set).sort()];
  }, [records]);

  const visibleRecords = useMemo(
    () =>
      records.filter((record) => {
        if (eventType !== all && record.eventType !== eventType) return false;
        if (entityType !== all && record.entityType !== entityType)
          return false;
        if (company !== all && record.company !== company) return false;
        if (
          responsible &&
          !record.responsible.toLowerCase().includes(responsible.toLowerCase())
        )
          return false;
        const haystack =
          `${record.id} ${record.entityName} ${record.detail}`.toLowerCase();
        return !query || haystack.includes(query.toLowerCase());
      }),
    [records, company, entityType, eventType, query, responsible],
  );

  const exportCsv = () => {
    if (isDateRangeInvalid) {
      notify.warning(
        "La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.",
      );
      return;
    }
    const header = [
      "ID",
      "Fecha",
      "Tipo",
      "Entidad",
      "Nombre",
      "Empresa",
      "Responsable",
      "Detalle",
    ];
    const rows = visibleRecords.map((r) => [
      r.id,
      formatDate(r.date),
      r.eventType,
      r.entityType,
      r.entityName,
      r.company,
      r.responsible,
      r.detail,
    ]);
    const csv = [header, ...rows]
      .map((row) =>
        row.map((cell) => `"${String(cell).replace(/"/g, '""')}"`).join(","),
      )
      .join("\n");
    const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = `auditoria-admin-safemining-${new Date().toISOString().slice(0, 10)}.csv`;
    link.click();
    URL.revokeObjectURL(url);
  };

  const clearFilters = () => {
    setEventType(all);
    setEntityType(all);
    setCompany(all);
    setResponsible("");
    setFrom(defaultFrom);
    setTo(defaultTo);
    setQuery("");
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Auditoría Global (Admin)"
        subtitle="Monitoreo centralizado de eventos críticos para todas las empresas."
        actions={
          <button
            onClick={exportCsv}
            className="inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-semibold text-white shadow-sm transition hover:opacity-90"
            style={{ backgroundColor: colors.secondary }}
          >
            <Download size={17} />
            Exportar CSV
          </button>
        }
      />

      {/* Toolbar */}
      <div
        className="bg-white rounded-xl border p-4 mb-5 flex items-end gap-3 flex-wrap shadow-sm"
        style={{ borderColor: colors.border }}
      >
        <div className="relative flex-1 min-w-[240px]">
          <Search
            size={14}
            className="absolute left-3 top-1/2 -translate-y-1/2"
            style={{ color: colors.textSecondary }}
          />
          <input
            placeholder="Buscar por ID, entidad o detalle..."
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            className="w-full pl-9 pr-4 py-2 rounded-lg border text-sm outline-none transition-colors"
            style={{ borderColor: colors.border }}
          />
        </div>

        <FilterSelect
          label="Evento"
          value={eventType}
          onChange={setEventType}
          options={eventTypes}
        />
        <FilterSelect
          label="Entidad"
          value={entityType}
          onChange={setEntityType}
          options={entityTypesList}
        />
        <FilterSelect
          label="Empresa"
          value={company}
          onChange={setCompany}
          options={uniqueCompanies}
        />
        <FilterInput
          label="Resp."
          value={responsible}
          onChange={setResponsible}
          placeholder="Ej. Carlos"
        />
        <FilterInput
          label="Desde"
          type="date"
          value={from}
          onChange={handleFromChange}
          max={to || undefined}
          error={isDateRangeInvalid}
        />
        <FilterInput
          label="Hasta"
          type="date"
          value={to}
          onChange={handleToChange}
          min={from || undefined}
          error={isDateRangeInvalid}
        />

        <OutlinedBtn onClick={clearFilters} className="py-2 px-3 h-[38px]">
          <RotateCcw size={14} /> Limpiar
        </OutlinedBtn>
      </div>

      <Card className="overflow-hidden p-0">
        <div className="overflow-x-auto">
          <table className="w-full min-w-[1120px] text-left text-sm">
            <thead
              className="bg-muted/20 text-xs uppercase tracking-wide"
              style={{
                borderBottom: `1px solid ${colors.border}`,
                color: colors.textSecondary,
              }}
            >
              <tr>
                <th className="px-5 py-3">Evento</th>
                <th className="px-5 py-3">Entidad</th>
                <th className="px-5 py-3">Empresa</th>
                <th className="px-5 py-3">Responsable</th>
                <th className="px-5 py-3">Cambio registrado</th>
              </tr>
            </thead>
            <tbody
              className={`divide-y divide-border/50 transition-opacity duration-200 ${loading ? "opacity-50 pointer-events-none" : "opacity-100"}`}
            >
              {visibleRecords.length === 0 && !loading && (
                <tr>
                  <td
                    colSpan={5}
                    className="px-5 py-8 text-center text-slate-500"
                  >
                    No se encontraron registros que coincidan con los filtros.
                  </td>
                </tr>
              )}
              {visibleRecords.map((record) => (
                <tr
                  key={record.id}
                  className="align-top transition-colors hover:bg-muted/40"
                >
                  <td className="px-5 py-4">
                    <p
                      className="font-semibold text-sm"
                      style={{ color: colors.textPrimary }}
                    >
                      {record.id}
                    </p>
                    <p
                      className="text-xs"
                      style={{ color: colors.textSecondary }}
                    >
                      {formatDate(record.date)}
                    </p>
                    <span className="mt-2 inline-flex rounded-full border px-2.5 py-0.5 text-xs font-semibold bg-slate-50 text-slate-700 border-slate-200">
                      {record.eventType.replace("_", " ")}
                    </span>
                  </td>
                  <td className="px-5 py-4">
                    <p
                      className="font-semibold text-sm"
                      style={{ color: colors.textPrimary }}
                    >
                      {record.entityType}
                    </p>
                    <p
                      className="max-w-[220px] text-xs"
                      style={{ color: colors.textSecondary }}
                    >
                      {record.entityName}
                    </p>
                  </td>
                  <td
                    className="px-5 py-4 font-medium"
                    style={{ color: colors.textPrimary }}
                  >
                    {record.company}
                  </td>
                  <td
                    className="px-5 py-4 font-mono text-xs"
                    style={{ color: colors.textSecondary }}
                  >
                    {record.responsible}
                  </td>
                  <td className="px-5 py-4">
                    <p
                      className="max-w-[360px] text-sm leading-relaxed"
                      style={{ color: colors.textPrimary }}
                    >
                      {record.detail}
                    </p>

                    {(record.eventType === "MODIFICACION" ||
                      record.eventType === "BAJA_LOGICA") && (
                      <button
                        onClick={() => viewDetail(record.id, record.eventType)}
                        className="mt-2 flex items-center gap-1 text-xs font-medium text-orange-600 hover:text-orange-700 transition"
                      >
                        <Eye size={14} />{" "}
                        {loadingDetails[record.id]
                          ? "Cargando..."
                          : "Ver cambios"}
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
        <AuditDetailModal
          details={details[selectedRecordId]!}
          onClose={() => setSelectedRecordId(null)}
        />
      )}
    </div>
  );
}

function FilterSelect({
  label,
  value,
  onChange,
  options,
  disabled,
}: {
  label: string;
  value: string;
  onChange: (v: string) => void;
  options: string[];
  disabled?: boolean;
}) {
  return (
    <div className="flex flex-col gap-1.5 w-full sm:w-auto min-w-[130px]">
      <label
        className="text-xs font-semibold uppercase tracking-wider"
        style={{ color: colors.textSecondary }}
      >
        {label}
      </label>
      <select
        value={value}
        onChange={(e) => onChange(e.target.value)}
        disabled={disabled}
        className="px-3 py-2 rounded-lg border text-sm outline-none bg-card cursor-pointer transition-colors"
        style={{ borderColor: colors.border, color: colors.textPrimary }}
      >
        {options.map((option) => (
          <option key={option} value={option}>
            {option}
          </option>
        ))}
      </select>
    </div>
  );
}

function FilterInput({
  label,
  value,
  onChange,
  placeholder,
  type = "text",
  min,
  max,
  error,
}: {
  label: string;
  value: string;
  onChange: (v: string) => void;
  placeholder?: string;
  type?: string;
  min?: string;
  max?: string;
  error?: boolean;
}) {
  return (
    <div className="flex flex-col gap-1.5 w-full sm:w-auto min-w-[130px]">
      <label
        className="text-xs font-semibold uppercase tracking-wider"
        style={{ color: error ? colors.error : colors.textSecondary }}
      >
        {label}
      </label>
      <input
        type={type}
        value={value}
        min={min}
        max={max}
        onChange={(e) => onChange(e.target.value)}
        placeholder={placeholder}
        className={`px-3 py-2 rounded-lg border text-sm outline-none transition-colors bg-card ${error ? "border-red-500 ring-1 ring-red-500" : ""}`}
        style={{
          borderColor: error ? colors.error : colors.border,
          color: colors.textPrimary,
        }}
      />
    </div>
  );
}
