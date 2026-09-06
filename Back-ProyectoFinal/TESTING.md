# Testing — SafeMining VR (Backend)

## Dónde se guardan los tests

```
Back-ProyectoFinal/src/test/java/org/example/security/controller/AuthControllerTest.java  -> PRU-01
Back-ProyectoFinal/src/test/java/org/example/security/integration/SecurityControlAccessTest.java -> PRU-07/08/09
Back-ProyectoFinal/src/test/resources/application-test.properties -> profile test (H2)
```

Frontend:

```
Front-ProyectoFinal/src/__tests__/LoginPage.test.tsx -> PRU-01
Front-ProyectoFinal/src/test/setup.ts
Front-ProyectoFinal/vite.config.ts (test config)
```

## Cómo funciona cada test

### PRU-01 Backend (AuthControllerTest)
- Usa `@SpringBootTest + @AutoConfigureMockMvc + @ActiveProfiles("test")` con H2 en memoria (sin Postgres).
- `JdbcTemplate` limpia tablas con `SET REFERENTIAL_INTEGRITY FALSE` para evitar FK.
- Crea `Empresa + ROLE_COORDINATOR + AppUser` con `PasswordEncoder( BCrypt )`.
- `POST /api/v1/auth/login` con `{username,password}` -> espera `200 {token, roles}` y valida JWT con `JwtService.isTokenValid`.
- Pruebas negativas: 401 para password mal, 403 para baja lógica, multi-rol.

Multi-tenancy: no se filtra manualmente; `SingleTenantEntityListener` inyecta `empresa_id` al crear, `HibernateFilterAspect` aplica `tenantColumnFilter` en métodos `@Transactional`. Los tests directos usan `JdbcTemplate` para setup y validan que el servicio respeta `empresa_id`.

### PRU-07/08/09 (SecurityControlAccessTest)
- Crea 2 empresas (Andina/Yamana) aisladas, 5 usuarios con roles distintos y cache evict.
- **PRU-07**: empleado `ROLE_USER` intenta `POST /api/v1/admin/security/roles` -> `403`; validado que no crea rol.
- **PRU-08**: admin Andina intenta `PUT /api/v1/admin/security/users/{idYamana}` -> `AdminSecurityService` lanza `IllegalArgumentException("otra empresa")` (RN07); verifica DB no mutada y tenant filter no expone cross-tenant.
- **PRU-09**: coordinador `POST /roles` -> `403`; admin `ROLE_ADMIN` mismo payload -> `200` y rol persistido.

### PRU-01 Frontend (LoginPage.test.tsx)
- `vitest + jsdom + @testing-library/react + userEvent`, con `msw` opcional.
- Mockea `LoginService.checkSystemStatus/loginUser` y `useAuth/useNavigate`.
- 6 casos: render AUTH-01, validaciones vacías, toggle ojo, login exitoso (spinner, localStorage, navigate /role-selection), login fallido.

## Dónde se guardan los resultados

Backend: `build/test-results/test/*.xml` (JUnit XML) + `build/reports/tests/test/index.html` + `build/reports/jacoco/test/html/index.html` + `build/jacoco/test.exec`.
Frontend: `coverage/` (v8) + `node_modules/.vitest` logs.

CI sube ambos como artifacts por 30 días.

## Cuándo se ejecuta

- **Local**: `Back: ./gradlew test` o `npm run test` en Front. Pre-commit opcional.
- **CI**: GitHub Actions `.github/workflows/test.yml` en `push` y `pull_request` a cualquier rama (ver workflow). Hace `cache gradle/npm`, corre ambos jobs en paralelo, sube reports y opcional Codecov.

## Comandos rápidos

```bash
# Backend
cd Back-ProyectoFinal && ./gradlew test jacocoTestReport

# Ver reporte
start build/reports/tests/test/index.html
start build/reports/jacoco/test/html/index.html

# Frontend
cd Front-ProyectoFinal && npm run test        # con coverage
npm run test:watch
```
