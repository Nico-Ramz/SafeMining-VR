import React, { useState, useEffect } from "react";
import { useSearchParams, Link } from "react-router-dom";
import {
  ShieldCheck,
  Search,
  FileCheck2,
  AlertCircle,
  Copy,
  Check,
  Upload,
  ArrowLeft,
  Award,
  Calendar,
  User,
  Lock,
  Loader2,
  Sparkles,
} from "lucide-react";
import { CertificadoPublicoService } from "../services/CertificadoPublicoService";
import { ICertificadoValidacionResponse } from "../types/certificado-validacion.types";
import { notify } from "../shared/utils/notification";

export function CertificadoVerificacionPage() {
  const [searchParams] = useSearchParams();

  const [codigoInput, setCodigoInput] = useState<string>("");
  const [activeTab, setActiveTab] = useState<"codigo" | "archivo">("codigo");
  const [selectedFile, setSelectedFile] = useState<File | null>(null);

  const [loading, setLoading] = useState<boolean>(false);
  const [result, setResult] = useState<ICertificadoValidacionResponse | null>(null);
  const [searched, setSearched] = useState<boolean>(false);
  const [copiedHash, setCopiedHash] = useState<boolean>(false);

  // Auto-verificar si viene ?codigo= en la URL
  useEffect(() => {
    const urlCodigo = searchParams.get("codigo");
    if (urlCodigo && urlCodigo.trim()) {
      setCodigoInput(urlCodigo.trim());
      handleValidarCodigo(urlCodigo.trim());
    }
  }, [searchParams]);

  const handleValidarCodigo = async (codigoToValidate?: string) => {
    const code = (codigoToValidate || codigoInput).trim();
    if (!code) {
      notify.error(new Error("Campo requerido"), "Por favor ingresa un código de certificado.");
      return;
    }

    try {
      setLoading(true);
      setSearched(true);
      setResult(null);
      const res = await CertificadoPublicoService.validarPorCodigo(code);
      setResult(res);
      if (res.valido) {
        notify.success("Certificado validado exitosamente.");
      } else {
        notify.error(res.mensaje || "El certificado no es válido.");
      }
    } catch (err: any) {
      console.error("Error al validar certificado:", err);
      notify.error(err, "No se pudo consultar el certificado.");
      setResult({
        valido: false,
        mensaje: err?.message || "No se pudo consultar el certificado.",
        estado: "NO_ENCONTRADO",
      });
    } finally {
      setLoading(false);
    }
  };

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (file) {
      if (file.type !== "application/pdf" && !file.name.toLowerCase().endsWith(".pdf")) {
        notify.error(new Error("Formato no soportado"), "Solo se admiten documentos en formato PDF.");
        return;
      }
      setSelectedFile(file);
    }
  };

  const handleValidarArchivo = async () => {
    if (!selectedFile) {
      notify.error(new Error("Archivo requerido"), "Por favor selecciona un archivo PDF.");
      return;
    }

    try {
      setLoading(true);
      setSearched(true);
      setResult(null);
      const res = await CertificadoPublicoService.validarPorArchivo(selectedFile);
      setResult(res);
      if (res.valido) {
        notify.success("Documento verificado e íntegro.");
      } else {
        notify.error(res.mensaje || "El archivo no coincide con ningún certificado original.");
      }
    } catch (err: any) {
      console.error("Error al validar archivo:", err);
      notify.error(err, "Error al procesar el archivo PDF.");
      setResult({
        valido: false,
        mensaje: err?.message || "Error al procesar el archivo PDF.",
        estado: "ALTERADO_O_NO_REGISTRADO",
      });
    } finally {
      setLoading(false);
    }
  };

  const handleCopyHash = () => {
    if (result?.hashSha256) {
      navigator.clipboard.writeText(result.hashSha256);
      setCopiedHash(true);
      notify.success("Hash SHA-256 copiado al portapapeles.");
      setTimeout(() => setCopiedHash(false), 2500);
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900 flex flex-col font-sans">
      {/* Top Header */}
      <header className="bg-white border-b border-slate-200 sticky top-0 z-30 shadow-xs">
        <div className="max-w-5xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-9 h-9 rounded-xl bg-gradient-to-tr from-blue-700 to-indigo-600 flex items-center justify-center text-white shadow-md shadow-blue-500/20">
              <ShieldCheck size={20} />
            </div>
            <div>
              <div className="flex items-center gap-1.5">
                <span className="font-black text-base tracking-tight text-slate-900">SafeMining</span>
                <span className="text-[10px] font-bold px-1.5 py-0.5 rounded bg-blue-100 text-blue-700 tracking-wider uppercase">VR</span>
              </div>
              <p className="text-[11px] text-slate-500 leading-none">Verificación Oficial de Certificados y Firmas</p>
            </div>
          </div>

          <div className="flex items-center gap-3">
            <Link
              to="/login"
              className="text-xs font-semibold text-slate-600 hover:text-blue-600 transition-colors flex items-center gap-1.5 py-1.5 px-3 rounded-lg hover:bg-slate-100"
            >
              <ArrowLeft size={14} /> Ir al Sistema
            </Link>
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="flex-1 max-w-4xl w-full mx-auto px-4 sm:px-6 py-8 sm:py-12">
        {/* Hero title */}
        <div className="text-center max-w-2xl mx-auto mb-8 space-y-2">
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-blue-50 border border-blue-200 text-blue-700 text-xs font-semibold shadow-xs">
            <Lock size={12} className="text-blue-600" />
            <span>Sistema Criptográfico de Trazabilidad e Integridad</span>
          </div>
          <h1 className="text-2xl sm:text-3xl font-extrabold tracking-tight text-slate-900">
            Validador de Certificados y Firmas Digitales
          </h1>
          <p className="text-sm text-slate-600">
            Consulta en tiempo real la autenticidad, vigencia y firmas electrónicas de los certificados de capacitación emitidos por la plataforma SafeMining VR.
          </p>
        </div>

        {/* Verification Card Box */}
        <div className="bg-white rounded-2xl border border-slate-200 shadow-sm p-6 sm:p-8 mb-8">
          {/* Tabs switch */}
          <div className="flex border-b border-slate-200 mb-6 gap-6">
            <button
              onClick={() => setActiveTab("codigo")}
              className={`pb-3 text-sm font-semibold transition-all relative flex items-center gap-2 ${
                activeTab === "codigo"
                  ? "text-blue-600 border-b-2 border-blue-600"
                  : "text-slate-500 hover:text-slate-800"
              }`}
            >
              <Search size={16} />
              Buscar por Código
            </button>
            <button
              onClick={() => setActiveTab("archivo")}
              className={`pb-3 text-sm font-semibold transition-all relative flex items-center gap-2 ${
                activeTab === "archivo"
                  ? "text-blue-600 border-b-2 border-blue-600"
                  : "text-slate-500 hover:text-slate-800"
              }`}
            >
              <FileCheck2 size={16} />
              Cotejar Archivo PDF (Hash SHA-256)
            </button>
          </div>

          {/* Tab 1: By Code */}
          {activeTab === "codigo" && (
            <div className="space-y-4">
              <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider">
                Código de Verificación Impreso en el Certificado
              </label>
              <div className="flex flex-col sm:flex-row gap-3">
                <div className="relative flex-1">
                  <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-400">
                    <Search size={18} />
                  </div>
                  <input
                    type="text"
                    value={codigoInput}
                    onChange={(e) => setCodigoInput(e.target.value.toUpperCase())}
                    onKeyDown={(e) => e.key === "Enter" && handleValidarCodigo()}
                    placeholder="Ej. SMVR-CERT-012345-6789"
                    className="w-full pl-10 pr-4 py-3 rounded-xl border border-slate-200 text-sm font-mono tracking-wide uppercase outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100 transition-all bg-slate-50/50"
                  />
                </div>
                <button
                  onClick={() => handleValidarCodigo()}
                  disabled={loading}
                  className="px-6 py-3 rounded-xl bg-blue-600 hover:bg-blue-700 text-white font-semibold text-sm shadow-md shadow-blue-500/20 transition-all flex items-center justify-center gap-2 disabled:opacity-60 shrink-0"
                >
                  {loading ? (
                    <>
                      <Loader2 size={16} className="animate-spin" /> Verificando...
                    </>
                  ) : (
                    <>
                      <ShieldCheck size={16} /> Validar Código
                    </>
                  )}
                </button>
              </div>
              <p className="text-xs text-slate-500">
                Puedes ingresar el código completo con prefijo o sólo los números (ej: <code>SMVR-CERT-000000-0000</code>).
              </p>
            </div>
          )}

          {/* Tab 2: By File */}
          {activeTab === "archivo" && (
            <div className="space-y-4">
              <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider">
                Subir Certificado PDF Original para Cotejo Criptográfico
              </label>
              <div className="border-2 border-dashed border-slate-300 rounded-2xl p-6 text-center hover:border-blue-400 transition-colors bg-slate-50/40">
                <input
                  type="file"
                  id="pdfFileInput"
                  accept="application/pdf"
                  onChange={handleFileChange}
                  className="hidden"
                />
                <label
                  htmlFor="pdfFileInput"
                  className="cursor-pointer flex flex-col items-center justify-center space-y-2"
                >
                  <div className="w-12 h-12 rounded-full bg-blue-50 text-blue-600 flex items-center justify-center">
                    <Upload size={22} />
                  </div>
                  <span className="text-sm font-semibold text-slate-800">
                    {selectedFile ? selectedFile.name : "Seleccionar o arrastrar archivo PDF del certificado"}
                  </span>
                  <span className="text-xs text-slate-500">
                    {selectedFile
                      ? `Tamaño: ${(selectedFile.size / 1024).toFixed(1)} KB`
                      : "El sistema calculará su hash criptográfico SHA-256 para verificar que no haya sido adulterado"}
                  </span>
                </label>
              </div>

              {/* Aviso explicativo para capturas o impresiones */}
              <div className="flex items-start gap-3 p-3.5 rounded-xl bg-amber-50/80 border border-amber-200 text-amber-900 text-xs leading-relaxed">
                <AlertCircle size={16} className="text-amber-600 shrink-0 mt-0.5" />
                <div>
                  <span className="font-bold">¿Tienes una captura de pantalla, imagen o copia en papel?</span>
                  <p className="mt-0.5 text-amber-800">
                    El cotejo de archivo requiere el archivo PDF original emitido. Si posees una captura o fotografía, su estructura de bytes cambia; utiliza la pestaña <strong>"Buscar por Código"</strong> o escanea el <strong>Código QR</strong> del certificado para autenticarlo directamente con la base de datos oficial.
                  </p>
                </div>
              </div>

              <div className="flex justify-end">
                <button
                  onClick={handleValidarArchivo}
                  disabled={!selectedFile || loading}
                  className="px-6 py-2.5 rounded-xl bg-blue-600 hover:bg-blue-700 text-white font-semibold text-sm shadow-md shadow-blue-500/20 transition-all flex items-center gap-2 disabled:opacity-50"
                >
                  {loading ? (
                    <>
                      <Loader2 size={16} className="animate-spin" /> Analizando documento...
                    </>
                  ) : (
                    <>
                      <FileCheck2 size={16} /> Cotejar Integridad
                    </>
                  )}
                </button>
              </div>
            </div>
          )}
        </div>

        {/* Loading Spinner */}
        {loading && (
          <div className="bg-white rounded-2xl border border-slate-200 p-12 text-center space-y-3 shadow-xs">
            <Loader2 size={36} className="animate-spin text-blue-600 mx-auto" />
            <p className="text-sm font-semibold text-slate-800">Verificando autenticidad en los registros oficiales...</p>
            <p className="text-xs text-slate-500">Comprobando claves de validación, firmas y sellos criptográficos.</p>
          </div>
        )}

        {/* Verification Result */}
        {!loading && searched && result && (
          <div className="animate-in fade-in duration-300 space-y-6">
            {result.valido ? (
              /* VALID CARD */
              <div className="bg-white rounded-2xl border-2 border-emerald-500/80 shadow-xl overflow-hidden">
                {/* Banner Header */}
                <div className="bg-gradient-to-r from-emerald-600 to-teal-600 text-white p-6 sm:p-7 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                  <div className="flex items-center gap-4">
                    <div className="w-14 h-14 rounded-2xl bg-white/20 backdrop-blur-md flex items-center justify-center shrink-0 border border-white/30 shadow-inner">
                      <ShieldCheck size={32} className="text-white" />
                    </div>
                    <div>
                      <div className="flex items-center gap-2 mb-1">
                        <span className="text-xs font-bold uppercase tracking-wider px-2 py-0.5 rounded-full bg-emerald-400/30 border border-emerald-300/40 text-emerald-100">
                          {result.estado || "VÁLIDO Y VIGENTE"}
                        </span>
                        <span className="text-xs text-emerald-100">● Registro Oficial</span>
                      </div>
                      <h2 className="text-xl sm:text-2xl font-black tracking-tight">
                        Certificado Auténtico y Verificado
                      </h2>
                      <p className="text-xs text-emerald-100/90 mt-0.5">
                        {result.metodoSeguridad || "Acreditación oficial emitida en plataforma SafeMining VR"}
                      </p>
                    </div>
                  </div>

                  <div className="text-left sm:text-right bg-white/10 sm:bg-transparent p-3 sm:p-0 rounded-xl">
                    <span className="text-[11px] uppercase tracking-wider text-emerald-200 block">Código Oficial</span>
                    <span className="font-mono text-base font-extrabold tracking-wide text-white">
                      {result.codigoValidacion}
                    </span>
                  </div>
                </div>

                {/* Details Body */}
                <div className="p-6 sm:p-8 space-y-8">
                  {/* Participant & Program Grid */}
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                    <div className="p-5 rounded-2xl bg-slate-50 border border-slate-200 space-y-3">
                      <div className="flex items-center gap-2 text-xs font-bold text-slate-500 uppercase tracking-wider">
                        <User size={15} className="text-blue-600" />
                        Participante Acreditado
                      </div>
                      <div>
                        <p className="text-lg font-bold text-slate-900">{result.nombreEmpleado}</p>
                        <p className="text-xs text-slate-500 mt-0.5">
                          Empresa: <strong className="text-slate-700">{result.nombreEmpresa}</strong>
                        </p>
                      </div>
                    </div>

                    <div className="p-5 rounded-2xl bg-slate-50 border border-slate-200 space-y-3">
                      <div className="flex items-center gap-2 text-xs font-bold text-slate-500 uppercase tracking-wider">
                        <Award size={15} className="text-blue-600" />
                        Programa / Curso Aprobado
                      </div>
                      <div>
                        <p className="text-lg font-bold text-slate-900">{result.nombrePrograma}</p>
                        <div className="flex items-center gap-3 mt-1 text-xs text-slate-600">
                          <span className="flex items-center gap-1 font-semibold text-emerald-700">
                            Calificación: {result.notaFinal !== undefined ? `${result.notaFinal.toFixed(1)}/100` : "Aprobado"}
                          </span>
                          <span>•</span>
                          <span className="flex items-center gap-1 text-slate-500">
                            <Calendar size={12} /> {result.fechaEmision}
                          </span>
                        </div>
                      </div>
                    </div>
                  </div>

                  {/* Section: Validated Signatures */}
                  <div className="space-y-4">
                    <div className="flex items-center justify-between border-b border-slate-200 pb-2">
                      <h3 className="text-sm font-bold text-slate-900 flex items-center gap-2">
                        <FileCheck2 size={18} className="text-blue-600" />
                        Firmas Electrónicas Institucionales Avaladas
                      </h3>
                      <span className="text-xs font-semibold px-2 py-0.5 rounded-full bg-blue-50 text-blue-700 border border-blue-200">
                        {result.firmantes?.length || 2} Firmas Registradas
                      </span>
                    </div>

                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                      {result.firmantes?.map((firmante, idx) => (
                        <div
                          key={idx}
                          className="p-4 rounded-xl border border-slate-200 bg-white shadow-xs flex items-start gap-3 hover:border-slate-300 transition-colors"
                        >
                          <div className="w-10 h-10 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center shrink-0 border border-emerald-200">
                            <Check size={20} className="stroke-[2.5]" />
                          </div>
                          <div className="flex-1 min-w-0">
                            <div className="flex items-center gap-2">
                              <p className="text-sm font-bold text-slate-900 truncate">{firmante.nombre}</p>
                            </div>
                            <p className="text-xs text-slate-600 mt-0.5 truncate">{firmante.cargo}</p>
                            <span className="inline-flex items-center gap-1 mt-2 text-[11px] font-semibold text-emerald-700 bg-emerald-50 px-2 py-0.5 rounded-md border border-emerald-200">
                              <Sparkles size={11} /> {firmante.estadoFirma || "Firma Electrónica Validada"}
                            </span>
                          </div>
                        </div>
                      ))}
                    </div>
                  </div>

                  {/* Section: Cryptographic Proof (SHA-256) */}
                  {result.hashSha256 && (
                    <div className="p-4 rounded-xl bg-slate-900 text-slate-100 space-y-2">
                      <div className="flex items-center justify-between">
                        <div className="flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-slate-300">
                          <Lock size={13} className="text-blue-400" />
                          Huella Criptográfica del Documento (SHA-256)
                        </div>
                        <button
                          onClick={handleCopyHash}
                          className="text-xs font-semibold px-2.5 py-1 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-200 border border-slate-700 flex items-center gap-1.5 transition-colors"
                        >
                          {copiedHash ? <Check size={13} className="text-emerald-400" /> : <Copy size={13} />}
                          {copiedHash ? "Copiado" : "Copiar Hash"}
                        </button>
                      </div>
                      <p className="font-mono text-xs text-emerald-400 break-all bg-slate-950/80 p-2.5 rounded-lg border border-slate-800 selection:bg-emerald-900">
                        {result.hashSha256}
                      </p>
                      <p className="text-[11px] text-slate-400 leading-relaxed">
                        Este identificador criptográfico único de 256 bits garantiza la integridad absoluta del documento digital contra cualquier intento de adulteración o manipulación posterior a su emisión.
                      </p>
                    </div>
                  )}
                </div>
              </div>
            ) : (
              /* INVALID / NOT FOUND CARD */
              <div className="bg-white rounded-2xl border-2 border-red-200 shadow-xl overflow-hidden p-8 text-center space-y-4">
                <div className="w-16 h-16 rounded-full bg-red-50 text-red-500 border border-red-200 flex items-center justify-center mx-auto">
                  <AlertCircle size={32} />
                </div>
                <div className="max-w-md mx-auto space-y-2">
                  <h3 className="text-xl font-bold text-slate-900">Certificado No Encontrado o No Válido</h3>
                  <p className="text-sm text-slate-600">
                    {result.mensaje || "No se ha encontrado un certificado válido que corresponda a los datos o archivo ingresados."}
                  </p>
                </div>
                <div className="pt-2">
                  <button
                    onClick={() => {
                      setSearched(false);
                      setResult(null);
                    }}
                    className="px-5 py-2 rounded-xl border border-slate-300 text-xs font-bold text-slate-700 hover:bg-slate-50 transition-colors"
                  >
                    Intentar con otro código
                  </button>
                </div>
              </div>
            )}
          </div>
        )}
      </main>

      {/* Footer */}
      <footer className="border-t border-slate-200 bg-white py-6 text-center text-xs text-slate-500">
        <div className="max-w-5xl mx-auto px-4 flex flex-col sm:flex-row items-center justify-between gap-2">
          <span>SafeMining VR © {new Date().getFullYear()} — Plataforma de Entrenamiento y Validación de Competencias Mineras</span>
          <span className="font-mono text-[11px] text-slate-400">Seguridad Criptográfica SHA-256</span>
        </div>
      </footer>
    </div>
  );
}
