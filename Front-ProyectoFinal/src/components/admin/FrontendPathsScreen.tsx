import { useState, useEffect } from "react";
import { RefreshCw } from "lucide-react";
import * as LucideIcons from "lucide-react";
import { PageHeader, PrimaryBtn, Card, colors } from "../shared";
import { SecurityAdminService } from "../../services/SecurityAdminService";
import type { IFrontendPath } from "../../types";
import { notify } from "../../shared/utils/notification";
import { RUTAS_SISTEMA } from "../../routes/route.config";

export function FrontendPathsScreen() {
  const [paths, setPaths] = useState<IFrontendPath[]>([]);
  const [loading, setLoading] = useState(true);

  const loadPaths = async () => {
    setLoading(true);
    try {
      const data = await SecurityAdminService.getFrontendPaths();
      setPaths(data);
    } catch (error: any) {
      notify.error(error, "Error al cargar rutas visuales");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadPaths();
  }, []);

  const handleSync = async () => {
    try {
      setLoading(true);
      // Extraemos todas las URLs registradas en el código fuente de React, ignorando las que tengan parámetros variables (:)
      const urlsToSync = RUTAS_SISTEMA
        .map(r => r.path)
        .filter(path => !path.includes(':'));
        
      await SecurityAdminService.syncFrontendPaths(urlsToSync);
      notify.success("Rutas sincronizadas exitosamente con la Base de Datos");
      loadPaths();
    } catch (error: any) {
      notify.error(error, "Error al sincronizar rutas");
      setLoading(false);
    }
  };

  const renderIcon = (iconName: string) => {
    if (!iconName) return null;
    // @ts-ignore
    const IconComp = (LucideIcons as any)[iconName];
    return (
      <span title={iconName} className="inline-flex items-center text-gray-700">
        {IconComp ? <IconComp size={18} /> : <LucideIcons.Circle size={18} className="text-gray-400" />}
      </span>
    );
  };

  return (
    <div>
      <PageHeader
        title="Gestión de Rutas Visuales (Sidebar)"
        actions={<PrimaryBtn onClick={handleSync}><RefreshCw size={16} /> Sincronizar desde Código</PrimaryBtn>}
      />

      <Card>
        {loading ? (
          <div className="p-8 text-center text-sm" style={{ color: colors.textSecondary }}>Cargando rutas...</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead>
                <tr style={{ borderBottom: `1px solid ${colors.border}`, color: colors.textSecondary }}>
                  <th className="pb-3 font-medium px-4">Orden</th>
                  <th className="pb-3 font-medium px-4">Label (Texto UI)</th>
                  <th className="pb-3 font-medium px-4">URL (Path)</th>
                  <th className="pb-3 font-medium px-4">Icono</th>
                </tr>
              </thead>
              <tbody>
                {paths.length === 0 ? (
                  <tr>
                    <td colSpan={4} className="py-8 text-center" style={{ color: colors.textSecondary }}>
                      No hay rutas registradas. Haz clic en "Sincronizar" para cargar las del código.
                    </td>
                  </tr>
                ) : (
                  paths.map((p) => (
                    <tr key={p.id} style={{ borderBottom: `1px solid ${colors.border}` }}>
                      <td className="py-3 px-4 font-mono text-xs">{p.orden}</td>
                      <td className="py-3 px-4">{p.label}</td>
                      <td className="py-3 px-4 font-mono text-xs text-blue-600">{p.url}</td>
                      <td className="py-3 px-4 text-gray-700">{renderIcon(p.iconName)}</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        )}
      </Card>
    </div>
  );
}
