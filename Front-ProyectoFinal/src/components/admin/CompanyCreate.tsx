// @ts-nocheck
import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { PageHeader, PrimaryBtn, OutlinedBtn, InputField, SectionLabel, Card, Breadcrumb, Toast, colors } from "../shared";
import { CompanyService } from "../../services";

export function CompanyCreate() {
  const navigate = useNavigate();

  const [form, setForm] = useState({
    razonSocialEmpresa: "",
    cuitEmpresa: "",
    mailEmpresa: "",
  });
  
  const [loading, setLoading] = useState(false);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [toast, setToast] = useState<{ message: string; type: 'success' | 'error' } | null>(null);

  const validate = () => {
    const newErrors: Record<string, string> = {};
    if (!form.razonSocialEmpresa.trim()) {
      newErrors.razonSocialEmpresa = "La Razón Social es obligatoria";
    }
    
    if (!form.cuitEmpresa.trim()) {
      newErrors.cuitEmpresa = "El CUIT es obligatorio";
    } else if (!/^\d{2}-\d{8}-\d{1}$/.test(form.cuitEmpresa.trim())) {
      newErrors.cuitEmpresa = "El CUIT debe tener el formato XX-XXXXXXXX-X";
    }

    if (!form.mailEmpresa.trim()) {
      newErrors.mailEmpresa = "El Correo Electrónico de Contacto es obligatorio";
    } else if (!/\S+@\S+\.\S+/.test(form.mailEmpresa.trim())) {
      newErrors.mailEmpresa = "El formato del correo electrónico es inválido";
    }

    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleSave = async () => {
    if (!validate()) {
      setToast({ message: "Por favor corrija los errores en el formulario", type: 'error' });
      return;
    }

    try {
      setLoading(true);
      await CompanyService.create({
        razonSocialEmpresa: form.razonSocialEmpresa.trim(),
        mailEmpresa: form.mailEmpresa.trim(),
        cuitEmpresa: form.cuitEmpresa.trim(),
      });

      setToast({ 
        message: "Empresa creada exitosamente", 
        type: 'success' 
      });
      
      setTimeout(() => { 
        navigate("/admin/companies"); 
      }, 1500);
    } catch (err: any) {
      console.error("Error al crear empresa:", err);
      const errMsg = err?.message || "Error al crear la empresa. Verifique que el CUIT no esté duplicado.";
      setToast({ message: errMsg, type: 'error' });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div>
      <Breadcrumb items={[
        { label: "Empresas", onClick: () => navigate("/admin/companies") },
        { label: "Nueva Empresa" }
      ]} />

      <PageHeader
        title="Nueva Empresa"
        subtitle="Registrar una nueva empresa en la plataforma"
        actions={
          <>
            <OutlinedBtn onClick={() => navigate("/admin/companies")} disabled={loading}>Cancelar</OutlinedBtn>
            <PrimaryBtn onClick={handleSave} disabled={loading}>
              {loading ? "Creando..." : "Crear Empresa"}
            </PrimaryBtn>
          </>
        }
      />

      <div className="max-w-3xl space-y-6">
        <Card>
          <SectionLabel>Información de la Empresa</SectionLabel>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-5 mt-4">
            <InputField 
              label="Razón Social" 
              value={form.razonSocialEmpresa} 
              onChange={v => {
                setForm(p => ({ ...p, razonSocialEmpresa: v }));
                if (errors.razonSocialEmpresa) setErrors(p => ({ ...p, razonSocialEmpresa: "" }));
              }} 
              required 
              placeholder="Ej: Minera Andina S.A."
              error={errors.razonSocialEmpresa}
            />
            <InputField 
              label="CUIT" 
              value={form.cuitEmpresa} 
              onChange={v => {
                setForm(p => ({ ...p, cuitEmpresa: v }));
                if (errors.cuitEmpresa) setErrors(p => ({ ...p, cuitEmpresa: "" }));
              }} 
              required 
              placeholder="XX-XXXXXXXX-X" 
              error={errors.cuitEmpresa}
            />
            <div className="md:col-span-2">
              <InputField 
                label="Correo Electrónico de Contacto" 
                type="email" 
                value={form.mailEmpresa} 
                onChange={v => {
                  setForm(p => ({ ...p, mailEmpresa: v }));
                  if (errors.mailEmpresa) setErrors(p => ({ ...p, mailEmpresa: "" }));
                }} 
                required 
                placeholder="contacto@empresa.com"
                error={errors.mailEmpresa}
              />
            </div>
          </div>
        </Card>
      </div>

      {toast && <Toast message={toast.message} type={toast.type} onClose={() => setToast(null)} />}
    </div>
  );
}
