import React, { useRef, useState, useEffect, useCallback } from "react";
import {
  Feather,
  Undo2,
  Trash2,
  Check,
  X,
  Palette,
} from "lucide-react";

interface SignaturePadModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSave: (signatureBase64: string) => void;
  title?: string;
  subtitle?: string;
}

interface StrokePoint {
  x: number;
  y: number;
  time: number;
  width: number;
}

const INK_COLORS = [
  { id: "navy", name: "Azul Notarial", value: "#0F2942" },
  { id: "blue", name: "Azul Clásico", value: "#1D4ED8" },
  { id: "black", name: "Negro Carbón", value: "#111827" },
];

const STROKE_WIDTHS = [
  { id: "fine", name: "Fino", value: 2.2 },
  { id: "normal", name: "Normal", value: 3.4 },
  { id: "bold", name: "Grueso", value: 4.8 },
];

export function SignaturePadModal({
  isOpen,
  onClose,
  onSave,
  title = "Dibujar Firma Digitalizada",
  subtitle = "Traza tu firma a mano alzada con el mouse, panel táctil o tu dedo.",
}: SignaturePadModalProps) {
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const [isDrawing, setIsDrawing] = useState(false);
  const [hasDrawn, setHasDrawn] = useState(false);

  // Configuraciones de estilo
  const [color, setColor] = useState(INK_COLORS[0].value);
  const [strokeWidth, setStrokeWidth] = useState(STROKE_WIDTHS[1].value);

  // Pila de historial para permitir Deshacer (Undo) trazo por trazo
  const historyRef = useRef<ImageData[]>([]);
  const [historyCount, setHistoryCount] = useState(0);

  // Referencias para el trazador natural Catmull-Rom con atenuación de temblores
  const pointsRef = useRef<StrokePoint[]>([]);
  const lastVelocityRef = useRef<number>(0);
  const lastWidthRef = useRef<number>(strokeWidth);

  // Inicializar y escalar canvas para pantallas Retina / High-DPI
  const initCanvas = useCallback(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;

    const ctx = canvas.getContext("2d", { willReadFrequently: true });
    if (!ctx) return;

    const rect = canvas.getBoundingClientRect();
    const dpr = window.devicePixelRatio || 1;

    canvas.width = Math.round(rect.width * dpr);
    canvas.height = Math.round(rect.height * dpr);

    ctx.scale(dpr, dpr);
    ctx.lineCap = "round";
    ctx.lineJoin = "round";
    ctx.clearRect(0, 0, rect.width, rect.height);

    historyRef.current = [];
    setHistoryCount(0);
    setHasDrawn(false);
    pointsRef.current = [];
  }, []);

  useEffect(() => {
    if (isOpen) {
      const timer = setTimeout(() => {
        initCanvas();
      }, 60);
      return () => clearTimeout(timer);
    }
  }, [isOpen, initCanvas]);

  const getCanvasCoords = (e: React.PointerEvent<HTMLCanvasElement>) => {
    const canvas = canvasRef.current;
    if (!canvas) return { x: 0, y: 0, pressure: 0.5 };
    const rect = canvas.getBoundingClientRect();
    return {
      x: e.clientX - rect.left,
      y: e.clientY - rect.top,
      pressure: e.pressure > 0 ? e.pressure : 0.5,
    };
  };

  /**
   * Dibuja una curva cúbica Bézier subdividida con círculos superpuestos continuos.
   * La transición entre w0 y w1 es gradual y suave, emulando la fluidez natural
   * de tinta líquida sin producir jamás cortes, aristas ni abultamientos bruscos.
   */
  const drawCubicBezierSegment = useCallback(
    (
      ctx: CanvasRenderingContext2D,
      p0: { x: number; y: number },
      c1: { x: number; y: number },
      c2: { x: number; y: number },
      p1: { x: number; y: number },
      w0: number,
      w1: number,
      inkColor: string
    ) => {
      const dx0 = c1.x - p0.x;
      const dy0 = c1.y - p0.y;
      const dx1 = c2.x - c1.x;
      const dy1 = c2.y - c1.y;
      const dx2 = p1.x - c2.x;
      const dy2 = p1.y - c2.y;
      const approxLength =
        Math.hypot(dx0, dy0) + Math.hypot(dx1, dy1) + Math.hypot(dx2, dy2);

      // Paso fino de muestreo para garantizar cobertura continua
      const steps = Math.max(3, Math.min(70, Math.ceil(approxLength / 1.4)));
      ctx.fillStyle = inkColor;

      for (let i = 0; i <= steps; i++) {
        const t = i / steps;
        const invT = 1 - t;

        // Fórmula canónica Bézier cúbica: (1-t)^3*P0 + 3(1-t)^2*t*C1 + 3(1-t)t^2*C2 + t^3*P1
        const x =
          invT * invT * invT * p0.x +
          3 * invT * invT * t * c1.x +
          3 * invT * t * t * c2.x +
          t * t * t * p1.x;
        const y =
          invT * invT * invT * p0.y +
          3 * invT * invT * t * c1.y +
          3 * invT * t * t * c2.y +
          t * t * t * p1.y;

        const w = w0 + (w1 - w0) * t;

        ctx.beginPath();
        ctx.arc(x, y, Math.max(0.4, w / 2), 0, Math.PI * 2);
        ctx.fill();
      }
    },
    []
  );

  const startDrawing = (e: React.PointerEvent<HTMLCanvasElement>) => {
    e.preventDefault();
    const canvas = canvasRef.current;
    if (!canvas) return;

    const ctx = canvas.getContext("2d", { willReadFrequently: true });
    if (!ctx) return;

    // Guardar snapshot para Deshacer
    try {
      const snapshot = ctx.getImageData(0, 0, canvas.width, canvas.height);
      historyRef.current.push(snapshot);
      if (historyRef.current.length > 25) {
        historyRef.current.shift();
      }
      setHistoryCount(historyRef.current.length);
    } catch (err) {
      // Ignorar si el contexto no permite readback
    }

    canvas.setPointerCapture(e.pointerId);
    const coords = getCanvasCoords(e);
    const now = performance.now();

    setIsDrawing(true);
    setHasDrawn(true);

    const initialPoint: StrokePoint = {
      x: coords.x,
      y: coords.y,
      time: now,
      width: strokeWidth,
    };

    pointsRef.current = [initialPoint];
    lastVelocityRef.current = 0;
    lastWidthRef.current = strokeWidth;

    // Punto suave en el inicio (para toques o puntos en las 'i' y tildes)
    ctx.fillStyle = color;
    ctx.beginPath();
    ctx.arc(coords.x, coords.y, strokeWidth / 2, 0, Math.PI * 2);
    ctx.fill();
  };

  const draw = (e: React.PointerEvent<HTMLCanvasElement>) => {
    if (!isDrawing) return;
    e.preventDefault();

    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext("2d");
    if (!ctx) return;

    const nativeEv = e.nativeEvent as any;
    const coalescedEvents: Array<{ clientX: number; clientY: number; pressure?: number }> =
      nativeEv && typeof nativeEv.getCoalescedEvents === "function"
        ? nativeEv.getCoalescedEvents()
        : [e];

    for (const ev of coalescedEvents) {
      const rect = canvas.getBoundingClientRect();
      const rawX = ev.clientX - rect.left;
      const rawY = ev.clientY - rect.top;
      const pressure = typeof ev.pressure === "number" && ev.pressure > 0 ? ev.pressure : 0.5;
      const now = performance.now();

      const lastPoint = pointsRef.current[pointsRef.current.length - 1];
      if (!lastPoint) continue;

      const dx = rawX - lastPoint.x;
      const dy = rawY - lastPoint.y;
      const dist = Math.hypot(dx, dy);

      // 1. Filtro automático de micro-vibración: elimina temblores del mouse (< 2.2px)
      if (dist < 2.2) continue;

      // 2. Filtro suave de posición (amortigua sacudidas bruscas de la mano)
      const smoothedX = lastPoint.x + dx * 0.75;
      const smoothedY = lastPoint.y + dy * 0.75;

      const dt = Math.max(1, now - lastPoint.time);
      const vRaw = dist / dt; // velocidad en px/ms
      // Filtro pasa-bajos de velocidad para evitar saltos de grosor
      const v = 0.55 * vRaw + 0.45 * lastVelocityRef.current;
      lastVelocityRef.current = v;

      // 3. Modulación de grosor orgánica tipo pluma a tinta:
      // Trazos pausados/firmes = ligeramente más anchos y entintados (hasta 1.30x)
      // Trazos rápidos/florituras = se afinan suavemente (hasta 0.60x)
      const minW = strokeWidth * 0.60;
      const maxW = strokeWidth * 1.30;
      // Proporción suave dependiente de la velocidad
      const targetW = Math.max(minW, Math.min(maxW, maxW - v * (strokeWidth * 0.22)));

      // Sensibilidad si hay lápiz óptico con presión real
      const finalTargetW = pressure !== 0.5 ? targetW * (0.6 + pressure * 0.8) : targetW;
      const smoothedWidth = 0.68 * lastWidthRef.current + 0.32 * finalTargetW;
      lastWidthRef.current = smoothedWidth;

      const newPoint: StrokePoint = {
        x: smoothedX,
        y: smoothedY,
        time: now,
        width: smoothedWidth,
      };

      pointsRef.current.push(newPoint);

      // 4. Interpolación Catmull-Rom a Curva Cúbica Bézier
      // Genera tangentes matemáticamente continuas (C1), garantizando curvas 100% redondeadas sin esquinas
      if (pointsRef.current.length === 4) {
        const p0 = pointsRef.current[0];
        const p1 = pointsRef.current[1];
        const p2 = pointsRef.current[2];
        const p3 = pointsRef.current[3];

        const c1 = {
          x: p1.x + (p2.x - p0.x) / 6,
          y: p1.y + (p2.y - p0.y) / 6,
        };
        const c2 = {
          x: p2.x - (p3.x - p1.x) / 6,
          y: p2.y - (p3.y - p1.y) / 6,
        };

        drawCubicBezierSegment(ctx, p1, c1, c2, p2, p1.width, p2.width, color);

        // Avanzar la ventana deslizante
        pointsRef.current.shift();
      }
    }
  };

  const stopDrawing = (e: React.PointerEvent<HTMLCanvasElement>) => {
    if (!isDrawing) return;
    setIsDrawing(false);

    const canvas = canvasRef.current;
    const ctx = canvas?.getContext("2d");

    if (canvas && ctx) {
      // Conectar tramo final con suavidad
      if (pointsRef.current.length === 3) {
        const p0 = pointsRef.current[0];
        const p1 = pointsRef.current[1];
        const p2 = pointsRef.current[2];
        const c1 = {
          x: p1.x + (p2.x - p0.x) / 6,
          y: p1.y + (p2.y - p0.y) / 6,
        };
        const c2 = {
          x: p2.x - (p2.x - p1.x) / 6,
          y: p2.y - (p2.y - p1.y) / 6,
        };
        drawCubicBezierSegment(ctx, p1, c1, c2, p2, p1.width, p2.width, color);
      } else if (pointsRef.current.length === 2) {
        const p0 = pointsRef.current[0];
        const p1 = pointsRef.current[1];
        drawCubicBezierSegment(ctx, p0, p0, p1, p1, p0.width, p1.width, color);
      }
    }

    pointsRef.current = [];

    if (canvas && canvas.hasPointerCapture(e.pointerId)) {
      canvas.releasePointerCapture(e.pointerId);
    }
  };

  /**
   * Deshacer el último trazo dibujado
   */
  const handleUndo = () => {
    const canvas = canvasRef.current;
    if (!canvas || historyRef.current.length === 0) return;

    const ctx = canvas.getContext("2d");
    if (!ctx) return;

    const lastState = historyRef.current.pop();
    setHistoryCount(historyRef.current.length);

    if (lastState) {
      ctx.putImageData(lastState, 0, 0);
    }

    if (historyRef.current.length === 0) {
      setHasDrawn(false);
    }
  };

  /**
   * Limpiar por completo el lienzo
   */
  const handleClear = () => {
    initCanvas();
  };

  /**
   * Recorta los márgenes transparentes vacíos antes de exportar
   */
  const cropSignature = (sourceCanvas: HTMLCanvasElement): string => {
    const ctx = sourceCanvas.getContext("2d");
    if (!ctx) return sourceCanvas.toDataURL("image/png");

    const w = sourceCanvas.width;
    const h = sourceCanvas.height;
    const imgData = ctx.getImageData(0, 0, w, h);
    const data = imgData.data;

    let minX = w,
      minY = h,
      maxX = 0,
      maxY = 0;
    let found = false;

    for (let y = 0; y < h; y++) {
      for (let x = 0; x < w; x++) {
        const alpha = data[(y * w + x) * 4 + 3];
        if (alpha > 8) {
          found = true;
          if (x < minX) minX = x;
          if (x > maxX) maxX = x;
          if (y < minY) minY = y;
          if (y > maxY) maxY = y;
        }
      }
    }

    if (!found) {
      return sourceCanvas.toDataURL("image/png");
    }

    const padding = 18;
    const cropX = Math.max(0, minX - padding);
    const cropY = Math.max(0, minY - padding);
    const cropW = Math.min(w - cropX, maxX - minX + padding * 2);
    const cropH = Math.min(h - cropY, maxY - minY + padding * 2);

    const tempCanvas = document.createElement("canvas");
    tempCanvas.width = cropW;
    tempCanvas.height = cropH;
    const tempCtx = tempCanvas.getContext("2d");
    if (!tempCtx) return sourceCanvas.toDataURL("image/png");

    tempCtx.drawImage(
      sourceCanvas,
      cropX,
      cropY,
      cropW,
      cropH,
      0,
      0,
      cropW,
      cropH
    );

    return tempCanvas.toDataURL("image/png");
  };

  const handleConfirm = () => {
    const canvas = canvasRef.current;
    if (!canvas || !hasDrawn) return;

    const croppedBase64 = cropSignature(canvas);
    onSave(croppedBase64);
    onClose();
  };

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm animate-in fade-in duration-200">
      <div className="bg-white dark:bg-gray-800 rounded-2xl shadow-2xl max-w-xl w-full border border-gray-200 dark:border-gray-700 overflow-hidden flex flex-col max-h-[92vh]">
        {/* Cabecera del modal */}
        <div className="p-4 sm:p-5 border-b border-gray-100 dark:border-gray-700/60 flex items-center justify-between shrink-0">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-purple-50 dark:bg-purple-900/30 text-purple-600 dark:text-purple-400 flex items-center justify-center shrink-0 shadow-xs">
              <Feather className="w-5 h-5" />
            </div>
            <div>
              <h3 className="font-bold text-base text-gray-900 dark:text-white flex items-center gap-2">
                {title}
              </h3>
              <p className="text-xs text-gray-500 dark:text-gray-400 mt-0.5">
                {subtitle}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="p-2 text-gray-400 hover:text-gray-600 dark:hover:text-gray-200 rounded-lg hover:bg-gray-100 dark:hover:bg-gray-700 transition-colors cursor-pointer"
            title="Cerrar"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Área del lienzo interactivo */}
        <div className="p-4 sm:p-5 space-y-3.5 overflow-y-auto flex-1">
          <div className="relative rounded-xl border-2 border-dashed border-gray-300 dark:border-gray-600 bg-white overflow-hidden shadow-inner cursor-crosshair">
            <canvas
              ref={canvasRef}
              onPointerDown={startDrawing}
              onPointerMove={draw}
              onPointerUp={stopDrawing}
              onPointerCancel={stopDrawing}
              className="w-full h-56 touch-none block"
              style={{ touchAction: "none" }}
            />

            {/* Línea de guía visual de firma */}
            <div className="absolute left-10 right-10 bottom-12 border-b border-gray-300/80 pointer-events-none flex items-center justify-between text-[10px] text-gray-400 select-none pb-0.5">
              <span>Línea base de firma</span>
              <span className="text-[13px]">✍️</span>
            </div>

            {!hasDrawn && (
              <div className="absolute inset-0 flex flex-col items-center justify-center pointer-events-none text-gray-400 dark:text-gray-400 text-xs font-medium space-y-1">
                <span>Traza tu firma en este recuadro</span>
              </div>
            )}
          </div>

          {/* Barra de herramientas / Ajustes de trazo */}
          <div className="flex flex-wrap items-center justify-between gap-3 text-xs pt-1">
            <div className="flex items-center gap-3">
              {/* Selector de color */}
              <div className="flex items-center gap-1.5">
                <span className="text-gray-500 dark:text-gray-400 flex items-center gap-1 font-medium text-[11px]">
                  <Palette className="w-3.5 h-3.5" /> Tinta:
                </span>
                <div className="flex items-center gap-1.5">
                  {INK_COLORS.map((c) => (
                    <button
                      key={c.id}
                      type="button"
                      onClick={() => setColor(c.value)}
                      className={`w-5 h-5 rounded-full border-2 transition-transform cursor-pointer ${
                        color === c.value
                          ? "scale-115 border-purple-500 ring-2 ring-purple-500/20"
                          : "border-transparent hover:scale-105"
                      }`}
                      style={{ backgroundColor: c.value }}
                      title={c.name}
                    />
                  ))}
                </div>
              </div>

              {/* Selector de grosor base */}
              <div className="flex items-center gap-1 bg-gray-100 dark:bg-gray-700/60 p-0.5 rounded-lg">
                {STROKE_WIDTHS.map((sw) => (
                  <button
                    key={sw.id}
                    type="button"
                    onClick={() => setStrokeWidth(sw.value)}
                    className={`px-2.5 py-0.5 rounded text-[11px] font-medium transition-colors cursor-pointer ${
                      strokeWidth === sw.value
                        ? "bg-white dark:bg-gray-600 text-gray-900 dark:text-white shadow-xs font-semibold"
                        : "text-gray-600 dark:text-gray-400 hover:text-gray-900 dark:hover:text-white"
                    }`}
                  >
                    {sw.name}
                  </button>
                ))}
              </div>
            </div>

            {/* Acciones de edición: Deshacer y Limpiar */}
            <div className="flex items-center gap-1.5">
              <button
                type="button"
                onClick={handleUndo}
                disabled={historyCount === 0}
                className="inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-medium text-gray-600 dark:text-gray-300 hover:text-gray-900 dark:hover:text-white hover:bg-gray-100 dark:hover:bg-gray-700 rounded-lg transition-colors disabled:opacity-35 disabled:hover:bg-transparent cursor-pointer disabled:cursor-not-allowed"
                title="Deshacer el último trazo"
              >
                <Undo2 className="w-3.5 h-3.5" />
                <span>Deshacer</span>
              </button>

              <button
                type="button"
                onClick={handleClear}
                disabled={!hasDrawn}
                className="inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-medium text-gray-600 dark:text-gray-300 hover:text-rose-600 dark:hover:text-rose-400 hover:bg-rose-50 dark:hover:bg-rose-950/20 rounded-lg transition-colors disabled:opacity-35 disabled:hover:bg-transparent disabled:hover:text-gray-600 cursor-pointer disabled:cursor-not-allowed"
                title="Borrar todo el lienzo"
              >
                <Trash2 className="w-3.5 h-3.5" />
                <span>Limpiar</span>
              </button>
            </div>
          </div>
        </div>

        {/* Footer con botones de confirmación */}
        <div className="p-4 bg-gray-50 dark:bg-gray-800/60 border-t border-gray-100 dark:border-gray-700/60 flex items-center justify-end gap-3 shrink-0">
          <button
            type="button"
            onClick={onClose}
            className="px-4 py-2 text-xs font-semibold text-gray-700 dark:text-gray-300 bg-white dark:bg-gray-700 border border-gray-300 dark:border-gray-600 hover:bg-gray-50 dark:hover:bg-gray-600 rounded-xl transition-colors shadow-xs cursor-pointer"
          >
            Cancelar
          </button>
          <button
            type="button"
            onClick={handleConfirm}
            disabled={!hasDrawn}
            className="inline-flex items-center gap-2 px-5 py-2 text-xs font-semibold text-white bg-purple-600 hover:bg-purple-700 disabled:opacity-40 rounded-xl transition-all shadow-xs cursor-pointer disabled:cursor-not-allowed"
          >
            <Check className="w-4 h-4" />
            Aplicar Firma
          </button>
        </div>
      </div>
    </div>
  );
}
