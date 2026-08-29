---
name: frontend-services
description: Guía y estándares para la creación de nuevos servicios y componentes en el Frontend (React + TypeScript).
---

# Arquitectura del Frontend: Servicios y Componentes

Este documento explica cómo implementar nuevos módulos en el frontend respetando la arquitectura actual.

## 1. Capa de Servicios (`src/services/`)

Todo el acceso a la API debe realizarse mediante clases o constantes exportadas en la carpeta `src/services/`, utilizando siempre la instancia central `apiService` configurada en `ApiService.ts`.

### Reglas para crear un nuevo Servicio:
1. **Nunca usar `fetch` o `axios` directamente en los componentes.**
2. Crear un archivo para el servicio, por ejemplo `NuevoModuloService.ts`.
3. Definir siempre las interfaces o DTOs (Data Transfer Objects) devueltos por el backend en `src/types/` o directamente en el archivo del servicio si son de uso exclusivo.
4. Exportar un objeto constante con métodos asíncronos que envuelvan las llamadas a `apiService`.

**Ejemplo de implementación (`src/services/AuditoriaService.ts`):**
```typescript
import { apiService } from './ApiService';

export interface AuditRecordDto {
  id: string;
  date: string;
  eventType: string;
  entityType: string;
  entityName: string;
  // ...
}

export const AuditoriaService = {
  getHistorial: async (): Promise<AuditRecordDto[]> => {
    // apiService automáticamente adjunta el token JWT y maneja los errores
    return apiService.get<AuditRecordDto[]>('/auditoria'); 
  },
};
```

## 2. Creación de Componentes (`src/components/`)

Los componentes visuales deben organizarse por rol o por si son compartidos (`admin`, `company`, `coordinator`, `employee`, `shared`).

### Reglas para consumir Servicios en los Componentes:
1. Utilizar `useState` para almacenar la información devuelta por el servicio y un estado `loading`.
2. Utilizar `useEffect` (o dependencias como `@tanstack/react-query`) para invocar el servicio en el montaje inicial.
3. Mostrar siempre un indicador de carga (`loading`) mientras se espera la respuesta.

**Ejemplo:**
```typescript
import { useState, useEffect } from "react";
import { AuditoriaService, AuditRecordDto } from "../../services/AuditoriaService";

export function MiComponente() {
  const [records, setRecords] = useState<AuditRecordDto[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    AuditoriaService.getHistorial()
      .then((data) => {
        setRecords(data);
        setLoading(false);
      })
      .catch((error) => {
        console.error("Error cargando datos:", error);
        setLoading(false);
      });
  }, []);

  if (loading) return <div>Cargando...</div>;

  return <div>{/* Renderizar records */}</div>;
}
```

## 3. Integración Multi-Tenancy

Gracias al enrutamiento dinámico y al interceptor en el backend (`HibernateFilterAspect`), el frontend no necesita enviar el `empresaId` en cada llamada a la API si el usuario es `ROLE_COMPANY`, `ROLE_COORDINATOR` o `ROLE_USER`. 
**Programa las llamadas en el frontend como si fuera un sistema para una sola empresa.** El backend se encargará de interceptar el JWT y filtrar la base de datos automáticamente. Solo los administradores globales verán la información completa.
