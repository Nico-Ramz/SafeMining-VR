import React, { useEffect, useRef } from 'react';
import { Box, Dialog, IconButton, useTheme } from '@mui/material';
import CloseIcon from '@mui/icons-material/Close';
import './DemoPresentation.css';

interface DemoPresentationProps {
  open: boolean;
  onClose: () => void;
}

export default function DemoPresentation({ open, onClose }: DemoPresentationProps) {
  const scrollContainerRef = useRef<HTMLDivElement>(null);
  const contentOverlayRef = useRef<HTMLDivElement>(null);
  const theme = useTheme();

  // Intersection Observer for fade-in texts
  useEffect(() => {
    if (!open) return;

    let observer: IntersectionObserver;

    // Small delay to ensure the DOM is fully rendered and painted inside the Dialog Portal
    const timer = setTimeout(() => {
      const observerOptions = {
        root: null, // Using the viewport as root is more robust for fullScreen Dialogs
        rootMargin: '0px',
        threshold: 0.1, // Lower threshold ensures the visibility triggers more easily
      };

      observer = new IntersectionObserver((entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add('is-visible');
          } else {
            entry.target.classList.remove('is-visible');
          }
        });
      }, observerOptions);

      if (contentOverlayRef.current) {
        const steps = contentOverlayRef.current.querySelectorAll('.demo-step');
        steps.forEach((step) => observer.observe(step));
      }
    }, 100);

    return () => {
      clearTimeout(timer);
      if (observer) observer.disconnect();
    };
  }, [open]);

  return (
    <Dialog fullScreen open={open} onClose={onClose}>
      <Box
        ref={scrollContainerRef}
        className="demo-presentation-root"
        style={{ '--primary-color': theme.palette.primary.main } as React.CSSProperties}
      >
        <IconButton
          onClick={onClose}
          sx={{
            position: 'fixed',
            top: 20,
            right: 20,
            color: '#fff',
            zIndex: 10001,
            bgcolor: 'rgba(0,0,0,0.5)',
            '&:hover': { bgcolor: 'rgba(0,0,0,0.8)' },
          }}
        >
          <CloseIcon />
        </IconButton>

        <div className="content-overlay" ref={contentOverlayRef}>
          <div className="demo-step hero">
            <h1 className="hero-title">
              TRACKER<span className="primary-text">TRUCK</span>
            </h1>
            <p className="hero-subtitle">
              SISTEMA DE GESTIÓN LOGÍSTICA
            </p>
            <div className="scroll-indicator">↓</div>
          </div>

          <div className="demo-step">
            <h2 className="module-title">Trazabilidad</h2>
            <p>Registro de cada cambio de estado del neumatico, Historial de estados, fechas y origen del cambio</p>
          </div>

          <div className="demo-step">
            <h2 className="module-title">Alertas</h2>
            <p>Sistema reactivo. Generación automática de alertas ante incongruencias de estados y disparos de alarmas críticas por neumáticos faltantes al regreso de un viaje.</p>
          </div>

          <div className="demo-step">
            <h2 className="module-title">Viajes</h2>
            <p>Registro automático en portones mediante escáneres RFID de ida y vuelta. El sistema contempla y registra de forma transparente los viajes y traslados, sin destino definido o definido a distintas sucursales</p>
          </div>

          <div className="demo-step">
            <h2 className="module-title">Inventario</h2>
            <p>Control de stock integral del neumatico y cambio de estado manualmente Gestión manual de neumaticos. Sabemos donde se encuentra cada neumatico en cada momento</p>
          </div>

          <div className="demo-step">
            <h2 className="module-title">Vehículos</h2>
            <p>Gestión del parque automotor. Permite el ABM de vehículos y la asignación directa de neumáticos específicos según el rodado seleccionado.</p>
          </div>

          <div className="demo-step">
            <h2 className="module-title">Tipo de Vehículo</h2>
            <p>Configuración de matrices. Permite parametrizar el tipo de vehículo, definiendo su distribución de ejes y la cantidad exacta de neumáticos que requiere la unidad.</p>
          </div>

          <div className="demo-step">
            <h2 className="module-title">Seguridad</h2>
            <p>Control de accesos y auditoría. Gestión integral de usuarios, asignación de roles y administración de cuentas.</p>
          </div>

          <div className="footer-space"></div>
        </div>
      </Box>
    </Dialog>
  );
}
