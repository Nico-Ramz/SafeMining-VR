/**
 * Utility to calculate default date ranges for dashboards, reports, and audit trails.
 * Default period: last 30 days (from today - 30 days to today) in YYYY-MM-DD format.
 */
export function getDefaultDateRange(days = 30): { startDate: string; endDate: string } {
  const end = new Date();
  const start = new Date();
  start.setDate(end.getDate() - days);

  const format = (d: Date) => {
    const year = d.getFullYear();
    const month = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  };

  return {
    startDate: format(start),
    endDate: format(end),
  };
}
