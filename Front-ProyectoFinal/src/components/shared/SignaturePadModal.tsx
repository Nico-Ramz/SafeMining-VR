import React, { useRef, useState, useEffect, useCallback } from "react";
import { PenTool, RotateCcw, Check, X, Palette, Sparkles } from "lucide-react";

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
}

const INK_COLORS = [
  { id: "navy", name: "Azul Notarial", value: "#0F2942" },
  { id: "blue", name: "Azul Clásico", value: "#1D4ED8" },
  { id: "black", name: "Negro Carbón", value: "#111827" },
];

const STROKE_WIDTHS = [
  { id: "fine", name: "Fino", value: 2 },
  { id: "normal", name: "Normal", value: 3 },
  { id: "bold", name: "Grueso", value: 4.5 },
];

const SMOOTHING_OPTIONS = [
  { id: "standard", name: "Estándar", alpha: 0.55, minDist: 2.0 },
  { id: "high", name: "Anti-temblor ✨", alpha: 0.32, minDist: 3.2 },
];

export function SignaturePadModal({
  isOpen,
  onClose,
  onSave,
  title = "Dibujar Firma Digitalizada",
  subtitle = "Usa el mouse, panel táctil o tu dedo para trazar tu firma manuscrita.",
}: SignaturePadModalProps) {
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const [isDrawing, setIsDrawing] = useState(false);
  const [hasDrawn, setHasDrawn] = useState(false);
  const [color, setColor] = useState(INK_COLORS[0].value);
  const [strokeWidth, setStrokeWidth] = useState(STROKE_WIDTHS[1].value);
  const [smoothingLevel, setSmoothingLevel] = useState<"standard" | "high">("high");

  // Referencias para el algoritmo de estabilización y curvas Bézier suaves
  const lastSmoothedRef = useRef<{ x: number; y: number } | null>(null);
  const prevMidRef = useRef<{ x: number; y: number } | null>(null);
  const pointsRef = useRef<StrokePoint[]>([]);
  const currentWidthRef = useRef<number>(strokeWidth);

  // Inicializar y escalar canvas para pantallas Retina / High-DPI
  const initCanvas = useCallback(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;

    const ctx = canvas.getContext("2d");
    if (!ctx) return;

    const rect = canvas.getBoundingClientRect();
    const dpr = window.devicePixelRatio || 1;

    canvas.width = rect.width * dpr;
    canvas.height = rect.height * dpr;

    ctx.scale(dpr, dpr);
    ctx.lineCap = "round";
    ctx.lineJoin = "round";
    ctx.strokeStyle = color;
    ctx.lineWidth = strokeWidth;

    // Limpiar con fondo 100% transparente
    ctx.clearRect(0, 0, rect.width, rect.height);
    setHasDrawn(false);
  }, [color, strokeWidth]);

  useEffect(() => {
    if (isOpen) {
      // Retraso para esperar que el modal renderice en el DOM y tenga dimensiones
      const timer = setTimeout(() => {
        initCanvas();
      }, 50);
      return () => clearTimeout(timer);
    }
  }, [isOpen, initCanvas]);

  const getCanvasCoords = (e: React.PointerEvent<HTMLCanvasElement>) => {
    const canvas = canvasRef.current;
    if (!canvas) return { x: 0, y: 0 };
    const rect = canvas.getBoundingClientRect();
    return {
      x: e.clientX - rect.left,
      y: e.clientY - rect.top,
    };
  };

  const startDrawing = (e: React.PointerEvent<HTMLCanvasElement>) => {
    e.preventDefault();
    const canvas = canvasRef.current;
    if (!canvas) return;

    canvas.setPointerCapture(e.pointerId);
    const coords = getCanvasCoords(e);
    const now = Date.now();

    setIsDrawing(true);
    setHasDrawn(true);

    lastSmoothedRef.current = coords;
    prevMidRef.current = coords;
    pointsRef.current = [{ ...coords, time: now }];
    currentWidthRef.current = strokeWidth;

    const ctx = canvas.getContext("2d");
    if (!ctx) return;

    ctx.strokeStyle = color;
    ctx.fillStyle = color;
    ctx.lineCap = "round";
    ctx.lineJoin = "round";

    // Dibujar punto inicial suave (permite hacer puntos en la 'i' o acentos)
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

    const rawCoords = getCanvasCoords(e);
    const lastSmoothed = lastSmoothedRef.current;
    if (!lastSmoothed) return;

    const dx = rawCoords.x - lastSmoothed.x;
    const dy = rawCoords.y - lastSmoothed.y;
    const dist = Math.sqrt(dx * dx + dy * dy);

    const activeSmoothing = SMOOTHING_OPTIONS.find((s) => s.id === smoothingLevel) || SMOOTHING_OPTIONS[1];

    // 1. Filtro de distancia mínima: ignora micro-temblores del sensor (< 2-3px)
    if (dist < activeSmoothing.minDist) {
      return;
    }

    // 2. Filtro exponencial pasa-bajos (Exponential Moving Average / Streamline)
    // Absorbe el temblor involuntario de la mano
    const alpha = activeSmoothing.alpha;
    const smoothed = {
      x: lastSmoothed.x + dx * alpha,
      y: lastSmoothed.y + dy * alpha,
    };

    const now = Date.now();
    const lastPoint = pointsRef.current[pointsRef.current.length - 1];
    const timeDelta = Math.max(now - (lastPoint?.time || now), 1);

    // 3. Modulación de presión / velocidad caligráfica sutil
    const speed = dist / timeDelta; // px / ms
    const targetWidth = Math.max(
      strokeWidth * 0.7,
      strokeWidth * (1 - Math.min(speed / 2.8, 0.35))
    );
    currentWidthRef.current = currentWidthRef.current * 0.65 + targetWidth * 0.35;

    // 4. Spline Cuadrática con Puntos Medios (Midpoint Bézier Spline)
    // Garantiza tangentes continuas (C1 continuity), eliminando cualquier arista o quiebre
    const prevMid = prevMidRef.current || smoothed;
    const midPoint = {
      x: (prevMid.x + smoothed.x) / 2,
      y: (prevMid.y + smoothed.y) / 2,
    };

    ctx.beginPath();
    ctx.moveTo(prevMid.x, prevMid.y);
    ctx.quadraticCurveTo(smoothed.x, smoothed.y, midPoint.x, midPoint.y);
    ctx.strokeStyle = color;
    ctx.lineWidth = currentWidthRef.current;
    ctx.lineCap = "round";
    ctx.lineJoin = "round";
    ctx.stroke();

    prevMidRef.current = midPoint;
    lastSmoothedRef.current = smoothed;
    pointsRef.current.push({ ...smoothed, time: now });
  };

  const stopDrawing = (e: React.PointerEvent<HTMLCanvasElement>) => {
    if (!isDrawing) return;
    setIsDrawing(false);

    const canvas = canvasRef.current;
    const ctx = canvas?.getContext("2d");

    if (canvas && ctx && prevMidRef.current && lastSmoothedRef.current) {
      // Conectar con suavidad el tramo final
      ctx.beginPath();
      ctx.moveTo(prevMidRef.current.x, prevMidRef.current.y);
      ctx.lineTo(lastSmoothedRef.current.x, lastSmoothedRef.current.y);
      ctx.strokeStyle = color;
      ctx.lineWidth = currentWidthRef.current;
      ctx.lineCap = "round";
      ctx.lineJoin = "round";
      ctx.stroke();
    }

    lastSmoothedRef.current = null;
    prevMidRef.current = null;
    pointsRef.current = [];

    if (canvas && canvas.hasPointerCapture(e.pointerId)) {
      canvas.releasePointerCapture(e.pointerId);
    }
  };

  const handleClear = () => {
    initCanvas();
  };

  /**
   * Recorta los márgenes transparentes vacíos antes de exportar
   * para que la firma quede centrada sin espacio sobrante excesivo.
   */
  const cropSignature = (sourceCanvas: HTMLCanvasElement): string => {
    const ctx = sourceCanvas.getContext("2d");
    if (!ctx) return sourceCanvas.toDataURL("image/png");

    const w = sourceCanvas.width;
    const h = sourceCanvas.height;
    const imgData = ctx.getImageData(0, 0, w, h);
    const data = imgData.data;

    let minX = w, minY = h, maxX = 0, maxY = 0;
    let found = false;

    // Buscar el bounding box con píxeles no transparentes (alpha > 10)
    for (let y = 0; y < h; y++) {
      for (let x = 0; x < w; x++) {
        const alpha = data[(y * w + x) * 4 + 3];
        if (alpha > 10) {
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

    // Agregar padding de 16px alrededor
    const padding = 16;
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
      cropX, cropY, cropW, cropH,
      0, 0, cropW, cropH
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
      <div className="bg-white dark:bg-gray-800 rounded-2xl shadow-2xl max-w-xl w-full border border-gray-200 dark:border-gray-700 overflow-hidden">
        
        {/* Cabecera del modal */}
        <div className="p-5 border-b border-gray-100 dark:border-gray-700/60 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-purple-50 dark:bg-purple-900/30 text-purple-600 dark:text-purple-400 flex items-center justify-center">
              <PenTool className="w-5 h-5" />
            </div>
            <div>
              <h3 className="font-bold text-base text-gray-900 dark:text-white">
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
            className="p-2 text-gray-400 hover:text-gray-600 dark:hover:text-gray-200 rounded-lg hover:bg-gray-100 dark:hover:bg-gray-700 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Área del lienzo interactivo */}
        <div className="p-5 space-y-4">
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
              <span>Firma aquí</span>
              <span className="text-[14px]">✍️</span>
            </div>

            {!hasDrawn && (
              <div className="absolute inset-0 flex items-center justify-center pointer-events-none text-gray-400 dark:text-gray-400 text-xs font-medium">
                Traza tu firma en este recuadro
              </div>
            )}
          </div>

          {/* Barra de herramientas / Ajustes de trazo */}
          <div className="flex flex-wrap items-center justify-between gap-3 text-xs">
            {/* Selector de color de tinta */}
            <div className="flex items-center gap-2">
              <span className="text-gray-500 dark:text-gray-400 flex items-center gap-1 font-medium">
                <Palette className="w-3.5 h-3.5" /> Tinta:
              </span>
              <div className="flex items-center gap-1.5">
                {INK_COLORS.map((c) => (
                  <button
                    key={c.id}
                    type="button"
                    onClick={() => setColor(c.value)}
                    className={`w-6 h-6 rounded-full border-2 transition-transform ${
                      color === c.value ? "scale-110 border-purple-500 ring-2 ring-purple-500/20" : "border-transparent"
                    }`}
                    style={{ backgroundColor: c.value }}
                    title={c.name}
                  />
                ))}
              </div>
            </div>

            {/* Selector de grosor de trazo */}
            <div className="flex items-center gap-1.5 bg-gray-100 dark:bg-gray-700/60 p-1 rounded-lg">
              {STROKE_WIDTHS.map((sw) => (
                <button
                  key={sw.id}
                  type="button"
                  onClick={() => setStrokeWidth(sw.value)}
                  className={`px-2.5 py-1 rounded text-[11px] font-medium transition-colors ${
                    strokeWidth === sw.value
                      ? "bg-white dark:bg-gray-600 text-gray-900 dark:text-white shadow-xs"
                      : "text-gray-600 dark:text-gray-400 hover:text-gray-900 dark:hover:text-white"
                  }`}
                >
                  {sw.name}
                </button>
              ))}
            </div>

            {/* Modo Estabilizador / Anti-temblor */}
            <div className="flex items-center gap-1.5 bg-gray-100 dark:bg-gray-700/60 p-1 rounded-lg">
              <span className="text-[10px] text-gray-500 dark:text-gray-400 px-1 font-medium hidden sm:inline flex items-center gap-1">
                <Sparkles className="w-3 h-3 text-amber-500" />
              </span>
              {SMOOTHING_OPTIONS.map((opt) => (
                <button
                  key={opt.id}
                  type="button"
                  onClick={() => setSmoothingLevel(opt.id as "standard" | "high")}
                  className={`px-2 py-1 rounded text-[11px] font-medium transition-colors ${
                    smoothingLevel === opt.id
                      ? "bg-white dark:bg-gray-600 text-purple-700 dark:text-purple-300 font-semibold shadow-xs"
                      : "text-gray-600 dark:text-gray-400 hover:text-gray-900 dark:hover:text-white"
                  }`}
                >
                  {opt.name}
                </button>
              ))}
            </div>

            {/* Botón para limpiar / reiniciar */}
            <button
              type="button"
              onClick={handleClear}
              disabled={!hasDrawn}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 text-gray-600 dark:text-gray-300 hover:text-rose-600 dark:hover:text-rose-400 hover:bg-rose-50 dark:hover:bg-rose-950/20 rounded-lg transition-colors disabled:opacity-40 disabled:hover:bg-transparent disabled:hover:text-gray-600"
            >
              <RotateCcw className="w-3.5 h-3.5" />
              Limpiar
            </button>
          </div>
        </div>

        {/* Footer con botones de acción */}
        <div className="p-4 bg-gray-50 dark:bg-gray-800/60 border-t border-gray-100 dark:border-gray-700/60 flex items-center justify-end gap-3">
          <button
            type="button"
            onClick={onClose}
            className="px-4 py-2 text-xs font-semibold text-gray-700 dark:text-gray-300 bg-white dark:bg-gray-700 border border-gray-300 dark:border-gray-600 hover:bg-gray-50 dark:hover:bg-gray-600 rounded-xl transition-colors shadow-xs"
          >
            Cancelar
          </button>
          <button
            type="button"
            onClick={handleConfirm}
            disabled={!hasDrawn}
            className="inline-flex items-center gap-2 px-5 py-2 text-xs font-semibold text-white bg-purple-600 hover:bg-purple-700 disabled:opacity-40 rounded-xl transition-all shadow-xs"
          >
            <Check className="w-4 h-4" />
            Aplicar Firma
          </button>
        </div>

      </div>
    </div>
  );
}
