import { useMemo } from "react";
import { X, Calendar, Activity, Tag, Layers, User } from "lucide-react";
import { AuditRecordDto, AuditDetailDto } from "../../services/AuditoriaService";

export interface AuditDetailModalProps {
  details: AuditDetailDto;
  record?: AuditRecordDto | null;
  onClose: () => void;
}

export function AuditDetailModal({ details, record, onClose }: AuditDetailModalProps) {
  const revisionId = record?.id || details.recordId || "-";
  const rawDate = record?.date || details.date;
  const rawEventType = details.eventType || record?.eventType || "MODIFICACION";
  const entityType = details.entityType || record?.entityType;
  const responsible = details.responsible || record?.responsible;
  const eventDetail = details.detail || record?.detail || (entityType ? `Modificación en ${entityType}` : "Modificación");

  const formattedDate = useMemo(() => {
    if (!rawDate) return "Fecha no disponible";
    try {
      const d = new Date(rawDate);
      if (isNaN(d.getTime())) return rawDate;
      return new Intl.DateTimeFormat("es-CL", {
        dateStyle: "medium",
        timeStyle: "short",
      }).format(d);
    } catch {
      return rawDate;
    }
  }, [rawDate]);

  const descriptiveEvent = useMemo(() => {
    const norm = (rawEventType || "").toUpperCase().trim();
    switch (norm) {
      case "MODIFICACION":
        return {
          title: "Modificación",
          badge: "bg-amber-100 text-amber-800 border-amber-300",
        };
      case "BAJA_LOGICA":
        return {
          title: "Baja lógica",
          badge: "bg-red-100 text-red-800 border-red-300",
        };
      case "ALTA":
        return {
          title: "Alta",
          badge: "bg-emerald-100 text-emerald-800 border-emerald-300",
        };
      case "ASIGNACION":
        return {
          title: "Asignación",
          badge: "bg-blue-100 text-blue-800 border-blue-300",
        };
      case "REVOCACION":
        return {
          title: "Revocación",
          badge: "bg-rose-100 text-rose-800 border-rose-300",
        };
      case "BLOQUEO":
        return {
          title: "Bloqueo",
          badge: "bg-purple-100 text-purple-800 border-purple-300",
        };
      case "DESBLOQUEO":
        return {
          title: "Desbloqueo",
          badge: "bg-teal-100 text-teal-800 border-teal-300",
        };
      default:
        return {
          title: norm ? norm.replace(/_/g, " ") : "Modificación",
          badge: "bg-slate-100 text-slate-800 border-slate-300",
        };
    }
  }, [rawEventType]);

  const attributesList = useMemo(() => {
    if (!details.attribute) return ["Sin campos detectados"];
    return details.attribute.split(",").map((s) => s.trim()).filter(Boolean);
  }, [details.attribute]);

  const diffItems = useMemo(() => {
    if (details.differences && details.differences.length > 0) {
      return details.differences;
    }
    if (!details.attribute) return null;
    const attrs = details.attribute.split(",").map((s) => s.trim()).filter(Boolean);
    const olds = (details.previousValue || "").split(",").map((s) => s.trim());
    const news = (details.newValue || "").split(",").map((s) => s.trim());

    if (attrs.length === olds.length && attrs.length === news.length && attrs.length > 0) {
      return attrs.map((attr, i) => ({
        attribute: attr,
        previousValue: olds[i],
        newValue: news[i],
      }));
    }
    return null;
  }, [details.differences, details.attribute, details.previousValue, details.newValue]);

  return (
    <div className="fixed inset-0 z-[100] flex items-center justify-center p-4">
      {/* Fondo oscuro sin desenfoque */}
      <div className="absolute inset-0 bg-slate-900/60" onClick={onClose} />
      
      <div className="relative w-full max-w-2xl rounded-xl shadow-2xl bg-white overflow-hidden animate-in fade-in zoom-in-95 duration-200">
        
        {/* Cabecera del Modal con Información Resumida */}
        <div className="border-b border-slate-200 px-6 py-4 bg-slate-50/90 flex items-start justify-between gap-4">
          <div className="flex items-start gap-3">
            <div className="p-2 rounded-lg bg-orange-100 text-orange-600 shadow-sm mt-0.5">
              <Activity size={20} />
            </div>
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <h3 className="text-base font-semibold text-slate-800">
                  {eventDetail}
                </h3>
                <span className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-semibold border ${descriptiveEvent.badge}`}>
                  <Tag size={11} className="mr-1" />
                  {descriptiveEvent.title}
                </span>
                {entityType && (
                  <span className="inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium bg-slate-200 text-slate-700">
                    {entityType}
                  </span>
                )}
              </div>
              
              <div className="flex flex-wrap items-center gap-x-4 gap-y-1 mt-1.5 text-xs text-slate-500">
                <span className="flex items-center gap-1">
                  <Calendar size={13} className="text-slate-400" />
                  {formattedDate}
                </span>
                {responsible && (
                  <span className="flex items-center gap-1 text-slate-600 font-medium">
                    <User size={13} className="text-slate-400" />
                    <span>Por: <strong className="font-semibold text-slate-700">{responsible}</strong></span>
                  </span>
                )}
                <span className="font-mono text-slate-400">
                  {revisionId}
                </span>
              </div>
            </div>
          </div>

          <button
            onClick={onClose}
            className="rounded-full p-1.5 text-slate-400 hover:bg-slate-200 hover:text-slate-700 transition"
            title="Cerrar modal"
          >
            <X size={18} />
          </button>
        </div>

        {/* Cuerpo del Modal: Comparación de Valores Modificados */}
        <div className="p-6 overflow-y-auto max-h-[70vh] space-y-4">
          <div className="flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-slate-500 mb-2">
            <Layers size={14} className="text-slate-400" />
            <span>Comparación de Valores</span>
          </div>

          {diffItems ? (
            <div className="space-y-3">
              {diffItems.map((item, idx) => (
                <div key={idx} className="rounded-lg border border-slate-200 p-3 bg-slate-50/50 space-y-2">
                  <span className="font-semibold text-slate-800 bg-slate-200/80 px-2.5 py-1 rounded text-xs inline-block">
                    {item.attribute}
                  </span>
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
                    <div>
                      <span className="text-[11px] font-medium text-slate-500 block mb-1">Valor Anterior:</span>
                      <div className="text-slate-700 bg-red-50/70 p-2.5 rounded border border-red-100 font-mono break-words">
                        {item.previousValue}
                      </div>
                    </div>
                    <div>
                      <span className="text-[11px] font-medium text-slate-500 block mb-1">Nuevo Valor:</span>
                      <div className="text-slate-800 bg-emerald-50/70 p-2.5 rounded border border-emerald-100 font-mono font-medium break-words">
                        {item.newValue}
                      </div>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          ) : (
            <div className="grid grid-cols-[140px_1fr] gap-y-4 text-sm items-start">
              <span className="font-semibold text-slate-500 mt-1.5">Campos Afectados</span>
              <div className="flex flex-wrap gap-1.5">
                {attributesList.map((attr, idx) => (
                  <span
                    key={idx}
                    className="font-medium text-slate-900 bg-slate-100 border border-slate-200 px-3 py-1 rounded-lg text-xs"
                  >
                    {attr}
                  </span>
                ))}
              </div>
              
              <span className="font-semibold text-slate-500 mt-2">Valor Anterior</span>
              <div className="text-slate-700 bg-red-50/60 p-3 rounded-lg border border-red-100 font-mono text-xs break-words max-h-48 overflow-y-auto">
                {details.previousValue}
              </div>
              
              <span className="font-semibold text-slate-500 mt-2">Nuevo Valor</span>
              <div className="text-slate-800 bg-emerald-50/60 p-3 rounded-lg border border-emerald-100 font-mono text-xs font-medium break-words max-h-48 overflow-y-auto">
                {details.newValue}
              </div>
            </div>
          )}
        </div>

        {/* Footer */}
        <div className="border-t border-slate-100 px-6 py-4 bg-slate-50 flex justify-end">
          <button
            onClick={onClose}
            className="px-5 py-2 bg-white border border-slate-200 hover:bg-slate-50 text-slate-700 rounded-lg font-medium transition shadow-sm"
          >
            Cerrar
          </button>
        </div>

      </div>
    </div>
  );
}
