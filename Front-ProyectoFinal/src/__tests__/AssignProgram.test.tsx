import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { AssignProgram } from '../components/company/AssignProgram';
import { ProgramaService, ProgramaResponseDTO, EmpleadoAsignacionDTO } from '../services/ProgramaService';

const mockNavigate = vi.fn();
let mockCurrentRole = 'ROLE_COMPANY';

vi.mock('react-router-dom', async () => {
  const actual = (await vi.importActual('react-router-dom')) as any;
  return {
    ...actual,
    useNavigate: () => mockNavigate,
    useParams: () => ({ id: '1' }),
  };
});

vi.mock('../contexts/AuthContext', () => ({
  useAuth: () => ({
    currentRole: mockCurrentRole,
    user: { name: 'Marcos Administrador', role: mockCurrentRole },
  }),
}));

vi.mock('../services/ProgramaService', () => ({
  ProgramaService: {
    getById: vi.fn(),
    getEmpleadosParaAsignacion: vi.fn(),
    getCoordinadoresDisponibles: vi.fn(),
    cambiarCoordinador: vi.fn(),
    asignarEmpleados: vi.fn(),
    asignarEmpleadosMasivo: vi.fn(),
  },
}));

const mockCoordinadores = [
  {
    id: 1,
    nombre: 'Lucía',
    apellido: 'Méndez',
    email: 'lucia@andina.com',
    username: 'lucia',
  },
  {
    id: 2,
    nombre: 'Pablo',
    apellido: 'Romero',
    email: 'pablo@andina.com',
    username: 'pablo',
  },
];

const mockProgram: ProgramaResponseDTO = {
  idPrograma: 1,
  nombrePrograma: 'Programa de Seguridad Minera 2026',
  descripcionPrograma: 'Capacitación práctica en minería subterránea',
  fechaInicioPrograma: '2026-09-01',
  fechaFinEstimadaPrograma: '2026-10-01',
  estado: 'ACTIVO',
  codigoEstadoPrograma: 'ACTIVO',
  asignarTodos: false,
  notificarAlAsignar: true,
  coordinadorIds: [1],
  coordinadorNombres: ['Lucía Méndez'],
  itemsContenido: [],
};

const mockEmployees: EmpleadoAsignacionDTO[] = [
  {
    idEmpleado: 101,
    nombre: 'Juan',
    apellido: 'Pérez',
    nombreCompleto: 'Juan Pérez',
    email: 'juan@andina.com',
    rol: 'Operador Minero',
    yaAsignado: false,
  },
  {
    idEmpleado: 102,
    nombre: 'Ana',
    apellido: 'Torres',
    nombreCompleto: 'Ana Torres',
    email: 'ana@andina.com',
    rol: 'Supervisor de Turno',
    yaAsignado: true, // Ya asignado activamente
  },
  {
    idEmpleado: 103,
    nombre: 'Carlos',
    apellido: 'Ruiz',
    nombreCompleto: 'Carlos Ruiz',
    email: 'carlos@andina.com',
    rol: 'Técnico Electromecánico',
    yaAsignado: false,
  },
];

