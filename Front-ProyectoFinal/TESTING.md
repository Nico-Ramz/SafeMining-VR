# Testing — SafeMining VR (Frontend)

## Ubicación profesional
- `src/__tests__/LoginPage.test.tsx` -> PRU-01
- `src/test/setup.ts` -> jest-dom
- `vite.config.ts` -> `test: {environment:'jsdom', setupFiles}`

## Cómo funciona (para no técnicos)
1. Vitest lanza un navegador simulado (jsdom).
2. Renderiza `LoginPage` dentro de `MemoryRouter`.
3. Simula tipeo con `userEvent.type` y clicks.
4. Mockea el backend: `LoginService.loginUser` retorna un JWT falso sin llamar a la red.
5. Verifica que se muestra el error, el spinner o la navegación, igual que verías en pantalla.

## Resultados
`coverage/` y logs en consola de Vitest (verbose). En CI se sube como artifact `frontend-coverage`.

## Ejecución
- Push/PR -> GitHub Actions ejecuta `npm ci && npm run test`.
- Local: `npm run test` o `npm run test:watch`.
