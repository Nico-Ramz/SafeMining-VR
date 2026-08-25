// @ts-nocheck
import { useState, useEffect } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { 
  Building2, 
  Mail, 
  Hash, 
  Calendar, 
  Shield, 
  Users, 
  Pencil, 
  ArrowLeft, 
  Loader2, 
  CheckCircle2, 
  XCircle,
  Briefcase
} from "lucide-react";
import { 
  Breadcrumb, 
  PageHeader, 
  PrimaryBtn, 
  OutlinedBtn, 
  Card, 
  colors, 
  SectionLabel, 
  Avatar, 
  StatusBadge,
  Toast 
} from "../shared";
import { CompanyService } from "../../services";
import type { IUser, IEmpresa } from "../../types";

export function CompanyView() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();

  const [company, setCompany] = useState<IEmpresa | null>(null);
  const [admins, setAdmins] = useState<IUser[]>([]);
  const [users, setUsers] = useState<IUser[]>([]);
  
  const [loading, setLoading] = useState(true);
  const [loadingAdmins, setLoadingAdmins] = useState(true);
  const [loadingUsers, setLoadingUsers] = useState(true);
  const [toast, setToast] = useState<{ message: string; type: 'success' | 'error' } | null>(null);

  const fetchCompanyData = async () => {
    if (!id) return;
    try {
      setLoading(true);
      const data = await CompanyService.getById(id);
      setCompany(data);
    } catch (err: any) {
      console.error("Error al cargar detalles de la empresa:", err);
      setToast({ message: "No se pudo cargar la información de la empresa", type: "error" });
    } finally {
      setLoading(false);
    }
  };

  const fetchAdmins = async () => {
    if (!id) return;
    try {
      setLoadingAdmins(true);
      const data = await CompanyService.getCompanyAdmins(id);
      setAdmins(data || []);
    } catch (err: any) {
      console.error("Error al cargar administradores:", err);
    } finally {
      setLoadingAdmins(false);
    }
  };

  const fetchUsers = async () => {
    if (!id) return;
    try {
      setLoadingUsers(true);
      const data = await CompanyService.getCompanyUsers(id);
      setUsers(data || []);
    } catch (err: any) {
      console.error("Error al cargar usuarios:", err);
    } finally {
      setLoadingUsers(false);
    }
  };

  useEffect(() => {
    fetchCompanyData();
    fetchAdmins();
    fetchUsers();
  }, [id]);

  if (loading) {
    return (
      <div className="flex flex-col items-center justify-center py-24 gap-3">
        <Loader2 className="animate-spin text-primary" size={36} style={{ color: colors.primary }} />
        <p className="text-sm font-medium" style={{ color: colors.textSecondary }}>Cargando información de la empresa...</p>
      </div>
    );
  }

  if (!company) {
    return (
      <div className="p-8 text-center">
        <p className="text-sm text-gray-500 mb-4">No se encontró la empresa solicitada.</p>
        <OutlinedBtn onClick={() => navigate("/admin/companies")}>Volver a Empresas</OutlinedBtn>
      </div>
    );
  }

  return (
    <div className="pb-12">
      {/* Breadcrumb */}
      <Breadcrumb items={[
        { label: "Empresas", onClick: () => navigate("/admin/companies") },
        { label: company.razonSocialEmpresa || "Detalle de Empresa" }
      ]} />

      {/* Header */}
      <PageHeader
        title={company.razonSocialEmpresa}
        subtitle={company.nombreComercial ? `${company.nombreComercial} • CUIT: ${company.cuitEmpresa}` : `CUIT: ${company.cuitEmpresa}`}
        actions={
          <div className="flex items-center gap-3">
            <OutlinedBtn onClick={() => navigate("/admin/companies")} className="flex items-center gap-2">
              <ArrowLeft size={16} /> Volver
            </OutlinedBtn>
            <PrimaryBtn onClick={() => navigate(`/admin/companies/${id}`)} className="flex items-center gap-2">
              <Pencil size={16} /> Editar Empresa
            </PrimaryBtn>
          </div>
        }
      />

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left Column (2 Cols): Details, Admins, Users */}
        <div className="lg:col-span-2 space-y-6">
          
          {/* Card: Información General */}
          <Card>
            <div className="flex items-center justify-between mb-4 pb-3 border-b" style={{ borderColor: colors.border }}>
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-xl flex items-center justify-center" style={{ backgroundColor: `color-mix(in srgb, ${colors.primary} 10%, transparent)` }}>
                  <Building2 size={20} style={{ color: colors.primary }} />
                </div>
                <div>
                  <h2 className="text-base font-bold" style={{ color: colors.textPrimary }}>Información General</h2>
                  <p className="text-xs" style={{ color: colors.textSecondary }}>Datos fiscales y de contacto</p>
                </div>
              </div>
              <StatusBadge status={company.activo ? "active" : "inactive"} />
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-6 mt-2">
              <div>
                <span className="text-xs font-semibold uppercase tracking-wider block mb-1" style={{ color: colors.textSecondary }}>
                  Razón Social
                </span>
                <p className="text-sm font-medium" style={{ color: colors.textPrimary }}>
                  {company.razonSocialEmpresa || "-"}
                </p>
              </div>

              <div>
                <span className="text-xs font-semibold uppercase tracking-wider block mb-1" style={{ color: colors.textSecondary }}>
                  Nombre Comercial (Trade Name)
                </span>
                <p className="text-sm font-medium" style={{ color: colors.textPrimary }}>
                  {company.nombreComercial || "-"}
                </p>
              </div>

              <div>
                <span className="text-xs font-semibold uppercase tracking-wider block mb-1" style={{ color: colors.textSecondary }}>
                  CUIT
                </span>
                <div className="flex items-center gap-1.5 font-mono text-sm font-medium" style={{ color: colors.textPrimary }}>
                  <Hash size={14} style={{ color: colors.textSecondary }} />
                  {company.cuitEmpresa || "-"}
                </div>
              </div>

              <div>
                <span className="text-xs font-semibold uppercase tracking-wider block mb-1" style={{ color: colors.textSecondary }}>
                  Correo Electrónico de Contacto
                </span>
                <div className="flex items-center gap-1.5 text-sm font-medium" style={{ color: colors.textPrimary }}>
                  <Mail size={14} style={{ color: colors.textSecondary }} />
                  <a href={`mailto:${company.mailEmpresa}`} className="hover:underline text-blue-600">
                    {company.mailEmpresa || "-"}
                  </a>
                </div>
              </div>
            </div>
          </Card>

          {/* Card: Administradores de Empresa */}
          <Card>
            <div className="flex items-center justify-between mb-4 pb-3 border-b" style={{ borderColor: colors.border }}>
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-xl flex items-center justify-center bg-orange-50 text-orange-600">
                  <Shield size={20} />
                </div>
                <div>
                  <h2 className="text-base font-bold flex items-center gap-2" style={{ color: colors.textPrimary }}>
                    Administradores de Empresa
                    <span className="text-xs px-2 py-0.5 rounded-full font-semibold bg-orange-100 text-orange-700">
                      {admins.length}
                    </span>
                  </h2>
                  <p className="text-xs" style={{ color: colors.textSecondary }}>Cuentas con rol ROLE_COMPANY para administrar la entidad</p>
                </div>
              </div>
            </div>

            <div className="space-y-3">
              {loadingAdmins ? (
                <div className="py-6 flex justify-center items-center gap-2">
                  <Loader2 className="animate-spin text-primary" size={18} style={{ color: colors.primary }} />
                  <span className="text-xs text-gray-500">Cargando administradores...</span>
                </div>
              ) : admins.length === 0 ? (
                <div className="p-6 text-center border-2 border-dashed rounded-xl" style={{ borderColor: colors.border }}>
                  <p className="text-sm font-medium text-gray-500 mb-1">Sin administradores asignados</p>
                  <p className="text-xs text-gray-400">Puedes asignar administradores editando la empresa.</p>
                </div>
              ) : (
                admins.map(a => (
                  <div 
                    key={a.id} 
                    className="flex items-center justify-between p-3.5 rounded-xl border bg-card transition-colors hover:bg-slate-50"
                    style={{ borderColor: colors.border }}
                  >
                    <div className="flex items-center gap-3">
                      <Avatar name={a.username} size={40} />
                      <div>
                        <div className="text-sm font-semibold flex items-center gap-2" style={{ color: colors.textPrimary }}>
                          {a.username}
                          <span className="text-[10px] uppercase font-bold px-2 py-0.5 rounded bg-orange-100 text-orange-700 border border-orange-200">
                            Admin Empresa
                          </span>
                        </div>
                        <div className="text-xs text-gray-500 flex items-center gap-1.5 mt-0.5">
                          <Mail size={12} /> {a.email}
                        </div>
                      </div>
                    </div>
                    <StatusBadge status={a.fechaHoraBaja ? "inactive" : "active"} />
                  </div>
                ))
              )}
            </div>
          </Card>

          {/* Card: Personal y Usuarios de la Empresa */}
          <Card>
            <div className="flex items-center justify-between mb-4 pb-3 border-b" style={{ borderColor: colors.border }}>
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-xl flex items-center justify-center bg-blue-50 text-blue-600">
                  <Users size={20} />
                </div>
                <div>
                  <h2 className="text-base font-bold flex items-center gap-2" style={{ color: colors.textPrimary }}>
                    Personal y Usuarios Asignados
                    <span className="text-xs px-2 py-0.5 rounded-full font-semibold bg-blue-100 text-blue-700">
                      {users.length}
                    </span>
                  </h2>
                  <p className="text-xs" style={{ color: colors.textSecondary }}>Coordinadores, instructores y empleados de esta empresa</p>
                </div>
              </div>
            </div>

            <div className="space-y-3">
              {loadingUsers ? (
                <div className="py-6 flex justify-center items-center gap-2">
                  <Loader2 className="animate-spin text-primary" size={18} style={{ color: colors.primary }} />
                  <span className="text-xs text-gray-500">Cargando personal...</span>
                </div>
              ) : users.length === 0 ? (
                <div className="p-6 text-center border-2 border-dashed rounded-xl" style={{ borderColor: colors.border }}>
                  <p className="text-sm font-medium text-gray-500 mb-1">Sin personal registrado</p>
                  <p className="text-xs text-gray-400">Esta empresa no cuenta aún con empleados o coordinadores asignados.</p>
                </div>
              ) : (
                users.map(u => (
                  <div 
                    key={u.id} 
                    className="flex items-center justify-between p-3.5 rounded-xl border bg-card transition-colors hover:bg-slate-50"
                    style={{ borderColor: colors.border }}
                  >
                    <div className="flex items-center gap-3">
                      <Avatar name={u.username} size={40} />
                      <div>
                        <div className="text-sm font-semibold flex items-center gap-2" style={{ color: colors.textPrimary }}>
                          {u.username}
                        </div>
                        <div className="text-xs text-gray-500 flex items-center gap-1.5 mt-0.5">
                          <Mail size={12} /> {u.email}
                        </div>
                        <div className="flex flex-wrap gap-1 mt-1.5">
                          {u.roles?.map(r => (
                            <span 
                              key={r} 
                              className={`px-2 py-0.5 text-[10px] font-semibold rounded border ${
                                r === "ROLE_COORDINATOR" 
                                  ? "bg-purple-50 text-purple-700 border-purple-200" 
                                  : "bg-blue-50 text-blue-700 border-blue-200"
                              }`}
                            >
                              {r === "ROLE_COORDINATOR" ? "Coordinador" : r === "ROLE_USER" ? "Empleado" : r}
                            </span>
                          ))}
                        </div>
                      </div>
                    </div>
                    <StatusBadge status={u.fechaHoraBaja ? "inactive" : "active"} />
                  </div>
                ))
              )}
            </div>
          </Card>
        </div>

        {/* Right Column (1 Col): Summary, Timestamps & Quick Actions */}
        <div className="space-y-6">
          <Card>
            <h3 className="font-semibold text-sm mb-4" style={{ color: colors.textPrimary }}>
              Resumen de la Empresa
            </h3>
            
            <div className="space-y-3.5 text-sm">
              <div className="flex justify-between items-center py-1 border-b" style={{ borderColor: colors.border }}>
                <span style={{ color: colors.textSecondary }}>Identificador (ID)</span>
                <span className="font-mono font-bold" style={{ color: colors.primary }}>#{id}</span>
              </div>
              
              <div className="flex justify-between items-center py-1 border-b" style={{ borderColor: colors.border }}>
                <span style={{ color: colors.textSecondary }}>Estado General</span>
                <span className="font-medium">
                  {company.activo ? (
                    <span className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-700 bg-emerald-50 px-2 py-0.5 rounded-full border border-emerald-200">
                      <CheckCircle2 size={12} /> Activa
                    </span>
                  ) : (
                    <span className="inline-flex items-center gap-1 text-xs font-semibold text-rose-700 bg-rose-50 px-2 py-0.5 rounded-full border border-rose-200">
                      <XCircle size={12} /> Inactiva
                    </span>
                  )}
                </span>
              </div>

              <div className="flex justify-between items-center py-1 border-b" style={{ borderColor: colors.border }}>
                <span style={{ color: colors.textSecondary }}>Administradores</span>
                <span className="font-semibold" style={{ color: colors.textPrimary }}>{admins.length}</span>
              </div>

              <div className="flex justify-between items-center py-1 border-b" style={{ borderColor: colors.border }}>
                <span style={{ color: colors.textSecondary }}>Total Personal</span>
                <span className="font-semibold" style={{ color: colors.textPrimary }}>{users.length}</span>
              </div>

              <div className="flex justify-between items-center py-1 border-b" style={{ borderColor: colors.border }}>
                <span className="flex items-center gap-1" style={{ color: colors.textSecondary }}>
                  <Calendar size={13} /> Fecha de Registro
                </span>
                <span className="text-xs font-medium" style={{ color: colors.textPrimary }}>
                  {company.fechaAltaEmpresa 
                    ? new Date(company.fechaAltaEmpresa).toLocaleDateString("es-ES", { year: "numeric", month: "long", day: "numeric" }) 
                    : "-"}
                </span>
              </div>

              {company.fechaBajaEmpresa && (
                <div className="flex justify-between items-center py-1 border-b" style={{ borderColor: colors.border }}>
                  <span className="flex items-center gap-1 text-rose-600">
                    <Calendar size={13} /> Fecha de Baja
                  </span>
                  <span className="text-xs font-medium text-rose-600">
                    {new Date(company.fechaBajaEmpresa).toLocaleDateString("es-ES", { year: "numeric", month: "long", day: "numeric" })}
                  </span>
                </div>
              )}
            </div>
          </Card>
        </div>
      </div>

      {toast && <Toast message={toast.message} type={toast.type} onClose={() => setToast(null)} />}
    </div>
  );
}
