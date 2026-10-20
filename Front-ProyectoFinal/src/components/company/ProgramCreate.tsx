import { useState, useEffect, useMemo } from "react";
import { useNavigate, useParams } from "react-router-dom";
import {
  Plus,
  Trash2,
  Play,
  FileText,
  Check,
  ChevronRight,
  User,
  AlertTriangle,
  RefreshCw,
  Sliders,
  GripVertical,
  Search,
  X,
  Save,
} from "lucide-react";
import {
  PageHeader,
  PrimaryBtn,
  OutlinedBtn,
  InputField,
  Toggle,
  SectionLabel,
  Breadcrumb,
  colors,
  Card,
} from "../shared";
import { useAuth } from "../../contexts/AuthContext";
import { notify } from "../../shared/utils/notification";
import {
  ProgramaService,
  ProgramaCreateRequestDTO,
  ProgramaUpdateRequestDTO,
  ProgramaItemContenidoDTO,
  SimCatalogoItem,
  ExamCatalogoItem,
  CoordinadorDisponibleDTO,
} from "../../services/ProgramaService";

interface ContentItem {
  id: number;
  type: "simulation" | "exam";
  name: string;
  maxAttempts: number;
  isMandatory?: boolean;
  weight: number;
  passingScore?: number | null;
  reviewPolicy?: string;
  preguntasSecuenciales?: boolean;
  objectives?: {
    id: number;
    name: string;
    weight: number;
    isMandatory?: boolean;
  }[];
}

const STEPS = ["Información Básica", "Contenido", "Ajustes", "Revisión"];

function StepIndicator({
  step,
  onStepClick,
}: {
  step: number;
  onStepClick?: (stepIndex: number) => void;
}) {
  return (
    <div className="flex items-center gap-0 mb-8 overflow-x-auto pb-2">
      {STEPS.map((s, i) => (
        <div key={i} className="flex items-center">
          <button
            type="button"
            onClick={() => onStepClick?.(i)}
            className="flex items-center gap-2 group cursor-pointer text-left focus:outline-none transition-transform active:scale-95"
            title={`Ir a paso ${i + 1}: ${s}`}
          >
            <div
              className={`w-8 h-8 rounded-full flex items-center justify-center text-sm font-semibold transition-all group-hover:scale-105 ${
                i === step ? "ring-2 ring-offset-2 ring-primary shadow-xs" : ""
              }`}
              style={{
                backgroundColor:
                  i < step
                    ? colors.success
                    : i === step
                      ? colors.primary
                      : colors.white,
                color: i <= step ? "white" : colors.textSecondary,
                border: `2px solid ${
                  i < step
                    ? colors.success
                    : i === step
                      ? colors.primary
                      : colors.border
                }`,
              }}
            >
              {i < step ? <Check size={14} /> : i + 1}
            </div>
            <span
              className="text-sm font-medium whitespace-nowrap transition-colors group-hover:underline"
              style={{
                color:
                  i === step ? colors.textPrimary : colors.textSecondary,
                fontWeight: i === step ? 600 : 500,
              }}
            >
              {s}
            </span>
          </button>
          {i < STEPS.length - 1 && (
            <div
              className="mx-4 flex-1 h-0.5 w-12"
              style={{
                backgroundColor: i < step ? colors.success : colors.border,
              }}
            />
          )}
        </div>
      ))}
    </div>
  );
}

// Redistribución equitativa de ponderaciones asegurando suma 100% entre contenidos obligatorios
const redistributeWeights = (items: ContentItem[]): ContentItem[] => {
  const mandatoryItems = items.filter((it) => it.isMandatory !== false);
  const n = mandatoryItems.length;
  if (n === 0) {
    return items.map((item) => ({ ...item, weight: 0 }));
  }
  const base = Math.floor(100 / n);
  const rem = 100 - base * n;
  let mandIdx = 0;
  return items.map((item) => {
    if (item.isMandatory === false) {
      return { ...item, weight: 0 };
    }
    const w = mandIdx === 0 ? base + rem : base;
    mandIdx++;
    return { ...item, weight: w };
  });
};