describe('AssignProgram Component (HU-100 & HU-101: Asignación Individual y Masiva)', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    mockCurrentRole = 'ROLE_COMPANY';
    vi.mocked(ProgramaService.getById).mockResolvedValue(mockProgram);
    vi.mocked(ProgramaService.getEmpleadosParaAsignacion).mockResolvedValue(mockEmployees);
    vi.mocked(ProgramaService.asignarEmpleados).mockResolvedValue({
      asignadosCount: 1,
      omitidosCount: 0,
      empleadosAsignadosIds: [101],
      empleadosOmitidosIds: [],
      mensaje: '1 empleado asignado exitosamente al programa.',
    });
    vi.mocked(ProgramaService.asignarEmpleadosMasivo).mockResolvedValue({
      asignadosCount: 2,
      omitidosCount: 1,
      empleadosAsignadosIds: [101, 103],
      empleadosOmitidosIds: [102],
      mensaje: '2 empleados asignados exitosamente al programa.',
    });
    vi.mocked(ProgramaService.getCoordinadoresDisponibles).mockResolvedValue(mockCoordinadores);
    vi.mocked(ProgramaService.cambiarCoordinador).mockResolvedValue({
      ...mockProgram,
      coordinadorIds: [2],
      coordinadorNombres: ['Pablo Romero'],
    });
  });

  it('HU-100 CA1: Renderiza la pantalla dividida con empleados reales, badge "Ya asignado" y resumen lateral', async () => {
    render(
      <MemoryRouter>
        <AssignProgram />
      </MemoryRouter>
    );

    // Título y programa
    expect(await screen.findByText('Asignar Programa')).toBeInTheDocument();
    expect(screen.getAllByText('Programa de Seguridad Minera 2026').length).toBeGreaterThan(0);

    // Listado de empleados
    expect(screen.getByText('Juan Pérez')).toBeInTheDocument();
    expect(screen.getByText('Ana Torres')).toBeInTheDocument();
    expect(screen.getByText('Carlos Ruiz')).toBeInTheDocument();

    // Badge "Ya asignado" para Ana Torres
    expect(screen.getByText('Ya asignado')).toBeInTheDocument();

    // Resumen lateral
    expect(screen.getByText('Resumen de Asignación')).toBeInTheDocument();
    expect(screen.getByText('0')).toBeInTheDocument(); // 0 seleccionados inicialmente
  });

  it('HU-100 CA7: Botón Asignar permanece deshabilitado cuando no hay empleados seleccionados', async () => {
    render(
      <MemoryRouter>
        <AssignProgram />
      </MemoryRouter>
    );

    await screen.findByText('Juan Pérez');
    const assignBtn = screen.getByRole('button', { name: /^Asignar/i });
    expect(assignBtn).toBeDisabled();
  });

  it('HU-100 CA2: Marcar y desmarcar checkbox actualiza el resumen lateral y contador del botón Asignar (N)', async () => {
    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <AssignProgram />
      </MemoryRouter>
    );

    await screen.findByText('Juan Pérez');

    // Seleccionar Juan Pérez
    const juanCheckbox = screen.getAllByRole('checkbox')[0];
    await user.click(juanCheckbox);

    // Contador en resumen lateral es 1
    expect(screen.getByText('1')).toBeInTheDocument();
    const assignBtn = screen.getByRole('button', { name: /Asignar \(1\)/i });
    expect(assignBtn).toBeEnabled();

    // Seleccionar Carlos Ruiz
    const carlosCheckbox = screen.getAllByRole('checkbox')[1];
    await user.click(carlosCheckbox);

    // Contador es 2
    expect(screen.getByText('2')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Asignar \(2\)/i })).toBeEnabled();

    // Desmarcar Juan Pérez
    await user.click(juanCheckbox);
    expect(screen.getByText('1')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Asignar \(1\)/i })).toBeEnabled();
  });

  it('HU-100 CA3 & CA4: Al hacer clic en Asignar (N) abre el modal de confirmación y al confirmar realiza la asignación', async () => {
    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <AssignProgram />
      </MemoryRouter>
    );

    await screen.findByText('Juan Pérez');
    const juanCheckbox = screen.getAllByRole('checkbox')[0];
    await user.click(juanCheckbox);

    const assignBtn = screen.getByRole('button', { name: /Asignar \(1\)/i });
    await user.click(assignBtn);

    // Modal de confirmación (CA3)
    expect(screen.getByText('Confirmar Asignación')).toBeInTheDocument();
    expect(screen.getByText(/Recibirán una notificación por correo electrónico/i)).toBeInTheDocument();

    // Confirmar en el modal (CA4)
    const confirmBtn = screen.getByRole('button', { name: 'Asignar Empleados' });
    await user.click(confirmBtn);

    // Verifica que se invocó al servicio de backend con los IDs seleccionados
    expect(ProgramaService.asignarEmpleados).toHaveBeenCalledWith('1', [101]);

    // Toast de éxito
    expect(await screen.findByText('1 empleado asignado exitosamente al programa.')).toBeInTheDocument();
  });

  it('HU-101 CA1 & CA2: Asignación Masiva muestra toggle y cuadro informativo, y activa todos los disponibles', async () => {
    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <AssignProgram />
      </MemoryRouter>
    );

    await screen.findByText('Asignar Programa');

    // Cambiar a pestaña Asignación Masiva (HU-101 CA1)
    const bulkTabBtn = screen.getByRole('button', { name: 'Asignación Masiva' });
    await user.click(bulkTabBtn);

    // Cuadro informativo
    expect(screen.getByText('empleados disponibles para asignar')).toBeInTheDocument();
    expect(screen.getByText('(1 ya asignados a este programa)')).toBeInTheDocument();

    // Activar toggle de selección masiva (HU-101 CA2)
    const toggleLabel = screen.getByText('Seleccionar todos los empleados activos aún no asignados');
    await user.click(toggleLabel);

    // Resumen lateral se actualiza con 2 seleccionados
    expect(screen.getAllByText('2').length).toBeGreaterThan(0);
    const assignBtn = screen.getByRole('button', { name: /Asignar \(2\)/i });
    expect(assignBtn).toBeEnabled();

    // Desactivar toggle
    await user.click(toggleLabel);
    expect(screen.getByText('0')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /^Asignar/i })).toBeDisabled();
  });

  it('HU-101 CA3 & CA4: Confirmación y ejecución de Asignación Masiva', async () => {
    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <AssignProgram />
      </MemoryRouter>
    );

    await screen.findByText('Asignar Programa');
    const bulkTabBtn = screen.getByRole('button', { name: 'Asignación Masiva' });
    await user.click(bulkTabBtn);

    // Activar toggle masivo
    const toggleLabel = screen.getByText('Seleccionar todos los empleados activos aún no asignados');
    await user.click(toggleLabel);

    const assignBtn = screen.getByRole('button', { name: /Asignar \(2\)/i });
    await user.click(assignBtn);

    // Modal de confirmación masiva (HU-101 CA3)
    expect(screen.getByText('Confirmar Asignación')).toBeInTheDocument();
    expect(screen.getByText(/asignar masivamente a todos los 2 empleados disponibles/i)).toBeInTheDocument();

    // Confirmar en modal
    const confirmBtn = screen.getByRole('button', { name: 'Asignar Empleados' });
    await user.click(confirmBtn);

    // Verifica llamada atómica con los empleados elegibles [101, 103]
    expect(ProgramaService.asignarEmpleados).toHaveBeenCalledWith('1', [101, 103]);
  });

  it('HU-101 CA7: Cuando no hay empleados disponibles (todos asignados), el toggle y botón Asignar están bloqueados', async () => {
    // Todos ya asignados
    const allAssignedEmployees: EmpleadoAsignacionDTO[] = [
      {
        idEmpleado: 101,
        nombre: 'Juan',
        apellido: 'Pérez',
        nombreCompleto: 'Juan Pérez',
        email: 'juan@andina.com',
        rol: 'Operador',
        yaAsignado: true,
      },
      {
        idEmpleado: 102,
        nombre: 'Ana',
        apellido: 'Torres',
        nombreCompleto: 'Ana Torres',
        email: 'ana@andina.com',
        rol: 'Supervisor',
        yaAsignado: true,
      },
    ];

    vi.mocked(ProgramaService.getEmpleadosParaAsignacion).mockResolvedValue(allAssignedEmployees);

    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <AssignProgram />
      </MemoryRouter>
    );

    await screen.findByText('Asignar Programa');
    const bulkTabBtn = screen.getByRole('button', { name: 'Asignación Masiva' });
    await user.click(bulkTabBtn);

    // Cuadro informativo muestra 0 disponibles y mensaje
    expect(screen.getByText('empleados disponibles para asignar')).toBeInTheDocument();
    expect(screen.getByText(/Todos los empleados activos de la empresa ya se encuentran inscritos/i)).toBeInTheDocument();

    // Botón asignar permanece deshabilitado
    const assignBtn = screen.getByRole('button', { name: /^Asignar/i });
    expect(assignBtn).toBeDisabled();
  });

  it('HU-Coord CA1: Muestra la tarjeta de Coordinadores del Programa para ROLE_COMPANY y permite asignar/desasignar múltiples coordinadores', async () => {
    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <AssignProgram />
      </MemoryRouter>
    );

    // Verifica que se renderice la tarjeta de coordinadores
    expect(await screen.findByText('Coordinadores del Programa')).toBeInTheDocument();
    expect(screen.getByText('Lucía Méndez')).toBeInTheDocument();
    expect(screen.getByText('Pablo Romero')).toBeInTheDocument();

    // Checkboxes de los coordinadores
    const luciaCheckbox = screen.getByLabelText(/Seleccionar coordinador Lucía Méndez/i);
    const pabloCheckbox = screen.getByLabelText(/Seleccionar coordinador Pablo Romero/i);

    // Lucía está asignada inicialmente
    expect(luciaCheckbox).toBeChecked();
    expect(pabloCheckbox).not.toBeChecked();

    // El botón está deshabilitado si no hay cambios
    const saveBtn = screen.getByRole('button', { name: /Guardar Coordinadores/i });
    expect(saveBtn).toBeDisabled();

    // Marcamos también a Pablo Romero (asignación múltiple)
    await user.click(pabloCheckbox);
    expect(pabloCheckbox).toBeChecked();
    expect(saveBtn).not.toBeDisabled();

    // Hacemos clic en guardar coordinadores
    await user.click(saveBtn);

    // Verifica que se haya llamado a cambiarCoordinador con ambos IDs [1, 2]
    expect(ProgramaService.cambiarCoordinador).toHaveBeenCalledWith('1', [1, 2]);
    expect(await screen.findByText(/Coordinadores actualizados exitosamente/i)).toBeInTheDocument();
  });

  it('HU-Coord CA2: No muestra la tarjeta de Coordinadores del Programa si el usuario es ROLE_COORDINATOR', async () => {
    mockCurrentRole = 'ROLE_COORDINATOR';
    render(
      <MemoryRouter>
        <AssignProgram />
      </MemoryRouter>
    );

    await screen.findByText('Asignar Programa');
    expect(screen.queryByText('Coordinadores del Programa')).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Guardar Coordinadores/i })).not.toBeInTheDocument();
  });
});
