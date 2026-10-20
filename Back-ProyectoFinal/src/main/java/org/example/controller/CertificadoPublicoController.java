package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.dto.CertificadoValidacionDTO;
import org.example.service.CertificadoService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/public/certificados")
@RequiredArgsConstructor
@Tag(name = "Certificados Públicos", description = "Validación pública de certificados y firmas electrónicas")
public class CertificadoPublicoController {

    private final CertificadoService certificadoService;

    @Operation(summary = "Validar certificado por código de verificación")
    @GetMapping("/validar/{codigo}")
    public ResponseEntity<CertificadoValidacionDTO> validarPorCodigo(@PathVariable String codigo) {
        return ResponseEntity.ok(certificadoService.validarCertificadoPorCodigo(codigo));
    }

    @Operation(summary = "Validar integridad de documento PDF por Hash SHA-256")
    @PostMapping(value = "/validar-documento", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CertificadoValidacionDTO> validarPorDocumento(@RequestParam("archivo") MultipartFile archivo) {
        try {
            byte[] bytes = archivo.getBytes();
            return ResponseEntity.ok(certificadoService.validarCertificadoPorArchivo(bytes));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(CertificadoValidacionDTO.builder()
                    .valido(false)
                    .mensaje("Error al procesar el archivo: " + e.getMessage())
                    .estado("ERROR_ARCHIVO")
                    .build());
        }
    }
}
