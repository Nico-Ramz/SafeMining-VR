export function parseNotificationDate(dateValue: any): Date {
  if (!dateValue) return new Date();
  
  if (Array.isArray(dateValue)) {
    // Array format: [year, month, day, hour, minute, second]
    const [y, m, d, h = 0, min = 0, s = 0] = dateValue;
    return new Date(y, m - 1, d, h, min, s);
  }

  if (dateValue instanceof Date) {
    return dateValue;
  }

  if (typeof dateValue === 'string') {
    // Check if it's already a valid date string
    const parsed = new Date(dateValue);
    if (!isNaN(parsed.getTime())) {
      return parsed;
    }
  }

  return new Date();
}

export function formatRelativeTime(dateValue: any, referenceDate: Date = new Date()): string {
  const date = parseNotificationDate(dateValue);
  const diffMs = referenceDate.getTime() - date.getTime();

  if (diffMs < 0 || diffMs < 45 * 1000) {
    return "Hace instantes";
  }

  const diffSec = Math.floor(diffMs / 1000);
  const diffMin = Math.floor(diffSec / 60);
  const diffHours = Math.floor(diffMin / 60);
  const diffDays = Math.floor(diffHours / 24);

  if (diffMin === 1) {
    return "Hace 1 min";
  }
  if (diffMin < 60) {
    return `Hace ${diffMin} min`;
  }
  if (diffHours === 1) {
    return "Hace 1 hora";
  }
  if (diffHours < 24) {
    return `Hace ${diffHours} horas`;
  }
  if (diffDays === 1) {
    const timeStr = date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    return `Ayer a las ${timeStr}`;
  }
  if (diffDays < 7) {
    return `Hace ${diffDays} días`;
  }

  const day = String(date.getDate()).padStart(2, '0');
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const year = date.getFullYear();
  const timeStr = date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
  return `${day}/${month}/${year} ${timeStr}`;
}

