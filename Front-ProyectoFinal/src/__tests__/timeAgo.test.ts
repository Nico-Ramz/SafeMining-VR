import { describe, it, expect } from 'vitest';
import { formatRelativeTime, parseNotificationDate } from '../shared/utils/timeAgo';

describe('timeAgo utility tests', () => {
  it('debe parsear fechas en formato array y string ISO', () => {
    const arrayDate = [2026, 11, 2, 14, 30, 0];
    const parsedFromArray = parseNotificationDate(arrayDate);
    expect(parsedFromArray.getFullYear()).toBe(2026);
    expect(parsedFromArray.getMonth()).toBe(10); // 0-indexed month (November)
    expect(parsedFromArray.getDate()).toBe(2);

    const isoDate = '2026-11-02T14:30:00';
    const parsedFromIso = parseNotificationDate(isoDate);
    expect(parsedFromIso.getFullYear()).toBe(2026);
  });

  it('debe retornar "Hace instantes" para diferencias menores a 45 segundos', () => {
    const ref = new Date('2026-11-02T12:00:30Z');
    const past = new Date('2026-11-02T12:00:00Z');
    expect(formatRelativeTime(past, ref)).toBe('Hace instantes');
  });

  it('debe calcular minutos correctamente', () => {
    const ref = new Date('2026-11-02T12:15:00Z');
    const past1 = new Date('2026-11-02T12:14:00Z');
    expect(formatRelativeTime(past1, ref)).toBe('Hace 1 min');

    const past15 = new Date('2026-11-02T12:00:00Z');
    expect(formatRelativeTime(past15, ref)).toBe('Hace 15 min');
  });

  it('debe calcular horas correctamente', () => {
    const ref = new Date('2026-11-02T15:00:00Z');
    const past1Hour = new Date('2026-11-02T14:00:00Z');
    expect(formatRelativeTime(past1Hour, ref)).toBe('Hace 1 hora');

    const past3Hours = new Date('2026-11-02T12:00:00Z');
    expect(formatRelativeTime(past3Hours, ref)).toBe('Hace 3 horas');
  });

  it('debe indicar "Ayer" para 1 día de diferencia', () => {
    const ref = new Date(2026, 10, 3, 14, 0, 0);
    const past1Day = new Date(2026, 10, 2, 14, 0, 0);
    const res = formatRelativeTime(past1Day, ref);
    expect(res).toContain('Ayer a las');
  });

  it('debe indicar días para diferencias menores a una semana', () => {
    const ref = new Date(2026, 10, 5, 14, 0, 0);
    const past3Days = new Date(2026, 10, 2, 14, 0, 0);
    expect(formatRelativeTime(past3Days, ref)).toBe('Hace 3 días');
  });
});

