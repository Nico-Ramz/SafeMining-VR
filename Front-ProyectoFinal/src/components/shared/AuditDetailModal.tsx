import { X } from "lucide-react";

export function AuditDetailModal({ details, onClose }: { details: { attribute: string; previousValue: string; newValue: string }, onClose: () => void }) {
  return (
    <div className="fixed inset-0 z-[100] flex items-center justify-center">
      <div className="absolute inset-0 bg-slate-900/60 backdrop-blur-sm" onClick={onClose} />
      <div className="relative w-full max-w-2xl mx-4 rounded-xl shadow-2xl bg-white overflow-hidden animate-in fade-in zoom-in-95 duration-200">
        <div className="border-b border-slate-100 px-6 py-4 flex items-center justify-between bg-slate-50">
          <h3 className="text-base font-semibold text-slate-800">Detalle de Modificación</h3>
          <button onClick={onClose} className="rounded-full p-1 text-slate-400 hover:bg-slate-200 hover:text-slate-700 transition">
            <X size={18} />
          </button>
        </div>
        <div className="p-6 overflow-y-auto max-h-[70vh]">
          <div className="grid grid-cols-[140px_1fr] gap-y-6 text-sm">
            <span className="font-semibold text-slate-500 mt-1">Campos Afectados</span>
            <span className="font-medium text-slate-900 bg-slate-100 px-3 py-2 rounded-lg">{details.attribute}</span>
            
            <span className="font-semibold text-slate-500 mt-1">Valor Anterior</span>
            <div className="text-slate-700 bg-red-50/50 p-3 rounded-lg border border-red-100 break-words">
              {details.previousValue}
            </div>
            
            <span className="font-semibold text-slate-500 mt-1">Nuevo Valor</span>
            <div className="text-slate-800 bg-green-50/50 p-3 rounded-lg border border-green-100 font-medium break-words">
              {details.newValue}
            </div>
          </div>
        </div>
        <div className="border-t border-slate-100 px-6 py-4 bg-slate-50 flex justify-end">
          <button onClick={onClose} className="px-5 py-2 bg-white border border-slate-200 hover:bg-slate-50 text-slate-700 rounded-lg font-medium transition shadow-sm">
            Cerrar
          </button>
        </div>
      </div>
    </div>
  );
}