export function ProgramCreate() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { currentRole, user } = useAuth();
  const isNew = !id || id === "new";
  const isCoordinator = currentRole === "ROLE_COORDINATOR";
  const basePath = isCoordinator ? "/coordinator/programs" : "/company/programs";

  const [step, setStep] = useState<number>(0);
  const [loadingInitial, setLoadingInitial] = useState<boolean>(true);
  const [saving, setSaving] = useState<boolean>(false);
  const [hasAttempts, setHasAttempts] = useState<boolean>(false);
  const [existingStatus, setExistingStatus] = useState<string>("");
  const isAlreadyActive = !isNew && (existingStatus === "activo" || existingStatus === "active");

  // Catálogos desde el backend
  const [availableSims, setAvailableSims] = useState<SimCatalogoItem[]>([]);
  const [availableExams, setAvailableExams] = useState<ExamCatalogoItem[]>([]);
  const [availableCoordinators, setAvailableCoordinators] = useState<CoordinadorDisponibleDTO[]>([]);

  // Paso 0: Info Básica
  const [basicInfo, setBasicInfo] = useState({
    name: "",
    description: "",
    startDate: "",
    endDate: "",
  });
  const [basicInfoErrors, setBasicInfoErrors] = useState<Record<string, string>>({});

  // Paso 1: Contenido
  const [content, setContent] = useState<ContentItem[]>([]);
  const [programReviewPolicy, setProgramReviewPolicy] = useState<string>("AL_FINALIZAR_INTENTOS");
  const [activeContentTab, setActiveContentTab] = useState<"sims" | "exams">("sims");
  const [draggedIndex, setDraggedIndex] = useState<number | null>(null);
  const [catalogSearch, setCatalogSearch] = useState<string>("");
  const [catalogCategoryFilter, setCatalogCategoryFilter] = useState<string>("");

  const availableCategories = useMemo(() => {
    const cats = new Set<string>();
    if (activeContentTab === "sims") {
      availableSims.forEach((s) => {
        if (s.category) cats.add(s.category);
      });
    } else {
      availableExams.forEach((e) => {
        if (e.category) cats.add(e.category);
      });
    }
    return Array.from(cats).sort();
  }, [activeContentTab, availableSims, availableExams]);

  const filteredSims = useMemo(() => {
    return availableSims.filter((s) => {
      const matchesSearch = !catalogSearch.trim() ||
        s.name.toLowerCase().includes(catalogSearch.toLowerCase()) ||
        (s.category && s.category.toLowerCase().includes(catalogSearch.toLowerCase()));
      const matchesCat = !catalogCategoryFilter ||
        (s.category && s.category.toLowerCase() === catalogCategoryFilter.toLowerCase());
      return matchesSearch && matchesCat;
    });
  }, [availableSims, catalogSearch, catalogCategoryFilter]);

  const filteredExams = useMemo(() => {
    return availableExams.filter((e) => {
      const matchesSearch = !catalogSearch.trim() ||
        e.name.toLowerCase().includes(catalogSearch.toLowerCase()) ||
        (e.category && e.category.toLowerCase().includes(catalogSearch.toLowerCase()));
      const matchesCat = !catalogCategoryFilter ||
        (e.category && e.category.toLowerCase() === catalogCategoryFilter.toLowerCase());
      return matchesSearch && matchesCat;
    });
  }, [availableExams, catalogSearch, catalogCategoryFilter]);

  // Paso 2: Ajustes
  const [selectedCoordIds, setSelectedCoordIds] = useState<number[]>([]);
  const [settings, setSettings] = useState({
    assignNow: false,
    notifyOnAssign: true,
    rendicionSecuencial: true,
    permitirReintentarAprobados: true,
  });

  // Carga de catálogos y de programa si es edición
  useEffect(() => {
    let isMounted = true;
    const loadCatalogsAndData = async () => {
      setLoadingInitial(true);
      try {
        const [catalogo, coords] = await Promise.all([
          ProgramaService.getCatalogoContenidos(),
          ProgramaService.getCoordinadoresDisponibles(),
        ]);

        if (!isMounted) return;

        setAvailableSims(catalogo?.simulations || []);
        setAvailableExams(catalogo?.exams || []);
        setAvailableCoordinators(coords || []);

        // Si es coordinador, su ID viene en coords (retornado por el back según HU-083 CA1)
        if (isCoordinator && coords && coords.length > 0) {
          setSelectedCoordIds([coords[0].id]);
        }

        // Si es edición, cargar el programa existente
        if (!isNew && id) {
          const prog = await ProgramaService.getById(id);
          if (!isMounted) return;

          // Solo se permite la edición completa mediante el wizard si canEdit es true (Borradores o Activos sin intentos)
          if (prog.canEdit === false) {
            navigate(`${basePath}/${id}/detail`, { replace: true });
            return;
          }

          if (prog.hasAttempts) {
            setHasAttempts(true);
          }

          setExistingStatus(prog.codigoEstadoPrograma?.toLowerCase() || prog.estado?.toLowerCase() || "");

          setBasicInfo({
            name: prog.nombrePrograma || "",
            description: prog.descripcionPrograma || "",
            startDate: prog.fechaInicioPrograma || "",
            endDate: prog.fechaFinEstimadaPrograma || "",
          });

          setSettings({
            assignNow: prog.asignarTodos ?? false,
            notifyOnAssign: prog.notificarAlAsignar ?? true,
            rendicionSecuencial: prog.rendicionSecuencial ?? true,
            permitirReintentarAprobados: prog.permitirReintentarAprobados ?? true,
          });

          if (prog.politicaRevision) {
            setProgramReviewPolicy(prog.politicaRevision);
          }

          if (!isCoordinator && prog.coordinadorIds) {
            setSelectedCoordIds(prog.coordinadorIds);
          }

          if (prog.itemsContenido && prog.itemsContenido.length > 0) {
            const mappedContent: ContentItem[] = prog.itemsContenido.map((item) => {
              const catalogSim = catalogo?.simulations?.find((s) => s.id === item.id);
              let mappedObjectives = undefined;

              if (item.tipo === "simulation") {
                if (item.objetivos && item.objetivos.length > 0) {
                  mappedObjectives = item.objetivos.map((obj) => {
                    const realId = obj.idObjetivo ?? obj.objetivoId ?? (obj as any).id;
                    const catObj = catalogSim?.objectives?.find((o) => o.id === realId);
                    return {
                      id: realId,
                      name: obj.nombre || catObj?.name || `Objetivo #${realId}`,
                      weight: obj.peso ?? obj.pesoObjetivoPrograma ?? catObj?.weight ?? 0,
                      isMandatory: obj.esObligatorio !== false,
                    };
                  });
                } else if (catalogSim?.objectives && catalogSim.objectives.length > 0) {
                  // Fallback al catálogo si el item no traía objetivos reconfigurados guardados
                  mappedObjectives = catalogSim.objectives.map((o) => ({
                    id: o.id,
                    name: o.name,
                    weight: o.weight,
                    isMandatory: o.isMandatory !== false,
                  }));
                }
              }

              return {
                id: item.id,
                type: item.tipo,
                name: item.nombre,
                maxAttempts: item.maxIntentos || 3,
                isMandatory: item.esObligatorio !== false,
                weight: item.esObligatorio === false ? 0 : (item.ponderacion || 0),
                passingScore: item.notaMinima != null ? item.notaMinima : 70,
                reviewPolicy: item.tipo === "exam" ? (item.politicaRevision || "AL_FINALIZAR_INTENTOS") : undefined,
                preguntasSecuenciales: item.preguntasSecuenciales ?? false,
                objectives: mappedObjectives,
              };
            });
            setContent(mappedContent);
          }
        }
      } catch (err: any) {
        console.error("Error al cargar datos:", err);
        if (isMounted) {
          notify.error(err, "Error al cargar catálogos y datos iniciales");
        }
      } finally {
        if (isMounted) setLoadingInitial(false);
      }
    };

    loadCatalogsAndData();
    return () => {
      isMounted = false;
    };
  }, [id, isNew, isCoordinator]);

  // Suma total de ponderaciones
  const totalWeight = useMemo(() => {
    return content.reduce((sum, item) => sum + (Number(item.weight) || 0), 0);
  }, [content]);

  // Manejadores de Contenido
  const handleAddContent = (
    item: { id: number; name: string; objectives?: any[] },
    type: "simulation" | "exam"
  ) => {
    if (content.some((c) => c.id === item.id && c.type === type)) return;

    const newItem: ContentItem = {
      id: item.id,
      type,
      name: item.name,
      maxAttempts: 3,
      isMandatory: true,
      weight: 0,
      passingScore: 70,
      reviewPolicy: type === "exam" ? "AL_FINALIZAR_INTENTOS" : undefined,
      preguntasSecuenciales: false,
      objectives:
        type === "simulation" && item.objectives
          ? item.objectives.map((o) => ({
              id: o.id,
              name: o.name,
              weight: o.weight || 0,
              isMandatory: o.isMandatory !== false,
            }))
          : undefined,
    };

    setContent((prev) => redistributeWeights([...prev, newItem]));
  };

  const handleRemoveContent = (idToRemove: number, typeToRemove: "simulation" | "exam") => {
    setContent((prev) =>
      redistributeWeights(prev.filter((c) => !(c.id === idToRemove && c.type === typeToRemove)))
    );
  };

  const updateContent = (
    idToUpdate: number,
    typeToUpdate: "simulation" | "exam",
    field: keyof ContentItem,
    value: unknown
  ) => {
    setContent((prev) => {
      const updated = prev.map((c) => {
        if (c.id === idToUpdate && c.type === typeToUpdate) {
          if (field === "isMandatory") {
            const isMandatory = Boolean(value);
            return {
              ...c,
              isMandatory,
              weight: isMandatory ? c.weight : 0,
              passingScore: c.passingScore ?? 70,
            };
          }
          return { ...c, [field]: value };
        }
        return c;
      });

      if (field === "isMandatory") {
        return redistributeWeights(updated);
      }
      return updated;
    });
  };

  const updateObjective = (
    contentId: number,
    objId: number,
    field: "weight" | "isMandatory",
    value: unknown
  ) => {
    setContent((prev) =>
      prev.map((c) => {
        if (c.id === contentId && c.type === "simulation" && c.objectives) {
          return {
            ...c,
            objectives: c.objectives.map((o) =>
              o.id === objId ? { ...o, [field]: value } : o
            ),
          };
        }
        return c;
      })
    );
  };

  const handleManualRedistribute = () => {
    setContent((prev) => redistributeWeights(prev));
  };

  // Drag and drop para reordenar contenidos en el panel derecho
  const handleDragStart = (e: React.DragEvent, index: number) => {
    setDraggedIndex(index);
    e.dataTransfer.effectAllowed = "move";
  };

  const handleDragOver = (e: React.DragEvent) => {
    e.preventDefault();
    e.dataTransfer.dropEffect = "move";
  };

  const handleDrop = (e: React.DragEvent, targetIndex: number) => {
    e.preventDefault();
    if (draggedIndex === null || draggedIndex === targetIndex) {
      setDraggedIndex(null);
      return;
    }
    setContent((prev) => {
      const next = [...prev];
      const [removed] = next.splice(draggedIndex, 1);
      next.splice(targetIndex, 0, removed);
      return next;
    });
    setDraggedIndex(null);
  };

  // Redistribución equitativa de métricas/objetivos de una simulación
  const handleRedistributeObjectives = (itemId: number) => {
    setContent((prev) =>
      prev.map((item) => {
        if (item.id === itemId && item.type === "simulation" && item.objectives && item.objectives.length > 0) {
          const n = item.objectives.length;
          const base = Math.floor(100 / n);
          const rem = 100 - base * n;
          return {
            ...item,
            objectives: item.objectives.map((obj, idx) => ({
              ...obj,
              weight: idx === 0 ? base + rem : base,
            })),
          };
        }
        return item;
      })
    );
  };

  // Manejo de Coordinadores (ROLE_COMPANY)
  const toggleCoordinator = (coordId: number) => {
    if (isCoordinator || settings.assignNow) return; // Coordinador o asignación masiva bloquean selección manual
    setSelectedCoordIds((prev) =>
      prev.includes(coordId) ? prev.filter((cid) => cid !== coordId) : [...prev, coordId]
    );
  };

  const handleToggleAssignAll = (checked: boolean) => {
    setSettings((p) => ({ ...p, assignNow: checked }));
    if (checked) {
      // Auto-seleccionar todos los coordinadores disponibles de la empresa
      setSelectedCoordIds(availableCoordinators.map((c) => c.id));
    }
  };

  // Validaciones antes de avanzar o guardar
  const validateStep0 = (): boolean => {
    const errors: Record<string, string> = {};
    if (!basicInfo.name.trim()) {
      errors.name = "El nombre del programa es obligatorio";
    }
    if (!basicInfo.startDate) {
      errors.startDate = "La fecha de inicio es obligatoria";
    }
    if (basicInfo.startDate && basicInfo.endDate && basicInfo.endDate < basicInfo.startDate) {
      errors.endDate = "La fecha de fin no puede ser anterior a la fecha de inicio";
    }
    setBasicInfoErrors(errors);
    return Object.keys(errors).length === 0;
  };

  const handleNextStep = () => {
    if (step === 0) {
      if (!validateStep0()) return;
    } else if (step === 1) {
      if (content.length === 0) {
        notify.error("Debe agregar al menos una simulación o examen al programa.");
        return;
      }
      if (totalWeight !== 100) {
        notify.error(
          `La suma de ponderaciones de los contenidos debe ser exactamente 100% (actual: ${totalWeight}%).`
        );
        return;
      }
      for (const it of content) {
        if (it.type === "simulation" && it.objectives && it.objectives.length > 0) {
          const objSum = it.objectives.reduce((sum, o) => sum + (Number(o.weight) || 0), 0);
          if (Math.abs(objSum - 100) > 0.01) {
            notify.error(
              `Los niveles de la simulación "${it.name}" deben sumar exactamente 100% (actual: ${objSum}%).`
            );
            return;
          }
        }
      }
    } else if (step === 2) {
      if (!isCoordinator && !settings.assignNow && selectedCoordIds.length === 0) {
        notify.error("Debe asignar al menos un coordinador para supervisar el programa.");
        return;
      }
    }
    setStep((s) => s + 1);
  };

  const handleStepClick = (targetStep: number) => {
    if (targetStep === step) return;
    // Si intenta saltar hacia adelante desde el paso 0, validar los campos obligatorios del paso 0
    if (step === 0 && targetStep > 0) {
      if (!validateStep0()) return;
    }
    setStep(targetStep);
  };

  // Guardar (Borrador o Activar)
  const handleSave = async (activate = false) => {
    if (!validateStep0()) {
      setStep(0);
      return;
    }

    if (content.length === 0) {
      notify.error("Debe incluir al menos un contenido antes de guardar.");
      setStep(1);
      return;
    }

    if (activate || isAlreadyActive) {
      if (totalWeight !== 100) {
        notify.error(
          `La suma de las ponderaciones debe ser exactamente 100% (actual: ${totalWeight}%).`
        );
        setStep(1);
        return;
      }

      // Validar que en cada simulación las métricas sumen exactamente 100%
      for (const it of content) {
        if (it.type === "simulation" && it.objectives && it.objectives.length > 0) {
          const objSum = it.objectives.reduce((sum, o) => sum + (Number(o.weight) || 0), 0);
          if (Math.abs(objSum - 100) > 0.01) {
            notify.error(
              `Las métricas de la simulación "${it.name}" deben sumar exactamente 100% (actual: ${objSum}%).`
            );
            setStep(1);
            return;
          }
        }
      }

      if (activate && !isCoordinator && !settings.assignNow && selectedCoordIds.length === 0) {
        notify.error("Debe seleccionar al menos un coordinador.");
        setStep(2);
        return;
      }
    }

    setSaving(true);
    try {
      const itemsPayload: ProgramaItemContenidoDTO[] = content.map((c, index) => ({
        id: c.id,
        tipo: c.type,
        nombre: c.name,
        orden: index + 1,
        maxIntentos: c.maxAttempts || 3,
        notaMinima: c.passingScore ?? 70,
        ponderacion: c.isMandatory !== false ? c.weight : 0,
        esObligatorio: c.isMandatory !== false,
        politicaRevision: c.type === "exam" ? programReviewPolicy : undefined,
        preguntasSecuenciales: c.type === "exam" ? (c.preguntasSecuenciales ?? false) : undefined,
        objetivos: c.objectives?.map((o) => ({
          idObjetivo: o.id,
          objetivoId: o.id,
          id: o.id,
          nombre: o.name,
          peso: Number(o.weight) || 0,
          pesoObjetivoPrograma: Number(o.weight) || 0,
          esObligatorio: o.isMandatory !== false,
        })),
      }));

      const finalCoordIds = settings.assignNow
        ? availableCoordinators.map((c) => c.id)
        : selectedCoordIds;

      const payload: ProgramaCreateRequestDTO | ProgramaUpdateRequestDTO = {
        nombrePrograma: basicInfo.name.trim(),
        descripcionPrograma: basicInfo.description.trim() || undefined,
        fechaInicioPrograma: basicInfo.startDate,
        fechaFinEstimadaPrograma: basicInfo.endDate || undefined,
        itemsContenido: itemsPayload,
        coordinadorIds: finalCoordIds,
        asignarTodos: settings.assignNow,
        notificarAlAsignar: settings.notifyOnAssign,
        rendicionSecuencial: settings.rendicionSecuencial,
        permitirReintentarAprobados: settings.permitirReintentarAprobados,
        politicaRevision: programReviewPolicy,
        activar: activate,
      };

      if (isNew) {
        await ProgramaService.create(payload, activate);
      } else {
        await ProgramaService.update(id!, payload, activate);
      }

      notify.success(
        activate
          ? "¡Programa activado exitosamente!"
          : "Programa guardado como borrador"
      );

      setTimeout(() => {
        navigate(basePath);
      }, 1200);
    } catch (err: any) {
      console.error("Error al guardar programa:", err);
      notify.error(err, "Ocurrió un error al guardar el programa");
    } finally {
      setSaving(false);
    }
  };

  if (loadingInitial) {
    return (
      <div className="flex flex-col items-center justify-center py-24 gap-3">
        <RefreshCw size={36} className="animate-spin" style={{ color: colors.primary }} />
        <p className="text-sm font-medium" style={{ color: colors.textSecondary }}>
          Cargando información del programa...
        </p>
      </div>
    );
  }

  return (
    <div>
      <Breadcrumb
        items={[
          {
            label: "Programas",
            onClick: () => navigate(basePath),
          },
          { label: isNew ? "Nuevo Programa" : "Editar Programa" },
        ]}
      />

      <PageHeader
        title={isNew ? "Crear Programa de Entrenamiento" : "Editar Programa"}
        subtitle={
          isCoordinator
            ? "Configura el programa que coordinarás en tu empresa"
            : "Define la estructura formativa y los coordinadores a cargo"
        }
        actions={
          (!isNew && step !== 3) ? (
            <PrimaryBtn
              disabled={saving}
              onClick={() => handleSave(false)}
              className="flex items-center gap-1.5"
            >
              <Save size={16} /> {saving ? "Guardando..." : "Guardar"}
            </PrimaryBtn>
          ) : undefined
        }
      />

      <StepIndicator step={step} onStepClick={handleStepClick} />

      {/* Step 0: Basic Info */}
      {step === 0 && (
        <Card className="max-w-2xl">
          {hasAttempts && (
            <div className="mb-6 p-4 rounded-xl border border-amber-300 bg-amber-50 text-amber-900 text-sm flex items-start gap-3 shadow-xs">
              <AlertTriangle size={20} className="text-amber-600 shrink-0 mt-0.5" />
              <div>
                <p className="font-bold">Programa con evaluaciones rendidas</p>
                <p className="text-xs text-amber-800 mt-0.5 leading-relaxed">
                  Uno o más colaboradores ya han rendido intentos en este programa. Por integridad de los registros académicos, la estructura de actividades y contenidos se encuentra bloqueada. Solo puedes extender o ajustar la fecha de fin estimada.
                </p>
              </div>
            </div>
          )}
          <SectionLabel>Información Básica</SectionLabel>
          <div className="space-y-4">
            <InputField
              label="Nombre del Programa"
              placeholder="Ej: Seguridad y Evacuación de Incendios"
              value={basicInfo.name}
              required
              error={basicInfoErrors.name}
              onChange={(v) => {
                setBasicInfo((p) => ({ ...p, name: v }));
                if (basicInfoErrors.name) {
                  setBasicInfoErrors((errs) => ({ ...errs, name: "" }));
                }
              }}
            />
            <div>
              <label
                className="block text-sm font-medium mb-1"
                style={{ color: colors.textPrimary }}
              >
                Descripción
              </label>
              <textarea
                value={basicInfo.description}
                placeholder="Breve descripción de los objetivos del programa..."
                onChange={(e) =>
                  setBasicInfo((p) => ({
                    ...p,
                    description: e.target.value,
                  }))
                }
                rows={3}
                className="w-full px-3 py-2.5 rounded-lg border text-sm outline-none resize-none transition-all focus:border-blue-900 focus:ring-1 focus:ring-blue-900"
                style={{ borderColor: colors.border }}
              />
            </div>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <InputField
                label="Fecha de Inicio"
                type="date"
                required
                value={basicInfo.startDate}
                error={basicInfoErrors.startDate}
                onChange={(v) => {
                  setBasicInfo((p) => ({ ...p, startDate: v }));
                  if (basicInfoErrors.startDate) {
                    setBasicInfoErrors((errs) => ({ ...errs, startDate: "" }));
                  }
                }}
              />
              <InputField
                label="Fecha de Fin Estimada"
                type="date"
                value={basicInfo.endDate}
                error={basicInfoErrors.endDate}
                onChange={(v) => {
                  setBasicInfo((p) => ({ ...p, endDate: v }));
                  if (basicInfoErrors.endDate) {
                    setBasicInfoErrors((errs) => ({ ...errs, endDate: "" }));
                  }
                }}
              />
            </div>
          </div>
        </Card>
      )}

      {/* Step 1: Content */}
      {step === 1 && (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          {hasAttempts && (
            <div className="lg:col-span-2 mb-2 p-4 rounded-xl border border-amber-300 bg-amber-50 text-amber-900 text-sm flex items-start gap-3 shadow-xs">
              <AlertTriangle size={20} className="text-amber-600 shrink-0 mt-0.5" />
              <div>
                <p className="font-bold">Estructura de contenidos bloqueada</p>
                <p className="text-xs text-amber-800 mt-0.5 leading-relaxed">
                  Este programa cuenta con intentos rendidos por participantes. Para preservar la validez de los resultados y métricas obtenidas, no se pueden agregar, eliminar ni modificar los pesos de los contenidos evaluativos.
                </p>
              </div>
            </div>
          )}

          {/* Panel Izquierdo: Catálogo Disponible */}
          <Card>
            <SectionLabel>Contenido Disponible</SectionLabel>
            <div className="flex gap-1 mb-3">
              {[
                { key: "sims", label: `Simulaciones VR (${availableSims.length})` },
                { key: "exams", label: `Exámenes (${availableExams.length})` },
              ].map((tab) => (
                <button
                  key={tab.key}
                  type="button"
                  onClick={() => {
                    setActiveContentTab(tab.key as "sims" | "exams");
                    setCatalogCategoryFilter("");
                  }}
                  className="flex-1 py-2 rounded-lg text-sm font-medium transition-colors"
                  style={{
                    backgroundColor:
                      activeContentTab === tab.key ? colors.primary : "transparent",
                    color: activeContentTab === tab.key ? "white" : colors.textSecondary,
                  }}
                >
                  {tab.label}
                </button>
              ))}
            </div>

            {/* Buscador y filtro por categoría en catálogo */}
            <div className="space-y-2 mb-3">
              <div className="flex gap-2 items-center">
                <div className="relative flex-1">
                  <Search size={14} className="absolute left-2.5 top-1/2 -translate-y-1/2 text-gray-400" />
                  <input
                    type="text"
                    value={catalogSearch}
                    onChange={(e) => setCatalogSearch(e.target.value)}
                    placeholder={activeContentTab === "sims" ? "Buscar simulación..." : "Buscar examen o categoría..."}
                    className="w-full pl-8 pr-7 py-1.5 rounded-lg border text-xs outline-none bg-background transition-colors"
                    style={{ borderColor: colors.border }}
                  />
                  {catalogSearch && (
                    <button
                      type="button"
                      onClick={() => setCatalogSearch("")}
                      className="absolute right-2 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600"
                    >
                      <X size={12} />
                    </button>
                  )}
                </div>

                {availableCategories.length > 0 && (
                  <select
                    value={catalogCategoryFilter}
                    onChange={(e) => setCatalogCategoryFilter(e.target.value)}
                    className="px-2.5 py-1.5 rounded-lg border text-xs font-medium outline-none bg-card cursor-pointer max-w-[140px] truncate"
                    style={{
                      borderColor: catalogCategoryFilter ? colors.primary : colors.border,
                      color: catalogCategoryFilter ? colors.primary : colors.textSecondary,
                    }}
                  >
                    <option value="">Categorías</option>
                    {availableCategories.map((c) => (
                      <option key={c} value={c}>{c}</option>
                    ))}
                  </select>
                )}

                {(catalogSearch || catalogCategoryFilter) && (
                  <button
                    type="button"
                    onClick={() => {
                      setCatalogSearch("");
                      setCatalogCategoryFilter("");
                    }}
                    className="text-xs px-2 py-1.5 rounded-lg border font-medium text-gray-500 hover:bg-muted transition-colors"
                    style={{ borderColor: colors.border }}
                    title="Limpiar filtros"
                  >
                    <X size={13} />
                  </button>
                )}
              </div>
            </div>

            <div className="space-y-2 max-h-[460px] overflow-y-auto pr-1">
              {activeContentTab === "sims" ? (
                filteredSims.length === 0 ? (
                  <p className="text-sm text-center py-6 text-gray-500">
                    {catalogSearch || catalogCategoryFilter
                      ? "No hay simulaciones que coincidan con la búsqueda."
                      : "No hay simulaciones VR disponibles."}
                  </p>
                ) : (
                  filteredSims.map((item) => {
                    const already = content.some((c) => c.id === item.id && c.type === "simulation");
                    return (
                      <div
                        key={`sim-${item.id}`}
                        className="flex items-center justify-between p-3 rounded-lg border transition-all"
                        style={{ borderColor: colors.border }}
                      >
                        <div className="flex-1 min-w-0 pr-2">
                          <p className="text-sm font-medium truncate" style={{ color: colors.textPrimary }}>
                            {item.name}
                          </p>
                          <div className="flex items-center gap-1.5 flex-wrap mt-0.5">
                            {item.category && (
                              <span
                                className="text-[10px] px-1.5 py-0.5 rounded font-medium"
                                style={{
                                  backgroundColor: `color-mix(in srgb, ${colors.primary} 10%, transparent)`,
                                  color: colors.primary,
                                }}
                              >
                                {item.category}
                              </span>
                            )}
                            <span className="text-xs" style={{ color: colors.textSecondary }}>
                              {item.duration || "~15 min"} · {item.objectives?.length || 0} métricas
                            </span>
                          </div>
                        </div>
                        <button
                          type="button"
                          onClick={() => handleAddContent(item, "simulation")}
                          disabled={already}
                          className="p-1.5 rounded-lg transition-colors shrink-0"
                          style={{
                            backgroundColor: already
                              ? colors.bg
                              : `color-mix(in srgb, ${colors.success} 12%, transparent)`,
                            color: already ? colors.textSecondary : colors.success,
                          }}
                        >
                          {already ? <Check size={16} /> : <Plus size={16} />}
                        </button>
                      </div>
                    );
                  })
                )
              ) : filteredExams.length === 0 ? (
                <p className="text-sm text-center py-6 text-gray-500">
                  {catalogSearch || catalogCategoryFilter
                    ? "No hay exámenes que coincidan con la búsqueda."
                    : "No hay exámenes teóricos registrados."}
                </p>
              ) : (
                filteredExams.map((item) => {
                  const already = content.some((c) => c.id === item.id && c.type === "exam");
                  return (
                    <div
                      key={`exam-${item.id}`}
                      className="flex items-center justify-between p-3 rounded-lg border transition-all"
                      style={{ borderColor: colors.border }}
                    >
                      <div className="flex-1 min-w-0 pr-2">
                        <p className="text-sm font-medium truncate" style={{ color: colors.textPrimary }}>
                          {item.name}
                        </p>
                        <div className="flex items-center gap-1.5 flex-wrap mt-0.5">
                          {item.category && (
                            <span
                              className="text-[10px] px-1.5 py-0.5 rounded font-medium"
                              style={{
                                backgroundColor: `color-mix(in srgb, ${colors.primary} 10%, transparent)`,
                                color: colors.primary,
                              }}
                            >
                              {item.category}
                            </span>
                          )}
                          <span className="text-xs" style={{ color: colors.textSecondary }}>
                            {item.questions} preguntas configuradas
                          </span>
                        </div>
                      </div>
                      <button
                        type="button"
                        onClick={() => handleAddContent(item, "exam")}
                        disabled={already}
                        className="p-1.5 rounded-lg transition-colors shrink-0"
                        style={{
                          backgroundColor: already
                            ? colors.bg
                            : `color-mix(in srgb, ${colors.success} 12%, transparent)`,
                          color: already ? colors.textSecondary : colors.success,
                        }}
                      >
                        {already ? <Check size={16} /> : <Plus size={16} />}
                      </button>
                    </div>
                  );
                })
              )}
            </div>
          </Card>

          {/* Panel Derecho: Estructura y Ponderaciones */}
          <Card>
            <div className="flex items-center justify-between mb-2">
              <SectionLabel>Estructura del Programa ({content.length})</SectionLabel>
              {content.length > 0 && (
                <button
                  type="button"
                  onClick={handleManualRedistribute}
                  className="flex items-center gap-1 text-xs font-semibold px-2 py-1 rounded transition-colors"
                  style={{ color: colors.primary, backgroundColor: `color-mix(in srgb, ${colors.primary} 8%, transparent)` }}
                  title="Redistribuir equitativamente las ponderaciones sumando 100%"
                >
                  <Sliders size={12} /> Redistribuir Equitativo
                </button>
              )}
            </div>

            {/* Alerta si la suma != 100% */}
            {content.length > 0 && (
              <div
                className="mb-4 p-2.5 rounded-lg text-xs flex items-center justify-between border font-medium"
                style={{
                  backgroundColor:
                    totalWeight === 100 ? "rgba(34, 197, 94, 0.08)" : "rgba(234, 179, 8, 0.12)",
                  borderColor: totalWeight === 100 ? colors.success : colors.warning,
                  color: totalWeight === 100 ? colors.success : "#B45309",
                }}
              >
                <div className="flex items-center gap-1.5">
                  {totalWeight === 100 ? (
                    <Check size={14} />
                  ) : (
                    <AlertTriangle size={14} />
                  )}
                  <span>
                    Suma de ponderación: <strong>{totalWeight}%</strong>{" "}
                    {totalWeight === 100 ? "(Correcto)" : "(Debe sumar exactamente 100%)"}
                  </span>
                </div>
                {totalWeight !== 100 && (
                  <button
                    type="button"
                    onClick={handleManualRedistribute}
                    className="underline text-xs ml-2 cursor-pointer font-bold"
                  >
                    Ajustar a 100%
                  </button>
                )}
              </div>
            )}

            {/* Política general de revisión de exámenes del programa */}
            {content.some((c) => c.type === "exam") && (
              <div className="mb-4 p-3.5 rounded-xl border bg-muted/20" style={{ borderColor: colors.border }}>
                <div className="flex items-center justify-between mb-1.5">
                  <label className="text-xs font-semibold flex items-center gap-1.5" style={{ color: colors.textPrimary }}>
                    <Sliders size={13} className="text-orange-500" />
                    Política de Revisión de Exámenes (Aplica a todo el programa):
                  </label>
                  <span className="text-[10px] text-gray-400">
                    (Retroalimentación al alumno)
                  </span>
                </div>
                <select
                  value={programReviewPolicy}
                  onChange={(e) => setProgramReviewPolicy(e.target.value)}
                  className="w-full px-2.5 py-1.5 rounded-lg border text-xs font-medium bg-white focus:outline-none focus:ring-1 focus:ring-orange-500"
                  style={{ borderColor: colors.border, color: colors.textPrimary }}
                >
                  <option value="AL_FINALIZAR_INTENTOS">
                    Solo al aprobar (Recomendado)
                  </option>
                  <option value="NUNCA">
                    Nunca mostrar respuestas correctas (Certificación formal)
                  </option>
                  <option value="INMEDIATAMENTE">
                    Inmediatamente tras cada intento (Práctica / Autoevaluación)
                  </option>
                </select>
                <p className="text-[11px] text-gray-500 mt-1.5">
                  {programReviewPolicy === "NUNCA"
                    ? "🔒 Para exámenes formales. El alumno verá su nota final pero nunca se revelarán las preguntas ni respuestas correctas para evitar filtraciones."
                    : programReviewPolicy === "INMEDIATAMENTE"
                    ? "⚡ Para autoevaluación. El alumno verá qué respuestas eran las correctas inmediatamente al terminar cada intento de evaluación."
                    : "🛡️ Modo recomendado. El alumno sabrá su nota y aciertos en cada intento, pero solo verá el desglose de preguntas una vez que apruebe la evaluación."}
                </p>
              </div>
            )}

            {content.length === 0 ? (
              <p
                className="text-sm text-center py-12"
                style={{ color: colors.textSecondary }}
              >
                Añadir contenidos desde el panel izquierdo para armar la ruta formativa.
              </p>
            ) : (
              <div className="space-y-3 max-h-[500px] overflow-y-auto pr-1">
                {content.map((item, index) => {
                  const isDragging = draggedIndex === index;
                  const isSim = item.type === "simulation";
                  const objSum = isSim && item.objectives
                    ? item.objectives.reduce((s, o) => s + (Number(o.weight) || 0), 0)
                    : 100;
                  const objSumValid = isSim && item.objectives && item.objectives.length > 0 ? objSum === 100 : true;

                  return (
                    <div
                      key={`${item.type}-${item.id}`}
                      draggable
                      onDragStart={(e) => handleDragStart(e, index)}
                      onDragOver={handleDragOver}
                      onDrop={(e) => handleDrop(e, index)}
                      className={`p-3.5 rounded-lg border shadow-xs transition-all ${
                        isDragging ? "opacity-40 border-dashed border-blue-400 bg-blue-50/20" : "bg-card"
                      }`}
                      style={{ borderColor: isDragging ? colors.primary : colors.border }}
                    >
                      <div className="flex items-center justify-between gap-2 mb-2">
                        <div className="flex items-center gap-2">
                          {/* Drag Handle */}
                          <div
                            className="cursor-grab active:cursor-grabbing text-gray-400 hover:text-gray-600 p-0.5"
                            title="Arrastrar para reordenar"
                          >
                            <GripVertical size={16} />
                          </div>
                          <span
                            className="w-5 h-5 rounded-full text-xs font-bold flex items-center justify-center text-white"
                            style={{
                              backgroundColor:
                                item.type === "simulation" ? colors.primary : colors.secondary,
                            }}
                          >
                            {index + 1}
                          </span>
                          <div>
                            <p className="text-sm font-semibold" style={{ color: colors.textPrimary }}>
                              {item.name}
                            </p>
                            <span
                              className="text-[10px] font-bold uppercase tracking-wider px-1.5 py-0.5 rounded"
                              style={{
                                backgroundColor:
                                  item.type === "simulation" ? "rgba(30, 58, 138, 0.1)" : "rgba(249, 115, 22, 0.1)",
                                color:
                                  item.type === "simulation" ? colors.primary : colors.secondary,
                              }}
                            >
                              {item.type === "simulation" ? "Simulación VR" : "Examen Teórico"}
                            </span>
                          </div>
                        </div>

                        <button
                          type="button"
                          onClick={() => handleRemoveContent(item.id, item.type)}
                          title="Eliminar contenido"
                          className="p-1.5 rounded hover:bg-red-50 text-red-500 transition-colors"
                        >
                          <Trash2 size={14} />
                        </button>
                      </div>

                      <div className="mt-3 pt-3 border-t border-gray-100 grid grid-cols-2 md:grid-cols-4 gap-2 text-xs">
                        <div>
                          <label className="text-[11px] block font-medium" style={{ color: colors.textSecondary }}>
                            Intentos máx.
                          </label>
                          <input
                            type="number"
                            value={item.maxAttempts}
                            min={1}
                            max={10}
                            onChange={(e) =>
                              updateContent(item.id, item.type, "maxAttempts", Number(e.target.value) || 1)
                            }
                            className="w-full px-2 py-1 rounded border text-sm mt-0.5"
                            style={{ borderColor: colors.border }}
                          />
                        </div>
                        <div>
                          <label className="text-[11px] block font-medium" style={{ color: colors.textSecondary }}>
                            Nota mín. (%)
                          </label>
                          <input
                            type="number"
                            value={item.passingScore ?? 70}
                            min={0}
                            max={100}
                            placeholder="70"
                            onChange={(e) =>
                              updateContent(item.id, item.type, "passingScore", Number(e.target.value) || 0)
                            }
                            className="w-full px-2 py-1 rounded border text-sm mt-0.5"
                            style={{ borderColor: colors.border }}
                          />
                        </div>
                        <div>
                          <label className="text-[11px] block font-medium" style={{ color: colors.textSecondary }}>
                            Ponderación (%)
                          </label>
                          <input
                            type="number"
                            value={item.isMandatory === false ? 0 : item.weight}
                            min={0}
                            max={100}
                            disabled={item.isMandatory === false}
                            placeholder={item.isMandatory === false ? "0% (Optativo)" : "0"}
                            onChange={(e) =>
                              updateContent(item.id, item.type, "weight", Number(e.target.value) || 0)
                            }
                            className={`w-full px-2 py-1 rounded border text-sm mt-0.5 font-bold ${
                              item.isMandatory === false
                                ? "bg-gray-100 opacity-60 cursor-not-allowed text-gray-400"
                                : ""
                            }`}
                            style={{ borderColor: colors.border }}
                            title={item.isMandatory === false ? "Los contenidos no obligatorios no tienen ponderación en la nota final" : undefined}
                          />
                        </div>
                        <div className="flex items-end pb-1">
                          <label className="flex items-center gap-1.5 cursor-pointer">
                            <input
                              type="checkbox"
                              checked={item.isMandatory !== false}
                              onChange={(e) =>
                                updateContent(item.id, item.type, "isMandatory", e.target.checked)
                              }
                              className="w-3.5 h-3.5 text-blue-900 border-gray-300 rounded"
                            />
                            <span className="text-xs font-medium" style={{ color: colors.textPrimary }}>
                              Obligatorio
                            </span>
                          </label>
                        </div>
                      </div>

                      {/* Opciones adicionales para examen teórico: navegación de preguntas */}
                      {!isSim && (
                        <div className="mt-2.5 pt-2 border-t border-gray-100 flex flex-wrap items-center justify-between gap-2 text-xs">
                          <div className="flex items-center gap-2">
                            <span className="text-[11px] font-semibold" style={{ color: colors.textPrimary }}>
                              Navegación de preguntas:
                            </span>
                            <div className="inline-flex rounded-lg border border-gray-200 p-0.5 bg-gray-50 text-[11px]">
                              <button
                                type="button"
                                onClick={() => updateContent(item.id, item.type, "preguntasSecuenciales", false)}
                                className={`px-2.5 py-1 rounded-md font-medium transition-all ${
                                  !item.preguntasSecuenciales
                                    ? "bg-white text-blue-900 shadow-xs font-semibold"
                                    : "text-gray-500 hover:text-gray-700"
                                }`}
                              >
                                Libre (Permite volver atrás)
                              </button>
                              <button
                                type="button"
                                onClick={() => updateContent(item.id, item.type, "preguntasSecuenciales", true)}
                                className={`px-2.5 py-1 rounded-md font-medium transition-all ${
                                  item.preguntasSecuenciales
                                    ? "bg-white text-blue-900 shadow-xs font-semibold"
                                    : "text-gray-500 hover:text-gray-700"
                                }`}
                              >
                                Secuencial (Sin retroceso)
                              </button>
                            </div>
                          </div>
                          <span className="text-[11px] text-gray-400">
                            {item.preguntasSecuenciales
                              ? "El alumno debe responder una a una sin volver a preguntas anteriores."
                              : "El alumno puede navegar y responder las preguntas en el orden que desee."}
                          </span>
                        </div>
                      )}

                      {/* Objetivos reconfigurables para simulaciones con indicador de suma 100% */}
                      {isSim && item.objectives && item.objectives.length > 0 && (
                        <div className="mt-2 pl-3 border-l-2 border-gray-200">
                          <div className="flex items-center justify-between mb-1.5">
                            <p className="text-[11px] font-semibold" style={{ color: colors.textPrimary }}>
                              Niveles Evaluados:
                            </p>
                            <div className="flex items-center gap-2">
                              <span
                                className={`text-[10px] font-bold px-1.5 py-0.5 rounded flex items-center gap-1 ${
                                  objSumValid
                                    ? "bg-green-50 text-green-700 border border-green-200"
                                    : "bg-amber-50 text-amber-700 border border-amber-200"
                                }`}
                              >
                                {objSumValid ? <Check size={10} /> : <AlertTriangle size={10} />}
                                Suma: {objSum}% {objSumValid ? "" : "(debe ser 100%)"}
                              </span>
                              {!objSumValid && (
                                <button
                                  type="button"
                                  onClick={() => handleRedistributeObjectives(item.id)}
                                  className="text-[10px] font-semibold text-blue-900 underline hover:text-blue-700 cursor-pointer"
                                  title="Distribuir equitativamente los pesos de esta simulación"
                                >
                                  Ajustar a 100%
                                </button>
                              )}
                            </div>
                          </div>
                          <div className="space-y-1.5">
                            {item.objectives.map((obj) => (
                              <div key={obj.id} className="flex items-center justify-between bg-gray-50 px-2 py-1 rounded text-xs">
                                <span className="truncate max-w-[190px]" style={{ color: colors.textSecondary }}>
                                  {obj.name}
                                </span>
                                <div className="flex items-center gap-1">
                                  <span className="text-[10px] text-gray-500">Peso:</span>
                                  <input
                                    type="number"
                                    value={obj.weight}
                                    onChange={(e) =>
                                      updateObjective(item.id, obj.id, "weight", Number(e.target.value) || 0)
                                    }
                                    className="w-12 px-1 py-0.5 rounded border text-[11px] text-center"
                                    style={{ borderColor: colors.border }}
                                  />
                                  <span className="text-[10px] text-gray-500">%</span>
                                </div>
                              </div>
                            ))}
                          </div>
                        </div>
                      )}
                    </div>
                  );
                })}
              </div>
            )}
          </Card>
        </div>
      )}

      {/* Step 2: Settings */}
      {step === 2 && (
        <Card className="max-w-2xl">
          <SectionLabel>Ajustes del Programa</SectionLabel>
          <div className="space-y-6">
            <div>
              <label
                className="block text-sm font-medium mb-3"
                style={{ color: colors.textPrimary }}
              >
                Asignación de Coordinador(es)
              </label>

              {/* Si es coordinador: auto-asignado fijo sin elección */}
              {isCoordinator ? (
                <div className="flex items-center gap-3 p-4 rounded-lg border bg-gray-50 border-gray-200">
                  <div className="w-10 h-10 rounded-full bg-blue-900/10 flex items-center justify-center">
                    <User size={18} className="text-blue-900" />
                  </div>
                  <div className="flex-1">
                    <p className="text-sm font-semibold" style={{ color: colors.textPrimary }}>
                      {user?.name || "Coordinador Actual"}
                    </p>
                    <p className="text-xs text-gray-500">
                      Auto-asignado como coordinador responsable (Propietario)
                    </p>
                  </div>
                  <div className="px-2.5 py-1 bg-blue-100 text-blue-900 rounded text-xs font-bold uppercase tracking-wider">
                    Asignado Fijo
                  </div>
                </div>
              ) : (
                /* Si es Company: selección libre de coordinadores de la empresa */
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  {availableCoordinators.length === 0 ? (
                    <p className="text-xs text-gray-500 col-span-2">
                      No hay coordinadores registrados en esta empresa.
                    </p>
                  ) : (
                    availableCoordinators.map((coord) => {
                      const isLocked = settings.assignNow;
                      const isSelected = isLocked || selectedCoordIds.includes(coord.id);

                      return (
                        <label
                          key={coord.id}
                          className={`flex items-center gap-3 p-3 rounded-lg border transition-all ${
                            isLocked
                              ? "border-gray-200 bg-gray-100/80 cursor-not-allowed opacity-75"
                              : isSelected
                                ? "border-blue-900 bg-blue-50/50 cursor-pointer"
                                : "border-gray-200 hover:border-gray-300 cursor-pointer"
                          }`}
                        >
                          <div
                            className={`w-5 h-5 rounded border flex items-center justify-center transition-colors ${
                              isLocked
                                ? "bg-gray-400 border-gray-400"
                                : isSelected
                                  ? "bg-blue-900 border-blue-900"
                                  : "bg-card border-gray-300"
                            }`}
                          >
                            {isSelected && (
                              <Check size={14} className="text-white" strokeWidth={3} />
                            )}
                            <input
                              type="checkbox"
                              className="hidden"
                              disabled={isLocked}
                              checked={isSelected}
                              onChange={() => toggleCoordinator(coord.id)}
                            />
                          </div>
                          <div>
                            <span
                              className="text-sm font-medium block leading-tight"
                              style={{
                                color: isLocked ? "#4B5563" : isSelected ? colors.primary : colors.textPrimary,
                              }}
                            >
                              {coord.nombre} {coord.apellido}
                            </span>
                            <span className="text-xs text-gray-500">
                              {coord.email || coord.username}
                            </span>
                          </div>
                        </label>
                      );
                    })
                  )}
                </div>
              )}

              {!isCoordinator && (
                <p className="mt-2 text-xs text-gray-500">
                  {settings.assignNow
                    ? "Todos los coordinadores han sido asignados automáticamente debido a la asignación masiva de empresa."
                    : "Selecciona uno o más coordinadores para supervisar y realizar seguimiento a los capacitados."}
                </p>
              )}
            </div>

            <div className="pt-4 border-t border-gray-100 space-y-4">
              {/* Opciones de rendición y reintentos */}
              <div className="p-4 rounded-xl border border-gray-200 bg-white/50 space-y-3">
                <div>
                  <h4 className="text-sm font-semibold" style={{ color: colors.textPrimary }}>
                    Orden de Rendición de Actividades
                  </h4>
                  <p className="text-xs text-gray-500 mt-0.5">
                    Define si los participantes deben rendir los módulos en el orden establecido o en cualquier orden libremente.
                  </p>
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-1">
                  <div
                    onClick={() => setSettings((p) => ({ ...p, rendicionSecuencial: true }))}
                    className={`flex items-start gap-3 p-3.5 rounded-lg border cursor-pointer transition-all ${
                      settings.rendicionSecuencial
                        ? "border-blue-900 bg-blue-50/60 shadow-xs"
                        : "border-gray-200 hover:border-gray-300 bg-gray-50/50"
                    }`}
                  >
                    <div
                      className={`w-4 h-4 mt-0.5 rounded-full border flex items-center justify-center transition-colors ${
                        settings.rendicionSecuencial ? "border-blue-900 bg-blue-900" : "border-gray-300 bg-white"
                      }`}
                    >
                      {settings.rendicionSecuencial && <div className="w-1.5 h-1.5 rounded-full bg-white" />}
                    </div>
                    <div>
                      <span className="text-xs font-bold block" style={{ color: colors.textPrimary }}>
                        Secuencial (Recomendado)
                      </span>
                      <span className="text-[11px] text-gray-500 leading-tight block mt-0.5">
                        Obliga a completar y aprobar cada actividad para desbloquear la siguiente.
                      </span>
                    </div>
                  </div>

                  <div
                    onClick={() => setSettings((p) => ({ ...p, rendicionSecuencial: false }))}
                    className={`flex items-start gap-3 p-3.5 rounded-lg border cursor-pointer transition-all ${
                      !settings.rendicionSecuencial
                        ? "border-blue-900 bg-blue-50/60 shadow-xs"
                        : "border-gray-200 hover:border-gray-300 bg-gray-50/50"
                    }`}
                  >
                    <div
                      className={`w-4 h-4 mt-0.5 rounded-full border flex items-center justify-center transition-colors ${
                        !settings.rendicionSecuencial ? "border-blue-900 bg-blue-900" : "border-gray-300 bg-white"
                      }`}
                    >
                      {!settings.rendicionSecuencial && <div className="w-1.5 h-1.5 rounded-full bg-white" />}
                    </div>
                    <div>
                      <span className="text-xs font-bold block" style={{ color: colors.textPrimary }}>
                        Libre (Cualquier orden)
                      </span>
                      <span className="text-[11px] text-gray-500 leading-tight block mt-0.5">
                        Todas las actividades quedan habilitadas en paralelo desde el inicio.
                      </span>
                    </div>
                  </div>
                </div>
              </div>

              <div className="p-4 rounded-xl border border-gray-200 bg-white/50 space-y-1.5">
                <Toggle
                  label="Permitir reintentar actividades ya aprobadas"
                  checked={settings.permitirReintentarAprobados}
                  onChange={(v) =>
                    setSettings((p) => ({ ...p, permitirReintentarAprobados: v }))
                  }
                />
                <p className="text-xs text-gray-500 pl-13">
                  Permite a los empleados volver a rendir una simulación o examen ya aprobado mientras tengan intentos disponibles. La calificación más alta siempre se conserva.
                </p>
              </div>

              <Toggle
                label="Asignar automáticamente a todos los empleados activos de la empresa"
                checked={settings.assignNow}
                onChange={handleToggleAssignAll}
              />
              <Toggle
                label="Enviar notificación por correo al momento de la asignación"
                checked={settings.notifyOnAssign}
                onChange={(v) =>
                  setSettings((p) => ({ ...p, notifyOnAssign: v }))
                }
              />
            </div>
          </div>
        </Card>
      )}

      {/* Step 3: Review */}
      {step === 3 && (
        <Card className="max-w-2xl">
          <SectionLabel>Revisar y Confirmar</SectionLabel>
          <div className="space-y-5">
            <div className="p-4 rounded-lg" style={{ backgroundColor: colors.bg }}>
              <p
                className="text-xs font-semibold uppercase tracking-wide mb-1"
                style={{ color: colors.textSecondary }}
              >
                Información del Programa
              </p>
              <p className="font-bold text-base" style={{ color: colors.textPrimary }}>
                {basicInfo.name || "(sin nombre)"}
              </p>
              {basicInfo.description && (
                <p className="text-sm mt-1" style={{ color: colors.textSecondary }}>
                  {basicInfo.description}
                </p>
              )}
              <p className="text-xs mt-2 font-medium" style={{ color: colors.textPrimary }}>
                Vigencia: {basicInfo.startDate} → {basicInfo.endDate || "Indefinida"}
              </p>
            </div>

            <div className="p-4 rounded-lg" style={{ backgroundColor: colors.bg }}>
              <div className="flex items-center justify-between mb-2">
                <p
                  className="text-xs font-semibold uppercase tracking-wide"
                  style={{ color: colors.textSecondary }}
                >
                  Contenidos Configurados ({content.length})
                </p>
                <span
                  className="text-xs font-bold"
                  style={{ color: totalWeight === 100 ? colors.success : colors.warning }}
                >
                  Ponderación total: {totalWeight}%
                </span>
              </div>
              <div className="space-y-1.5">
                {content.map((c, idx) => (
                  <div
                    key={`${c.type}-${c.id}`}
                    className="flex items-center justify-between text-sm py-1 border-b border-gray-100 last:border-0"
                  >
                    <div className="flex items-center gap-2">
                      {c.type === "simulation" ? (
                        <Play size={12} style={{ color: colors.primary }} />
                      ) : (
                        <FileText size={12} style={{ color: colors.secondary }} />
                      )}
                      <span className="font-medium" style={{ color: colors.textPrimary }}>
                        {idx + 1}. {c.name}
                      </span>
                    </div>
                    <div className="text-xs text-gray-500 flex items-center gap-1.5 flex-wrap">
                      <span>{c.weight}% peso</span> · <span>máx {c.maxAttempts} intentos</span>
                      {c.type === "exam" && (
                        <>
                          <span>·</span>
                          <span className={c.preguntasSecuenciales ? "text-amber-700 font-medium" : "text-gray-600"}>
                            {c.preguntasSecuenciales ? "Sin retroceso" : "Navegación libre"}
                          </span>
                        </>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            </div>

            {content.some((c) => c.type === "exam") && (
              <div className="p-4 rounded-lg" style={{ backgroundColor: colors.bg }}>
                <p
                  className="text-xs font-semibold uppercase tracking-wide mb-1"
                  style={{ color: colors.textSecondary }}
                >
                  Política de Revisión de Exámenes
                </p>
                <p className="text-sm font-semibold" style={{ color: colors.textPrimary }}>
                  {programReviewPolicy === "NUNCA"
                    ? "Nunca mostrar respuestas correctas (Certificación formal)"
                    : programReviewPolicy === "INMEDIATAMENTE"
                    ? "Inmediatamente tras cada intento (Práctica / Autoevaluación)"
                    : "Solo al aprobar (Recomendado)"}
                </p>
              </div>
            )}

            <div className="p-4 rounded-lg" style={{ backgroundColor: colors.bg }}>
              <p
                className="text-xs font-semibold uppercase tracking-wide mb-1"
                style={{ color: colors.textSecondary }}
              >
                Reglas de Rendición y Reintentos
              </p>
              <div className="space-y-1 text-sm">
                <p style={{ color: colors.textPrimary }}>
                  <span className="font-semibold">Orden:</span>{" "}
                  {settings.rendicionSecuencial
                    ? "Secuencial (en el orden establecido)"
                    : "Libre (en cualquier orden)"}
                </p>
                <p style={{ color: colors.textPrimary }}>
                  <span className="font-semibold">Reintentos de aprobados:</span>{" "}
                  {settings.permitirReintentarAprobados
                    ? "Habilitado (mientras queden intentos)"
                    : "Deshabilitado (solo 1 aprobación)"}
                </p>
              </div>
            </div>

            <div className="p-4 rounded-lg" style={{ backgroundColor: colors.bg }}>
              <p
                className="text-xs font-semibold uppercase tracking-wide mb-1"
                style={{ color: colors.textSecondary }}
              >
                Coordinador(es) Asignados
              </p>
              <p className="text-sm font-medium" style={{ color: colors.textPrimary }}>
                {isCoordinator
                  ? `${user?.name || "Tú"} (Auto-asignado)`
                  : settings.assignNow
                    ? `Todos los coordinadores de la empresa (${availableCoordinators.map((c) => `${c.nombre} ${c.apellido}`).join(", ") || "Todos"})`
                    : availableCoordinators
                        .filter((c) => selectedCoordIds.includes(c.id))
                        .map((c) => `${c.nombre} ${c.apellido}`)
                        .join(", ") || "Ninguno seleccionado"}
              </p>
            </div>

            {/* Acciones Finales */}
            <div className="flex flex-col sm:flex-row gap-3 pt-2">
              {isAlreadyActive ? (
                <PrimaryBtn
                  disabled={saving || totalWeight !== 100}
                  className="flex-1 justify-center"
                  onClick={() => handleSave(false)}
                >
                  {saving ? "Guardando..." : "Guardar"}
                </PrimaryBtn>
              ) : (
                <>
                  <OutlinedBtn
                    disabled={saving}
                    className="flex-1 justify-center"
                    onClick={() => handleSave(false)}
                  >
                    {saving ? "Guardando..." : "Guardar como Borrador"}
                  </OutlinedBtn>
                  <PrimaryBtn
                    disabled={saving || totalWeight !== 100}
                    className="flex-1 justify-center"
                    onClick={() => handleSave(true)}
                  >
                    {saving ? "Activando..." : "Guardar y Activar"}
                  </PrimaryBtn>
                </>
              )}
            </div>
            {totalWeight !== 100 && (
              <p className="text-xs text-center text-amber-600 font-medium">
                * Para activar el programa, la suma de las ponderaciones debe ser 100% (actualmente {totalWeight}%). Puedes guardarlo como borrador en cualquier momento.
              </p>
            )}
          </div>
        </Card>
      )}

      {/* Navegación de Pasos */}
      <div className="flex flex-col sm:flex-row items-center justify-between gap-4 mt-6 max-w-4xl">
        <OutlinedBtn
          onClick={() => {
            if (step === 0) {
              navigate(basePath);
            } else {
              setStep((s) => s - 1);
            }
          }}
        >
          {step === 0 ? "Cancelar" : "← Atrás"}
        </OutlinedBtn>

        {step === 1 && totalWeight !== 100 && (
          <div className="flex items-center gap-1.5 text-xs text-amber-700 font-semibold bg-amber-50 px-3.5 py-2 rounded-lg border border-amber-300">
            <AlertTriangle size={15} className="text-amber-600 shrink-0" />
            La suma de ponderaciones debe ser 100% (actual: {totalWeight}%) para poder avanzar.
          </div>
        )}

        {step === 0 && basicInfo.startDate && basicInfo.endDate && basicInfo.endDate < basicInfo.startDate && (
          <div className="flex items-center gap-1.5 text-xs text-rose-700 font-semibold bg-rose-50 px-3.5 py-2 rounded-lg border border-rose-300">
            <AlertTriangle size={15} className="text-rose-600 shrink-0" />
            La fecha fin estimada no puede ser anterior a la fecha de inicio.
          </div>
        )}

        {step < 3 && (
          <PrimaryBtn
            disabled={
              (step === 0 && Boolean(basicInfo.startDate && basicInfo.endDate && basicInfo.endDate < basicInfo.startDate)) ||
              (step === 1 && (totalWeight !== 100 || content.length === 0))
            }
            onClick={handleNextStep}
          >
            Siguiente <ChevronRight size={16} />
          </PrimaryBtn>
        )}
      </div>
    </div>
  );
}
