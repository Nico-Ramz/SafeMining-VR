/**
 * Formatea un CUIT automáticamente con guiones mientras el usuario escribe: XX-XXXXXXXX-X
 */
export function formatCuit(value: string): string {
  if (!value) return "";
  const digits = value.replace(/\D/g, "").slice(0, 11);
  if (digits.length <= 2) {
    return digits;
  }
  if (digits.length <= 10) {
    return `${digits.slice(0, 2)}-${digits.slice(2)}`;
  }
  return `${digits.slice(0, 2)}-${digits.slice(2, 10)}-${digits.slice(10, 11)}`;
}

/**
 * Valida si un CUIT cumple con el formato exacto XX-XXXXXXXX-X (11 dígitos con guiones)
 */
export function validateCuit(cuit: string): boolean {
  if (!cuit) return false;
  return /^\d{2}-\d{8}-\d{1}$/.test(cuit.trim());
}
