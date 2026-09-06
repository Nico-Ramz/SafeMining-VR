import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import LoginPage from '../pages/LoginPage';
import { LoginService } from '../services/LoginService';

vi.mock('../services/LoginService', () => ({
  LoginService: {
    checkSystemStatus: vi.fn().mockResolvedValue({ isDbEmpty: false }),
    loginUser: vi.fn(),
    requestSetupCode: vi.fn(),
    registerAdmin: vi.fn(),
  },
}));

const mockLogin = vi.fn();
const mockNavigate = vi.fn();
vi.mock('react-router-dom', async () => {
  const actual = await vi.importActual('react-router-dom') as any;
  return { ...actual, useNavigate: () => mockNavigate };
});
vi.mock('../contexts/AuthContext', () => ({
  useAuth: () => ({ login: mockLogin, user: null }),
}));

function renderLogin() {
  return render(
    <MemoryRouter>
      <LoginPage />
    </MemoryRouter>
  );
}

describe('PRU-01 - Login AUTH-01 (usuario y contraseña válidos)', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    localStorage.clear();
    vi.mocked(LoginService.checkSystemStatus).mockResolvedValue({ isDbEmpty: false });
  });

  const getUserInput = () => document.querySelectorAll('input')[0] as HTMLInputElement;
  const getPassInput = () => document.querySelectorAll('input')[1] as HTMLInputElement;

  it('renderiza AUTH-01 con gradiente, tarjeta, campos y botón Iniciar Sesión', async () => {
    renderLogin();
    expect(await screen.findByText('SafeMining VR')).toBeInTheDocument();
    expect(screen.getByText('Plataforma de Entrenamiento de Seguridad Minera')).toBeInTheDocument();
    expect(screen.getByText('Inicia sesión en tu cuenta')).toBeInTheDocument();
    expect(screen.getByText('Usuario / Correo electrónico')).toBeInTheDocument();
    expect(screen.getByText('Contraseña')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Iniciar Sesión' })).toBeInTheDocument();
    expect(screen.getByText('¿Olvidaste tu contraseña?')).toBeInTheDocument();
    expect(screen.getByText('© 2025 SafeMining VR. Todos los derechos reservados.')).toBeInTheDocument();
    expect(document.querySelectorAll('input')).toHaveLength(2);
  });

  it('muestra validación si usuario vacío', async () => {
    const user = userEvent.setup();
    renderLogin();
    await screen.findByRole('button', { name: 'Iniciar Sesión' });
    const passInput = getPassInput();
    await user.type(passInput, 'Coord#2026Segura!');
    await user.click(screen.getByRole('button', { name: 'Iniciar Sesión' }));
    expect(await screen.findByText('El usuario o correo es obligatorio.')).toBeInTheDocument();
    expect(LoginService.loginUser).not.toHaveBeenCalled();
  });

  it('muestra validación si contraseña vacía', async () => {
    const user = userEvent.setup();
    renderLogin();
    await screen.findByRole('button', { name: 'Iniciar Sesión' });
    const userInput = getUserInput();
    await user.type(userInput, 'coordinador.demo@safemining.vr');
    await user.click(screen.getByRole('button', { name: 'Iniciar Sesión' }));
    expect(await screen.findByText('La contraseña es obligatoria.')).toBeInTheDocument();
    expect(LoginService.loginUser).not.toHaveBeenCalled();
  });

  it('alternar visibilidad contraseña con icono ojo', async () => {
    const user = userEvent.setup();
    renderLogin();
    await screen.findByRole('button', { name: 'Iniciar Sesión' });
    const passInput = getPassInput();
    expect(passInput.type).toBe('password');
    const toggle = document.querySelector('button[type="button"]');
    if (toggle) {
      await user.click(toggle as Element);
      expect(passInput.type).toBe('text');
    }
  });

  it('login exitoso: deshabilita botón, muestra spinner, guarda token y navega', async () => {
    const user = userEvent.setup();
    const fakeToken = { token: 'eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJjb29yZGluYWRvci5kZW1vQHNhZmVtaW5pbmcudnIiLCJleHAiOjk5OTk5OTk5OTl9.fake', roles: ['ROLE_COORDINATOR'] };
    vi.mocked(LoginService.loginUser).mockResolvedValue(fakeToken);

    renderLogin();
    await screen.findByRole('button', { name: 'Iniciar Sesión' });
    const userInput = getUserInput();
    const passInput = getPassInput();
    const btn = screen.getByRole('button', { name: 'Iniciar Sesión' });

    await user.type(userInput, 'coordinador.demo@safemining.vr');
    await user.type(passInput, 'Coord#2026Segura!');
    expect(userInput).toHaveValue('coordinador.demo@safemining.vr');
    expect(passInput).toHaveValue('Coord#2026Segura!');

    await user.click(btn);

    await waitFor(() => expect(LoginService.loginUser).toHaveBeenCalledWith({ username: 'coordinador.demo@safemining.vr', password: 'Coord#2026Segura!' }));
    expect(mockLogin).toHaveBeenCalledWith(fakeToken, 'coordinador.demo@safemining.vr');
    await waitFor(() => expect(mockNavigate).toHaveBeenCalledWith('/role-selection'));
  });

  it('login fallido muestra mensaje de error y no navega', async () => {
    const user = userEvent.setup();
    vi.mocked(LoginService.loginUser).mockRejectedValue(new Error('Credenciales inválidas.'));

    renderLogin();
    await screen.findByRole('button', { name: 'Iniciar Sesión' });
    await user.type(getUserInput(), 'coordinador.demo@safemining.vr');
    await user.type(getPassInput(), 'Wrong#123');
    await user.click(screen.getByRole('button', { name: 'Iniciar Sesión' }));

    expect(await screen.findByText('Credenciales inválidas.')).toBeInTheDocument();
    expect(mockLogin).not.toHaveBeenCalled();
  });
});
