import React, { createContext, useContext, useState, useEffect, useCallback } from "react";
import { GlobalConfigService, PublicBrandingDto } from "../services/GlobalConfigService";

interface BrandingContextType {
  branding: PublicBrandingDto;
  loading: boolean;
  refreshBranding: () => Promise<void>;
  updateBrandingState: (updated: Partial<PublicBrandingDto>) => void;
}

const DEFAULT_BRANDING: PublicBrandingDto = {
  nombrePlataforma: "SafeMining VR",
  razonSocialEmisor: "SafeMining Corp.",
  correoContacto: "admin@safemining.com",
  logoUrl: ""
};

const BrandingContext = createContext<BrandingContextType>({
  branding: DEFAULT_BRANDING,
  loading: true,
  refreshBranding: async () => {},
  updateBrandingState: () => {}
});

export const BrandingProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [branding, setBranding] = useState<PublicBrandingDto>(() => {
    try {
      const cached = localStorage.getItem("platform_branding");
      if (cached) {
        return JSON.parse(cached);
      }
    } catch (e) {
      // ignore
    }
    return DEFAULT_BRANDING;
  });
  const [loading, setLoading] = useState(true);

  const refreshBranding = useCallback(async () => {
    try {
      const data = await GlobalConfigService.getPublicBranding();
      if (data && data.nombrePlataforma) {
        setBranding(data);
        try {
          localStorage.setItem("platform_branding", JSON.stringify(data));
        } catch (storageErr) {
          console.warn("No se pudo cachear platform_branding en localStorage (posible límite de cuota)", storageErr);
        }
      }
    } catch (err) {
      // Si falla o la red no responde, mantiene el cache o fallback por defecto
      console.warn("No se pudo cargar la identidad de marca del servidor, usando configuración local", err);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    refreshBranding();
  }, [refreshBranding]);

  const updateBrandingState = useCallback((updated: Partial<PublicBrandingDto>) => {
    setBranding((prev) => {
      const next = { ...prev, ...updated };
      try {
        localStorage.setItem("platform_branding", JSON.stringify(next));
      } catch (storageErr) {
        console.warn("No se pudo cachear platform_branding en localStorage", storageErr);
      }
      return next;
    });
  }, []);

  return (
    <BrandingContext.Provider value={{ branding, loading, refreshBranding, updateBrandingState }}>
      {children}
    </BrandingContext.Provider>
  );
};

export const useBranding = () => useContext(BrandingContext);
