package org.example.service;

import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.opencsv.CSVWriter;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.reportes.*;
import org.springframework.stereotype.Service;

import java.awt.*;
import java.io.ByteArrayOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
@Slf4j
public class ExportacionService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // Colors for PDF styling
    private static final Color HEADER_BG = new Color(30, 58, 138); // Deep Blue (#1E3A8A)
    private static final Color HEADER_TEXT = Color.WHITE;
    private static final Color ROW_EVEN = Color.WHITE;
    private static final Color ROW_ODD = new Color(243, 244, 246); // Light Gray (#F3F4F6)
    private static final Color BORDER_COLOR = new Color(209, 213, 219); // (#D1D5DB)

    // Fonts
    private static final Font TITLE_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15, new Color(17, 24, 39));
    private static final Font SUBTITLE_FONT = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(107, 114, 128));
    private static final Font SECTION_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, new Color(31, 41, 55));
    private static final Font TABLE_HEADER_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, HEADER_TEXT);
    private static final Font TABLE_DATA_FONT = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, new Color(31, 41, 55));
    private static final Font TABLE_DATA_BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, new Color(31, 41, 55));

    // =========================================================================
    // 0. AUDITORÍA (CSV)
    // =========================================================================

    public byte[] exportarAuditoriaCsv(List<AuditoriaService.AuditRecordResponse> records) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            writeUtf8Bom(baos);
            try (OutputStreamWriter osw = new OutputStreamWriter(baos, StandardCharsets.UTF_8);
                 CSVWriter writer = new CSVWriter(osw)) {

                String[] headers = {
                        "ID", "Fecha", "Tipo Evento", "Entidad",
                        "Nombre Afectado", "Empresa", "Responsable", "Detalle"
                };
                writer.writeNext(headers);

                if (records != null) {
                    for (AuditoriaService.AuditRecordResponse r : records) {
                        String[] row = {
                                safeString(r.id),
                                safeString(r.date),
                                safeString(r.eventType),
                                safeString(r.entityType),
                                safeString(r.entityName),
                                safeString(r.company),
                                safeString(r.responsible),
                                safeString(r.detail)
                        };
                        writer.writeNext(row);
                    }
                }
                writer.flush();
            }
            return baos.toByteArray();
        } catch (Exception ex) {
            log.error("Error generando CSV de auditoría", ex);
            throw new RuntimeException("Error generando archivo CSV de auditoría: " + ex.getMessage(), ex);
        }
    }

    // =========================================================================
    // 1. REPORTE EMPLEADOS (CSV & PDF)
    // =========================================================================

    public byte[] exportarEmpleadosCsv(List<ReporteEmpleadoDTO> empleados) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            writeUtf8Bom(baos);
            try (OutputStreamWriter osw = new OutputStreamWriter(baos, StandardCharsets.UTF_8);
                 CSVWriter writer = new CSVWriter(osw)) {

                String[] headers = {
                        "ID Empleado", "Nombre Completo", "Email", "Empresa",
                        "ID Programa", "Programa", "Estado Programa", "Progreso (%)",
                        "Nota Final", "Nota Simulación", "Nota Examen",
                        "Simulaciones Aprobadas", "Total Simulaciones",
                        "Exámenes Aprobados", "Total Exámenes",
                        "Total Intentos", "Última Actividad"
                };
                writer.writeNext(headers);

                for (ReporteEmpleadoDTO e : empleados) {
                    String[] row = {
                            e.getIdEmpleado() != null ? String.valueOf(e.getIdEmpleado()) : "",
                            safeString(e.getNombreCompleto()),
                            safeString(e.getEmail()),
                            safeString(e.getEmpresaNombre()),
                            e.getIdPrograma() != null ? String.valueOf(e.getIdPrograma()) : "",
                            safeString(e.getNombrePrograma()),
                            safeString(e.getEstadoPrograma()),
                            e.getProgresoPorcentaje() != null ? String.format(Locale.US, "%.1f%%", e.getProgresoPorcentaje()) : "0.0%",
                            e.getNotaFinal() != null ? String.format(Locale.US, "%.2f", e.getNotaFinal()) : "-",
                            e.getNotaSimulacion() != null ? String.format(Locale.US, "%.2f", e.getNotaSimulacion()) : "-",
                            e.getNotaExamen() != null ? String.format(Locale.US, "%.2f", e.getNotaExamen()) : "-",
                            String.valueOf(e.getSimulacionesAprobadas() != null ? e.getSimulacionesAprobadas() : 0),
                            String.valueOf(e.getTotalSimulaciones() != null ? e.getTotalSimulaciones() : 0),
                            String.valueOf(e.getExamenesAprobados() != null ? e.getExamenesAprobados() : 0),
                            String.valueOf(e.getTotalExamenes() != null ? e.getTotalExamenes() : 0),
                            String.valueOf(e.getTotalIntentos() != null ? e.getTotalIntentos() : 0),
                            e.getUltimaActividad() != null ? e.getUltimaActividad().format(DATE_TIME_FORMATTER) : "-"
                    };
                    writer.writeNext(row);
                }
                writer.flush();
            }
            return baos.toByteArray();
        } catch (Exception ex) {
            log.error("Error generando CSV de empleados", ex);
            throw new RuntimeException("Error generando archivo CSV de empleados: " + ex.getMessage(), ex);
        }
    }

    public byte[] exportarEmpleadosPdf(List<ReporteEmpleadoDTO> empleados) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate(), 20, 20, 25, 25);
            PdfWriter.getInstance(document, baos);
            document.open();

            // Header Section
            addDocumentHeader(document, "SafeMining VR - Reporte de Desempeño por Empleado",
                    "Listado detallado de progreso, notas e intentos por empleado.");

            // Table Section
            float[] columnWidths = {13f, 13f, 14f, 10f, 8f, 7f, 7f, 7f, 6f, 6f, 9f};
            PdfPTable table = new PdfPTable(columnWidths);
            table.setWidthPercentage(100f);
            table.setSpacingBefore(10f);

            String[] headers = {
                    "Empleado", "Empresa", "Programa", "Estado",
                    "Progreso", "Nota Fin.", "Nota Sim.", "Nota Ex.",
                    "Sim. Apr.", "Ex. Apr.", "Última Act."
            };

            for (String h : headers) {
                table.addCell(createHeaderCell(h));
            }

            int rowIndex = 0;
            for (ReporteEmpleadoDTO e : empleados) {
                Color bg = (rowIndex % 2 == 0) ? ROW_EVEN : ROW_ODD;
                table.addCell(createDataCell(safeString(e.getNombreCompleto()), bg, Element.ALIGN_LEFT));
                table.addCell(createDataCell(safeString(e.getEmpresaNombre()), bg, Element.ALIGN_LEFT));
                table.addCell(createDataCell(safeString(e.getNombrePrograma()), bg, Element.ALIGN_LEFT));
                table.addCell(createDataCell(safeString(e.getEstadoPrograma()), bg, Element.ALIGN_CENTER));
                table.addCell(createDataCell(e.getProgresoPorcentaje() != null ? String.format(Locale.US, "%.1f%%", e.getProgresoPorcentaje()) : "0.0%", bg, Element.ALIGN_RIGHT));
                table.addCell(createDataCell(e.getNotaFinal() != null ? String.format(Locale.US, "%.1f", e.getNotaFinal()) : "-", bg, Element.ALIGN_RIGHT));
                table.addCell(createDataCell(e.getNotaSimulacion() != null ? String.format(Locale.US, "%.1f", e.getNotaSimulacion()) : "-", bg, Element.ALIGN_RIGHT));
                table.addCell(createDataCell(e.getNotaExamen() != null ? String.format(Locale.US, "%.1f", e.getNotaExamen()) : "-", bg, Element.ALIGN_RIGHT));
                table.addCell(createDataCell((e.getSimulacionesAprobadas() != null ? e.getSimulacionesAprobadas() : 0) + "/" + (e.getTotalSimulaciones() != null ? e.getTotalSimulaciones() : 0), bg, Element.ALIGN_CENTER));
                table.addCell(createDataCell((e.getExamenesAprobados() != null ? e.getExamenesAprobados() : 0) + "/" + (e.getTotalExamenes() != null ? e.getTotalExamenes() : 0), bg, Element.ALIGN_CENTER));
                table.addCell(createDataCell(e.getUltimaActividad() != null ? e.getUltimaActividad().format(DATE_FORMATTER) : "-", bg, Element.ALIGN_CENTER));
                rowIndex++;
            }

            if (empleados.isEmpty()) {
                PdfPCell emptyCell = new PdfPCell(new Phrase("No hay registros de desempeño de empleados disponibles.", TABLE_DATA_FONT));
                emptyCell.setColspan(headers.length);
                emptyCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                emptyCell.setPadding(10f);
                emptyCell.setBorderColor(BORDER_COLOR);
                table.addCell(emptyCell);
            }

            document.add(table);
            document.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            log.error("Error generando PDF de empleados", ex);
            throw new RuntimeException("Error generando archivo PDF de empleados: " + ex.getMessage(), ex);
        }
    }

    // =========================================================================
    // 2. REPORTE PROGRAMAS (CSV & PDF)
    // =========================================================================

    public byte[] exportarProgramasCsv(List<ReporteProgramaDTO> programas) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            writeUtf8Bom(baos);
            try (OutputStreamWriter osw = new OutputStreamWriter(baos, StandardCharsets.UTF_8);
                 CSVWriter writer = new CSVWriter(osw)) {

                String[] headers = {
                        "ID Programa", "Nombre Programa", "Empresa", "Estado",
                        "Fecha Inicio", "Fecha Fin Estimada",
                        "Inscriptos", "Completados", "En Progreso", "No Iniciados", "Reprobados",
                        "Tasa Completitud (%)", "Promedio Nota Final", "Promedio Nota Simulación", "Promedio Nota Examen",
                        "Total Módulos", "Coordinadores"
                };
                writer.writeNext(headers);

                for (ReporteProgramaDTO p : programas) {
                    String[] row = {
                            p.getIdPrograma() != null ? String.valueOf(p.getIdPrograma()) : "",
                            safeString(p.getNombrePrograma()),
                            safeString(p.getEmpresaNombre()),
                            safeString(p.getEstado()),
                            p.getFechaInicio() != null ? p.getFechaInicio().format(DATE_FORMATTER) : "",
                            p.getFechaFinEstimada() != null ? p.getFechaFinEstimada().format(DATE_FORMATTER) : "",
                            String.valueOf(p.getTotalInscriptos() != null ? p.getTotalInscriptos() : 0),
                            String.valueOf(p.getTotalCompletados() != null ? p.getTotalCompletados() : 0),
                            String.valueOf(p.getTotalEnProgreso() != null ? p.getTotalEnProgreso() : 0),
                            String.valueOf(p.getTotalNoIniciados() != null ? p.getTotalNoIniciados() : 0),
                            String.valueOf(p.getTotalReprobados() != null ? p.getTotalReprobados() : 0),
                            p.getTasaCompletitud() != null ? String.format(Locale.US, "%.1f%%", p.getTasaCompletitud()) : "0.0%",
                            p.getPromedioNotaFinal() != null ? String.format(Locale.US, "%.2f", p.getPromedioNotaFinal()) : "-",
                            p.getPromedioNotaSimulacion() != null ? String.format(Locale.US, "%.2f", p.getPromedioNotaSimulacion()) : "-",
                            p.getPromedioNotaExamen() != null ? String.format(Locale.US, "%.2f", p.getPromedioNotaExamen()) : "-",
                            String.valueOf(p.getTotalModulos() != null ? p.getTotalModulos() : 0),
                            safeString(p.getCoordinadores())
                    };
                    writer.writeNext(row);
                }
                writer.flush();
            }
            return baos.toByteArray();
        } catch (Exception ex) {
            log.error("Error generando CSV de programas", ex);
            throw new RuntimeException("Error generando archivo CSV de programas: " + ex.getMessage(), ex);
        }
    }

    public byte[] exportarProgramasPdf(List<ReporteProgramaDTO> programas) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate(), 20, 20, 25, 25);
            PdfWriter.getInstance(document, baos);
            document.open();

            // Header Section
            addDocumentHeader(document, "SafeMining VR - Reporte Consolidado por Programa",
                    "Consolidación de avance, notas promedio e inscriptos por programa de capacitación.");

            // Table Section
            float[] columnWidths = {15f, 13f, 9f, 8f, 8f, 7f, 7f, 9f, 8f, 6f, 10f};
            PdfPTable table = new PdfPTable(columnWidths);
            table.setWidthPercentage(100f);
            table.setSpacingBefore(10f);

            String[] headers = {
                    "Programa", "Empresa", "Estado", "Inicio", "Fin Est.",
                    "Inscriptos", "Compl.", "% Completitud", "Prom. Fin.", "Mód.", "Coordinadores"
            };

            for (String h : headers) {
                table.addCell(createHeaderCell(h));
            }

            int rowIndex = 0;
            for (ReporteProgramaDTO p : programas) {
                Color bg = (rowIndex % 2 == 0) ? ROW_EVEN : ROW_ODD;
                table.addCell(createDataCell(safeString(p.getNombrePrograma()), bg, Element.ALIGN_LEFT));
                table.addCell(createDataCell(safeString(p.getEmpresaNombre()), bg, Element.ALIGN_LEFT));
                table.addCell(createDataCell(safeString(p.getEstado()), bg, Element.ALIGN_CENTER));
                table.addCell(createDataCell(p.getFechaInicio() != null ? p.getFechaInicio().format(DATE_FORMATTER) : "-", bg, Element.ALIGN_CENTER));
                table.addCell(createDataCell(p.getFechaFinEstimada() != null ? p.getFechaFinEstimada().format(DATE_FORMATTER) : "-", bg, Element.ALIGN_CENTER));
                table.addCell(createDataCell(String.valueOf(p.getTotalInscriptos() != null ? p.getTotalInscriptos() : 0), bg, Element.ALIGN_RIGHT));
                table.addCell(createDataCell(String.valueOf(p.getTotalCompletados() != null ? p.getTotalCompletados() : 0), bg, Element.ALIGN_RIGHT));
                table.addCell(createDataCell(p.getTasaCompletitud() != null ? String.format(Locale.US, "%.1f%%", p.getTasaCompletitud()) : "0.0%", bg, Element.ALIGN_RIGHT));
                table.addCell(createDataCell(p.getPromedioNotaFinal() != null ? String.format(Locale.US, "%.1f", p.getPromedioNotaFinal()) : "-", bg, Element.ALIGN_RIGHT));
                table.addCell(createDataCell(String.valueOf(p.getTotalModulos() != null ? p.getTotalModulos() : 0), bg, Element.ALIGN_CENTER));
                table.addCell(createDataCell(safeString(p.getCoordinadores()), bg, Element.ALIGN_LEFT));
                rowIndex++;
            }

            if (programas.isEmpty()) {
                PdfPCell emptyCell = new PdfPCell(new Phrase("No hay registros de programas disponibles.", TABLE_DATA_FONT));
                emptyCell.setColspan(headers.length);
                emptyCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                emptyCell.setPadding(10f);
                emptyCell.setBorderColor(BORDER_COLOR);
                table.addCell(emptyCell);
            }

            document.add(table);
            document.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            log.error("Error generando PDF de programas", ex);
            throw new RuntimeException("Error generando archivo PDF de programas: " + ex.getMessage(), ex);
        }
    }

    // =========================================================================
    // 3. REPORTE GLOBAL SYSADMIN (CSV & PDF)
    // =========================================================================

    public byte[] exportarGlobalCsv(ReporteGlobalDTO global) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            writeUtf8Bom(baos);
            try (OutputStreamWriter osw = new OutputStreamWriter(baos, StandardCharsets.UTF_8);
                 CSVWriter writer = new CSVWriter(osw)) {

                // 1. Resumen General
                writer.writeNext(new String[]{"--- RESUMEN GENERAL DE LA PLATAFORMA ---"});
                writer.writeNext(new String[]{"Métrica", "Valor"});
                writer.writeNext(new String[]{"Empresas Activas", String.valueOf(global.getTotalEmpresasActivas() != null ? global.getTotalEmpresasActivas() : 0)});
                writer.writeNext(new String[]{"Empleados Registrados", String.valueOf(global.getTotalEmpleadosRegistrados() != null ? global.getTotalEmpleadosRegistrados() : 0)});
                writer.writeNext(new String[]{"Programas Activos", String.valueOf(global.getTotalProgramasActivos() != null ? global.getTotalProgramasActivos() : 0)});
                writer.writeNext(new String[]{"Simulaciones VR Ejecutadas", String.valueOf(global.getTotalSimulacionesEjecutadas() != null ? global.getTotalSimulacionesEjecutadas() : 0)});
                writer.writeNext(new String[]{"Exámenes Rendidos", String.valueOf(global.getTotalExamenesRendidos() != null ? global.getTotalExamenesRendidos() : 0)});
                writer.writeNext(new String[]{"Tasa Aprobación VR (%)", global.getTasaAprobacionVR() != null ? String.format(Locale.US, "%.1f%%", global.getTasaAprobacionVR()) : "0.0%"});
                writer.writeNext(new String[]{"Tasa Aprobación Exámenes (%)", global.getTasaAprobacionExamenes() != null ? String.format(Locale.US, "%.1f%%", global.getTasaAprobacionExamenes()) : "0.0%"});
                writer.writeNext(new String[]{""}); // Separator

                // 2. Desglose por Empresa
                writer.writeNext(new String[]{"--- DESGLOSE POR EMPRESA ---"});
                writer.writeNext(new String[]{"ID Empresa", "Razón Social", "Total Empleados", "Total Programas", "Ejecuciones VR", "Promedio Nota"});
                if (global.getEmpresasDesglose() != null) {
                    for (EmpresaResumenReporteDTO emp : global.getEmpresasDesglose()) {
                        writer.writeNext(new String[]{
                                emp.getEmpresaId() != null ? String.valueOf(emp.getEmpresaId()) : "",
                                safeString(emp.getRazonSocial()),
                                String.valueOf(emp.getTotalEmpleados() != null ? emp.getTotalEmpleados() : 0),
                                String.valueOf(emp.getTotalProgramas() != null ? emp.getTotalProgramas() : 0),
                                String.valueOf(emp.getEjecucionesVR() != null ? emp.getEjecucionesVR() : 0),
                                emp.getPromedioNota() != null ? String.format(Locale.US, "%.2f", emp.getPromedioNota()) : "-"
                        });
                    }
                }
                writer.writeNext(new String[]{""}); // Separator

                // 3. Desglose por Simulación VR
                writer.writeNext(new String[]{"--- DESGLOSE POR SIMULACIÓN VR ---"});
                writer.writeNext(new String[]{"ID Simulación", "Nombre Simulación", "Dificultad", "Total Ejecuciones", "Tasa Aprobación (%)"});
                if (global.getSimulacionesDesglose() != null) {
                    for (SimulacionUsoReporteDTO sim : global.getSimulacionesDesglose()) {
                        writer.writeNext(new String[]{
                                sim.getIdCapacitacion() != null ? String.valueOf(sim.getIdCapacitacion()) : "",
                                safeString(sim.getNombre()),
                                safeString(sim.getDificultad()),
                                String.valueOf(sim.getTotalEjecuciones() != null ? sim.getTotalEjecuciones() : 0),
                                sim.getTasaAprobacion() != null ? String.format(Locale.US, "%.1f%%", sim.getTasaAprobacion()) : "0.0%"
                        });
                    }
                }

                writer.flush();
            }
            return baos.toByteArray();
        } catch (Exception ex) {
            log.error("Error generando CSV global", ex);
            throw new RuntimeException("Error generando archivo CSV global: " + ex.getMessage(), ex);
        }
    }

    public byte[] exportarGlobalPdf(ReporteGlobalDTO global) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 25, 25, 25, 25);
            PdfWriter.getInstance(document, baos);
            document.open();

            // Header Section
            addDocumentHeader(document, "SafeMining VR - Reporte Global de Plataforma",
                    "Consolidado global de uso, adopción empresarial y métricas de simulación.");

            // 1. KPI Summary Block
            Paragraph pKpi = new Paragraph("1. Métricas Principales de Plataforma", SECTION_FONT);
            pKpi.setSpacingBefore(10f);
            pKpi.setSpacingAfter(6f);
            document.add(pKpi);

            PdfPTable kpiTable = new PdfPTable(new float[]{50f, 50f});
            kpiTable.setWidthPercentage(100f);

            addKpiRow(kpiTable, "Empresas Clientes Activas", String.valueOf(global.getTotalEmpresasActivas() != null ? global.getTotalEmpresasActivas() : 0), ROW_EVEN);
            addKpiRow(kpiTable, "Total Empleados Registrados", String.valueOf(global.getTotalEmpleadosRegistrados() != null ? global.getTotalEmpleadosRegistrados() : 0), ROW_ODD);
            addKpiRow(kpiTable, "Programas de Capacitación Activos", String.valueOf(global.getTotalProgramasActivos() != null ? global.getTotalProgramasActivos() : 0), ROW_EVEN);
            addKpiRow(kpiTable, "Total Simulaciones VR Ejecutadas", String.valueOf(global.getTotalSimulacionesEjecutadas() != null ? global.getTotalSimulacionesEjecutadas() : 0), ROW_ODD);
            addKpiRow(kpiTable, "Total Exámenes Teóricos Rendidos", String.valueOf(global.getTotalExamenesRendidos() != null ? global.getTotalExamenesRendidos() : 0), ROW_EVEN);
            addKpiRow(kpiTable, "Tasa de Aprobación en Simulaciones VR", global.getTasaAprobacionVR() != null ? String.format(Locale.US, "%.1f%%", global.getTasaAprobacionVR()) : "0.0%", ROW_ODD);
            addKpiRow(kpiTable, "Tasa de Aprobación en Exámenes Teóricos", global.getTasaAprobacionExamenes() != null ? String.format(Locale.US, "%.1f%%", global.getTasaAprobacionExamenes()) : "0.0%", ROW_EVEN);

            document.add(kpiTable);

            // 2. Desglose por Empresa
            Paragraph pEmpresas = new Paragraph("2. Desglose y Actividad por Empresa", SECTION_FONT);
            pEmpresas.setSpacingBefore(15f);
            pEmpresas.setSpacingAfter(6f);
            document.add(pEmpresas);

            float[] empWidths = {28f, 14f, 14f, 20f, 24f};
            PdfPTable empTable = new PdfPTable(empWidths);
            empTable.setWidthPercentage(100f);

            empTable.addCell(createHeaderCell("Empresa"));
            empTable.addCell(createHeaderCell("Empleados"));
            empTable.addCell(createHeaderCell("Programas"));
            empTable.addCell(createHeaderCell("Ejecuciones VR"));
            empTable.addCell(createHeaderCell("Nota Promedio"));

            if (global.getEmpresasDesglose() != null && !global.getEmpresasDesglose().isEmpty()) {
                int r = 0;
                for (EmpresaResumenReporteDTO emp : global.getEmpresasDesglose()) {
                    Color bg = (r % 2 == 0) ? ROW_EVEN : ROW_ODD;
                    empTable.addCell(createDataCell(safeString(emp.getRazonSocial()), bg, Element.ALIGN_LEFT));
                    empTable.addCell(createDataCell(String.valueOf(emp.getTotalEmpleados() != null ? emp.getTotalEmpleados() : 0), bg, Element.ALIGN_RIGHT));
                    empTable.addCell(createDataCell(String.valueOf(emp.getTotalProgramas() != null ? emp.getTotalProgramas() : 0), bg, Element.ALIGN_RIGHT));
                    empTable.addCell(createDataCell(String.valueOf(emp.getEjecucionesVR() != null ? emp.getEjecucionesVR() : 0), bg, Element.ALIGN_RIGHT));
                    empTable.addCell(createDataCell(emp.getPromedioNota() != null ? String.format(Locale.US, "%.2f", emp.getPromedioNota()) : "-", bg, Element.ALIGN_RIGHT));
                    r++;
                }
            } else {
                PdfPCell empty = new PdfPCell(new Phrase("No hay registros de empresas para el período seleccionado.", TABLE_DATA_FONT));
                empty.setColspan(5);
                empty.setHorizontalAlignment(Element.ALIGN_CENTER);
                empty.setPadding(8f);
                empty.setBorderColor(BORDER_COLOR);
                empTable.addCell(empty);
            }
            document.add(empTable);

            // 3. Desglose por Simulación VR
            Paragraph pSim = new Paragraph("3. Desglose de Uso de Simulaciones VR", SECTION_FONT);
            pSim.setSpacingBefore(15f);
            pSim.setSpacingAfter(6f);
            document.add(pSim);

            float[] simWidths = {36f, 20f, 22f, 22f};
            PdfPTable simTable = new PdfPTable(simWidths);
            simTable.setWidthPercentage(100f);

            simTable.addCell(createHeaderCell("Simulación"));
            simTable.addCell(createHeaderCell("Dificultad"));
            simTable.addCell(createHeaderCell("Total Ejecuciones"));
            simTable.addCell(createHeaderCell("Tasa Aprobación"));

            if (global.getSimulacionesDesglose() != null && !global.getSimulacionesDesglose().isEmpty()) {
                int r = 0;
                for (SimulacionUsoReporteDTO sim : global.getSimulacionesDesglose()) {
                    Color bg = (r % 2 == 0) ? ROW_EVEN : ROW_ODD;
                    simTable.addCell(createDataCell(safeString(sim.getNombre()), bg, Element.ALIGN_LEFT));
                    simTable.addCell(createDataCell(safeString(sim.getDificultad()), bg, Element.ALIGN_CENTER));
                    simTable.addCell(createDataCell(String.valueOf(sim.getTotalEjecuciones() != null ? sim.getTotalEjecuciones() : 0), bg, Element.ALIGN_RIGHT));
                    simTable.addCell(createDataCell(sim.getTasaAprobacion() != null ? String.format(Locale.US, "%.1f%%", sim.getTasaAprobacion()) : "0.0%", bg, Element.ALIGN_RIGHT));
                    r++;
                }
            } else {
                PdfPCell empty = new PdfPCell(new Phrase("No hay registros de simulaciones VR para el período seleccionado.", TABLE_DATA_FONT));
                empty.setColspan(4);
                empty.setHorizontalAlignment(Element.ALIGN_CENTER);
                empty.setPadding(8f);
                empty.setBorderColor(BORDER_COLOR);
                simTable.addCell(empty);
            }
            document.add(simTable);

            document.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            log.error("Error generando PDF global", ex);
            throw new RuntimeException("Error generando archivo PDF global: " + ex.getMessage(), ex);
        }
    }

    // =========================================================================
    // HELPER METHODS (STYLING, BOM, CELLS)
    // =========================================================================

    private void writeUtf8Bom(ByteArrayOutputStream baos) {
        baos.write(0xEF);
        baos.write(0xBB);
        baos.write(0xBF);
    }

    private void addDocumentHeader(Document document, String titleText, String subtitleText) throws DocumentException {
        Paragraph title = new Paragraph(titleText, TITLE_FONT);
        title.setAlignment(Element.ALIGN_LEFT);
        document.add(title);

        Paragraph subtitle = new Paragraph(subtitleText + " | Generado el: " + LocalDateTime.now().format(DATE_TIME_FORMATTER), SUBTITLE_FONT);
        subtitle.setAlignment(Element.ALIGN_LEFT);
        subtitle.setSpacingAfter(8f);
        document.add(subtitle);
    }

    private PdfPCell createHeaderCell(String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, TABLE_HEADER_FONT));
        cell.setBackgroundColor(HEADER_BG);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPaddingTop(5f);
        cell.setPaddingBottom(5f);
        cell.setPaddingLeft(4f);
        cell.setPaddingRight(4f);
        cell.setBorderColor(BORDER_COLOR);
        return cell;
    }

    private PdfPCell createDataCell(String text, Color bg, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, TABLE_DATA_FONT));
        cell.setBackgroundColor(bg);
        cell.setHorizontalAlignment(align);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPaddingTop(4f);
        cell.setPaddingBottom(4f);
        cell.setPaddingLeft(4f);
        cell.setPaddingRight(4f);
        cell.setBorderColor(BORDER_COLOR);
        return cell;
    }

    private void addKpiRow(PdfPTable table, String label, String value, Color bg) {
        PdfPCell cellLabel = new PdfPCell(new Phrase(label, TABLE_DATA_FONT));
        cellLabel.setBackgroundColor(bg);
        cellLabel.setPadding(5f);
        cellLabel.setBorderColor(BORDER_COLOR);

        PdfPCell cellVal = new PdfPCell(new Phrase(value, TABLE_DATA_BOLD));
        cellVal.setBackgroundColor(bg);
        cellVal.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cellVal.setPadding(5f);
        cellVal.setBorderColor(BORDER_COLOR);

        table.addCell(cellLabel);
        table.addCell(cellVal);
    }

    private String safeString(String val) {
        return (val != null) ? val.trim() : "-";
    }
}
