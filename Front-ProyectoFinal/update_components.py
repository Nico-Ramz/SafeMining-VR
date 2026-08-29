import re

def update_file(filepath, component_name):
    with open(filepath, 'r') as f:
        content = f.read()

    # Add imports: useEffect, AuditoriaService
    content = content.replace('import { useMemo, useState } from "react";', 'import { useMemo, useState, useEffect } from "react";\nimport { AuditoriaService, AuditRecordDto } from "../../services/AuditoriaService";')
    
    # Remove old AuditRecord interface and hardcoded records array
    # Since they are quite large, we'll use regex or string manipulation
    
    # Let's find the start of AuditRecord interface
    start_idx = content.find('interface AuditRecord {')
    # Find the end of the records array definition
    end_idx = content.find('const all = "Todos";')
    
    if start_idx != -1 and end_idx != -1:
        content = content[:start_idx] + content[end_idx:]
    
    # Inside the component, add state for records
    state_injection = """
  const [records, setRecords] = useState<AuditRecordDto[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    AuditoriaService.getHistorial()
      .then((data) => {
        setRecords(data);
        setLoading(false);
      })
      .catch((err) => {
        console.error("Error loading audit records:", err);
        setLoading(false);
      });
  }, []);
"""
    # Find export function
    func_def = f'export function {component_name}() {{'
    content = content.replace(func_def, func_def + state_injection)
    
    # Replace AuditRecord type in severityClass
    content = content.replace('severity: AuditRecord["severity"]', 'severity: any')
    
    # Add a loading state return just before return (
    loading_return = """
  if (loading) {
    return <div className="flex h-64 items-center justify-center"><p className="text-slate-500">Cargando historial de auditoría...</p></div>;
  }
"""
    content = content.replace('return (\n    <div className="space-y-6">', loading_return + '\n  return (\n    <div className="space-y-6">')

    # Remove the mock properties from the table map that might be missing in DTO
    content = content.replace('{record.affectedUser && <p className="mt-1 text-xs text-slate-500">Afectado: {record.affectedUser}</p>}', '')
    content = content.replace('{record.attribute && <div className="mt-2 grid grid-cols-[110px_1fr] gap-y-1 text-xs"><span className="text-slate-500">Atributo</span><span>{record.attribute}</span><span className="text-slate-500">Anterior</span><span>{record.previousValue}</span><span className="text-slate-500">Nuevo</span><span className="font-semibold text-slate-900">{record.newValue}</span></div>}', '')
    # Handle eventType.replace error since it might be null/undefined or directly rendered
    content = content.replace('record.eventType.replace("_", " ")', 'String(record.eventType).replace("_", " ")')

    with open(filepath, 'w') as f:
        f.write(content)

update_file('src/components/admin/AdminAuditTrail.tsx', 'AdminAuditTrail')
update_file('src/components/company/CompanyAuditTrail.tsx', 'CompanyAuditTrail')

print("Components updated.")
