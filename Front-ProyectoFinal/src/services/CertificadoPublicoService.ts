import { ICertificadoValidacionResponse } from "../types/certificado-validacion.types";

const BASE_URL = "http://localhost:8080/api/v1/public/certificados";

export const CertificadoPublicoService = {
  validarPorCodigo: async (codigo: string): Promise<ICertificadoValidacionResponse> => {
    const encoded = encodeURIComponent(codigo.trim());
    const res = await fetch(`${BASE_URL}/validar/${encoded}`, {
      method: "GET",
      headers: {
        "Accept": "application/json"
      }
    });
    if (!res.ok) {
      const errData = await res.json().catch(() => null);
      throw new Error(errData?.mensaje || "Error al validar el certificado.");
    }
    return res.json();
  },

  validarPorArchivo: async (file: File): Promise<ICertificadoValidacionResponse> => {
    const formData = new FormData();
    formData.append("archivo", file);

    const res = await fetch(`${BASE_URL}/validar-documento`, {
      method: "POST",
      body: formData
    });
    if (!res.ok) {
      const errData = await res.json().catch(() => null);
      throw new Error(errData?.mensaje || "Error al validar el documento PDF.");
    }
    return res.json();
  }
};
