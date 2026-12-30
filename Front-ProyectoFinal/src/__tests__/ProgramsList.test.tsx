import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { ProgramsList } from '../components/company/ProgramsList';
import { ProgramaService, ProgramaCardResponseDTO } from '../services/ProgramaService';

const mockNavigate = vi.fn();
let mockCurrentRole = 'ROLE_COMPANY';

vi.mock('react-router-dom', async () => {
  const actual = (await vi.importActual('react-router-dom')) as any;
  return {
    ...actual,
    useNavigate: () => mockNavigate,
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
    getAll: vi.fn(),
    clonar: vi.fn(),
    cerrar: vi.fn(),
  },
}));

const mockPrograms: ProgramaCardResponseDTO[] = [
  {
    id: 1,
    name: 'Programa de Seguridad Subterránea',
    status: 'activo',
    created: '01/09/2026',
    coordinator: 'Lucía Méndez',
    simulations: 2,
    exams: 1,
    enrolled: 15,
    completion: 60,
    startDate: '2026-09-01',
    endDate: '2026-09-30',
    canEdit: false,
    canAssign: true,
    canClose: true,
    canClone: true,
    canViewProgress: true,
  },
  {
    id: 2,
    name: 'Protocolo de Bloqueo LOTO',
    status: 'borrador',
    created: '05/09/2026',
    coordinator: 'Pablo Salgado',
    simulations: 1,
    exams: 1,
    enrolled: 0,
    completion: 0,
    startDate: '2026-09-10',
    endDate: '2026-10-10',
    canEdit: true,
    canAssign: false,
    canClose: false,
    canClone: true,
    canViewProgress: true,
  },
];

describe('ProgramsList Component (F3 Frontend)', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    mockCurrentRole = 'ROLE_COMPANY';
    vi.mocked(ProgramaService.getAll).mockResolvedValue(mockPrograms);
  });

  it('renderiza la lista de programas y botones principales para ROLE_COMPANY', async () => {
    render(
      <MemoryRouter>
        <ProgramsList />
      </MemoryRouter>
    );

    // Header y subtítulo
    expect(screen.getByText('Programas de Entrenamiento')).toBeInTheDocument();
    expect(await screen.findByText('Programa de Seguridad Subterránea')).toBeInTheDocument();
    expect(screen.getByText('Protocolo de Bloqueo LOTO')).toBeInTheDocument();

    // Verificación de tarjetas y detalles
    expect(screen.getByText('Lucía Méndez')).toBeInTheDocument();
    expect(screen.getByText('Pablo Salgado')).toBeInTheDocument();
    expect(screen.getByText('2 simulaciones')).toBeInTheDocument();
    expect(screen.getByText('15 empleados inscritos')).toBeInTheDocument();

    // Botones de acción
    expect(screen.getByRole('button', { name: /Nuevo Programa/i })).toBeInTheDocument();
    expect(screen.getByText('Editar')).toBeInTheDocument();
    expect(screen.getAllByText('Ver Progreso')).toHaveLength(1);
    expect(screen.getByRole('button', { name: /Activar/i })).toBeInTheDocument();
  });

  it('navega con prefijo /coordinator cuando el usuario tiene ROLE_COORDINATOR', async () => {
    mockCurrentRole = 'ROLE_COORDINATOR';
    const user = userEvent.setup();

    render(
      <MemoryRouter>
        <ProgramsList />
      </MemoryRouter>
    );

    expect(await screen.findByText('Programa de Seguridad Subterránea')).toBeInTheDocument();

    const newBtn = screen.getByRole('button', { name: /Nuevo Programa/i });
    await user.click(newBtn);

    expect(mockNavigate).toHaveBeenCalledWith('/coordinator/programs/new');
  });

  it('permite filtrar en tiempo real con la barra de búsqueda', async () => {
    const user = userEvent.setup();

    render(
      <MemoryRouter>
        <ProgramsList />
      </MemoryRouter>
    );

    expect(await screen.findByText('Programa de Seguridad Subterránea')).toBeInTheDocument();

    const searchInput = screen.getByPlaceholderText('Buscar por nombre...');
    await user.type(searchInput, 'LOTO');

    await waitFor(() => {
      expect(ProgramaService.getAll).toHaveBeenCalledWith('todos', 'LOTO');
    });
  });

  it('ejecuta la acción de clonar y muestra el Toast de éxito', async () => {
    vi.mocked(ProgramaService.clonar).mockResolvedValue({} as any);
    const user = userEvent.setup();

    render(
      <MemoryRouter>
        <ProgramsList />
      </MemoryRouter>
    );

    expect(await screen.findByText('Programa de Seguridad Subterránea')).toBeInTheDocument();

    const cloneButtons = screen.getAllByTitle('Duplicar programa');
    expect(cloneButtons.length).toBeGreaterThan(0);

    await user.click(cloneButtons[0]);

    await waitFor(() => {
      expect(ProgramaService.clonar).toHaveBeenCalledWith(1);
      expect(screen.getByText('Programa clonado exitosamente')).toBeInTheDocument();
    });
  });
});
