import { useState, useEffect } from "react";
import { Download, Share2, Award, RefreshCw, AlertCircle, ShieldCheck } from "lucide-react";
import { PageHeader, colors, EmptyState, OutlinedBtn } from "../shared";
import { useAuth } from "../../contexts/AuthContext";
import { ProgramaService, EmpleadoCertificadoDTO } from "../../services/ProgramaService";
import { notify } from "../../shared/utils/notification";
import Loader from "../Loader/Loader";

export function MyCertificates() {
  const { user } = useAuth();
  const [certificates, setCertificates] = useState<EmpleadoCertificadoDTO[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [downloadingId, setDownloadingId] = useState<number | null>(null);
  const [sharingId, setSharingId] = useState<number | null>(null);

  const fetchCertificates = async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await ProgramaService.getMisCertificados();
      setCertificates(data || []);
    } catch (err: any) {
      console.error("Error al cargar certificados:", err);
      setError(err?.message || "No se pudieron cargar los certificados.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchCertificates();
  }, []);

  const handleDownload = async (cert: EmpleadoCertificadoDTO) => {
    if (!cert.idPrograma || !cert.idCapacitado) return;
    setDownloadingId(cert.idCapacitadoPrograma);
    try {
      const blob = await ProgramaService.descargarCertificado(cert.idPrograma, cert.idCapacitado);
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `Certificado_${cert.nombrePrograma.replace(/\s+/g, "_")}.pdf`;
      document.body.appendChild(a);
      a.click();
      window.URL.revokeObjectURL(url);
      document.body.removeChild(a);
      notify.success("Certificado descargado exitosamente.");
    } catch (err: any) {
      console.error("Error al descargar certificado:", err);
      notify.error(err, "Ocurrió un error al descargar el certificado.");
    } finally {
      setDownloadingId(null);
    }
  };

  const handleShare = async (cert: EmpleadoCertificadoDTO) => {
    setSharingId(cert.idCapacitadoPrograma);
    try {
      // Obtenemos el PDF real del backend
      const blob = await ProgramaService.descargarCertificado(cert.idPrograma, cert.idCapacitado);
      const safeProgramName = cert.nombrePrograma.replace(/[^a-zA-Z0-9_\-]/g, "_");
      const fileName = `Certificado_${safeProgramName}.pdf`;
      const file = new File([blob], fileName, { type: "application/pdf" });

      // Si el navegador soporta compartir archivos nativamente (Web Share API Level 2)
      if (navigator.canShare && navigator.canShare({ files: [file] })) {
        try {
          await navigator.share({
            files: [file],
            title: `Certificado: ${cert.nombrePrograma}`,
            text: `Certificado de aprobación del programa "${cert.nombrePrograma}" en SafeMining VR.`,
          });
          notify.success("Certificado compartido exitosamente.");
        } catch (err: any) {
          // Si el usuario canceló el diálogo nativo (AbortError), no mostramos error
          if (err?.name !== "AbortError") {
            console.error("Error al compartir archivo:", err);
            notify.error(err, "No se pudo completar el envío del certificado.");
          }
        }
      } else if (navigator.share) {
        // Fallback: compartir texto si no soporta archivos directamente
        try {
          await navigator.share({
            title: `Certificado: ${cert.nombrePrograma}`,
            text: `¡He completado exitosamente el programa "${cert.nombrePrograma}" en SafeMining VR con una puntuación de ${cert.puntuacionFinal}/100!`,
            url: window.location.href,
          });
        } catch (err: any) {
          if (err?.name !== "AbortError") {
            console.error("Error al compartir texto:", err);
          }
        }
      } else {
        // Fallback para navegadores sin Web Share API:
        // Descargamos el archivo PDF y copiamos el texto informativo al portapapeles
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement("a");
        a.href = url;
        a.download = fileName;
        document.body.appendChild(a);
        a.click();
        window.URL.revokeObjectURL(url);
        document.body.removeChild(a);

        try {
          await navigator.clipboard.writeText(
            `Certificado SafeMining VR: ${cert.nombrePrograma} - ${user?.name || "Empleado"} (${cert.fechaFinalizacion}) - Nota: ${cert.puntuacionFinal}/100`
          );
        } catch (_) {}

        notify.info("Se descargó el PDF del certificado y se copió la información para compartir.");
      }
    } catch (err: any) {
      console.error("Error al preparar el certificado para compartir:", err);
      notify.error(err, "Ocurrió un error al preparar el PDF del certificado.");
    } finally {
      setSharingId(null);
    }
  };

  return (
    <div>

      <PageHeader
        title="Mis Certificados"
        subtitle={
          loading
            ? "Cargando certificados..."
            : `${certificates.length} certificado${certificates.length !== 1 ? "s" : ""} obtenido${certificates.length !== 1 ? "s" : ""}`
        }
        actions={
          <OutlinedBtn onClick={fetchCertificates} disabled={loading}>
            <RefreshCw size={14} className={loading ? "animate-spin" : ""} /> Actualizar
          </OutlinedBtn>
        }
      />

      {loading ? (
        <div className="flex flex-col items-center justify-center p-12 bg-white rounded-2xl border shadow-sm" style={{ borderColor: colors.border }}>
          <Loader variant="container" />
          <p className="mt-4 text-sm font-medium text-gray-500">Recuperando tus certificados de capacitación...</p>
        </div>
      ) : error ? (
        <div className="p-8 bg-red-50 border border-red-200 rounded-2xl text-center">
          <AlertCircle size={36} className="mx-auto text-red-500 mb-2" />
          <p className="text-sm font-semibold text-red-700">{error}</p>
          <button
            onClick={fetchCertificates}
            className="mt-4 px-4 py-2 bg-red-600 text-white text-xs font-semibold rounded-lg hover:bg-red-700 transition-colors"
          >
            Reintentar
          </button>
        </div>
      ) : certificates.length === 0 ? (
        <EmptyState
          title="Aún no hay certificados"
          subtitle="Completa y aprueba todos los elementos obligatorios de un programa de entrenamiento para obtener tu primer certificado de logro."
        />
      ) : (
        <div className="space-y-5">
          {/* Banner Informativo sobre validez y verificación */}
          <div className="p-4 rounded-xl border border-blue-200 bg-blue-50/70 dark:bg-blue-950/20 dark:border-blue-900/50 flex items-start gap-3.5 shadow-xs">
            <div className="p-2 rounded-lg bg-blue-100 text-blue-700 dark:bg-blue-900/50 dark:text-blue-300 shrink-0 mt-0.5">
              <ShieldCheck size={18} />
            </div>
            <div className="text-xs leading-relaxed text-blue-950 dark:text-blue-200">
              <p className="font-semibold text-sm text-blue-900 dark:text-blue-100 mb-0.5">
                Validez oficial y verificación de tus certificados
              </p>
              <p className="text-blue-800/90 dark:text-blue-300/90">
                Para mantener la certificación criptográfica de integridad (Hash SHA-256), guarda y presenta siempre el <strong>archivo PDF original</strong> descargado. Si necesitas compartir tu diploma mediante <strong>captura de pantalla, imagen o copia impresa</strong>, cualquier persona o empleador puede autenticarlo al instante escaneando el <strong>Código QR</strong> o ingresando el código único en nuestro portal público de validación.
              </p>
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
            {certificates.map((cert) => {
            const isDownloading = downloadingId === cert.idCapacitadoPrograma;
            return (
              <div
                key={cert.idCapacitadoPrograma}
                className="bg-card rounded-2xl shadow-sm overflow-hidden border-2 transition-all hover:shadow-md"
                style={{ borderColor: colors.primary }}
              >
                {/* Franja de encabezado */}
                <div
                  className="h-1.5"
                  style={{ background: `linear-gradient(90deg, ${colors.primary}, ${colors.secondary})` }}
                />

                <div className="p-6">
                  {/* Logo + branding */}
                  <div className="flex items-center justify-between mb-5">
                    <div className="flex items-center gap-2">
                      <div
                        className="w-8 h-8 rounded-lg flex items-center justify-center text-white font-bold"
                        style={{ backgroundColor: colors.secondary }}
                      >
                        ⛏
                      </div>
                      <div>
                        <div className="text-xs font-bold leading-tight" style={{ color: colors.primary }}>
                          SafeMining VR
                        </div>
                        <div className="text-xs" style={{ color: colors.textSecondary }}>
                          Plataforma de Entrenamiento Minero
                        </div>
                      </div>
                    </div>
                    <div
                      className="w-10 h-10 rounded-full flex items-center justify-center"
                      style={{ backgroundColor: `color-mix(in srgb, ${colors.success} 10%, transparent)` }}
                    >
                      <Award size={20} style={{ color: colors.success }} />
                    </div>
                  </div>

                  {/* Cuerpo del Certificado */}
                  <div
                    className="text-center p-5 rounded-xl mb-5"
                    style={{ border: `1px dashed ${colors.border}`, backgroundColor: colors.bg }}
                  >
                    <p className="text-xs uppercase tracking-widest mb-1 font-semibold" style={{ color: colors.textSecondary }}>
                      Certificado de Finalización
                    </p>
                    <p className="text-base font-bold mb-1" style={{ color: colors.textPrimary }}>
                      {user?.name ?? "Empleado"}
                    </p>
                    <p className="text-xs mb-2" style={{ color: colors.textSecondary }}>
                      ha completado y aprobado exitosamente el programa
                    </p>
                    <p className="text-sm font-bold" style={{ color: colors.primary }}>
                      {cert.nombrePrograma}
                    </p>
                  </div>

                  {/* Metadatos */}
                  <div className="grid grid-cols-2 gap-3 text-xs mb-5">
                    <div>
                      <p style={{ color: colors.textSecondary }}>Empresa</p>
                      <p className="font-medium" style={{ color: colors.textPrimary }}>
                        {cert.nombreEmpresa}
                      </p>
                    </div>
                    <div>
                      <p style={{ color: colors.textSecondary }}>Fecha de Aprobación</p>
                      <p className="font-medium" style={{ color: colors.textPrimary }}>
                        {cert.fechaFinalizacion}
                      </p>
                    </div>
                    <div>
                      <p style={{ color: colors.textSecondary }}>Puntuación Final</p>
                      <p className="font-bold text-sm" style={{ color: colors.success }}>
                        {cert.puntuacionFinal}/100
                      </p>
                    </div>
                    <div>
                      <p style={{ color: colors.textSecondary }}>Coordinador</p>
                      <p className="font-medium" style={{ color: colors.textPrimary }}>
                        {cert.nombreCoordinador}
                      </p>
                    </div>
                  </div>

                  {/* Acciones */}
                  <div className="flex items-center gap-2 pt-4 border-t" style={{ borderColor: colors.border }}>
                    <button
                      type="button"
                      disabled={isDownloading}
                      onClick={() => handleDownload(cert)}
                      className="flex-1 flex items-center justify-center gap-2 py-2.5 rounded-xl text-sm font-semibold text-white transition-transform active:scale-95 disabled:opacity-75"
                      style={{ backgroundColor: colors.primary }}
                    >
                      <Download size={15} className={isDownloading ? "animate-bounce" : ""} />
                      {isDownloading ? "Descargando..." : "Descargar PDF"}
                    </button>
                    <button
                      type="button"
                      title="Compartir Certificado"
                      disabled={sharingId === cert.idCapacitadoPrograma || isDownloading}
                      onClick={() => handleShare(cert)}
                      className="p-2.5 rounded-xl border hover:bg-muted transition-colors disabled:opacity-50"
                      style={{ borderColor: colors.border, color: colors.textSecondary }}
                    >
                      {sharingId === cert.idCapacitadoPrograma ? (
                        <RefreshCw size={16} className="animate-spin" />
                      ) : (
                        <Share2 size={16} />
                      )}
                    </button>
                    <a
                      href={`/verificar-certificado${cert.codigoValidacion ? `?codigo=${encodeURIComponent(cert.codigoValidacion)}` : ""}`}
                      target="_blank"
                      rel="noopener noreferrer"
                      title="Verificar Autenticidad y Firmas en Portal Oficial"
                      className="p-2.5 rounded-xl border hover:bg-muted transition-colors text-blue-600 hover:text-blue-700 flex items-center justify-center shrink-0"
                      style={{ borderColor: colors.border }}
                    >
                      <ShieldCheck size={16} />
                    </a>
                  </div>
                </div>
              </div>
            );
          })}
          </div>
        </div>
      )}
    </div>
  );
}
