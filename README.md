# Reservas para restaurantes

Aplicación web para gestionar las mesas y reservas de un restaurante. Su objetivo principal es que **una mesa nunca se reserve dos veces a la misma hora**, aunque dos camareros lo intenten a la vez.

![Reservas del día](docs/capturas/dia.png)

## Demo

**[Abrir la demo](https://reservas-restaurante-4w5i.onrender.com)**. Si lleva un rato sin visitas, tarda un par de minutos en arrancar.

| Rol | Correo | Contraseña |
|---|---|---|
| Encargado | `encargado@example.com` | `encargado-demo` |
| Camarero | `camarero@example.com` | `camarero-demo` |

Los datos son ficticios y se restauran cada noche. No escribas datos personales reales.

## Qué hace

- Vista de las reservas de cada día, con su estado: confirmada, sentada, finalizada, cancelada o no presentada.
- Alta de reservas: se elige hora y comensales, y propone las mesas libres empezando por la más pequeña.
- Gestión de mesas, solo para el encargado. Los permisos se comprueban en el servidor.
- Pensada también para el móvil.

## Cómo evita las reservas duplicadas

Comprobar si la mesa está libre y después guardar no basta: dos peticiones simultáneas pueden verla libre las dos. Aquí lo impide PostgreSQL, con una restricción que rechaza dos reservas activas de la misma mesa en horarios que se solapan:

```sql
CONSTRAINT reserva_sin_solape EXCLUDE USING gist (
  mesa_id WITH =,
  tstzrange(inicio, fin, '[)') WITH &&
) WHERE (estado IN ('CONFIRMADA', 'SENTADA'))
```

El servidor convierte ese error en un `409`, y la pantalla lo explica y ofrece las mesas que quedan, sin perder los datos del cliente. [Un test](backend/src/test/java/dev/reservas/reserva/ConcurrenciaTest.java) lanza varias reservas a la vez y comprueba que solo se guarda una.

![Aviso de mesa ocupada](docs/capturas/conflicto.png)

## Tecnologías

Java 21 · Spring Boot 4 · PostgreSQL 17 · Flyway · Vue 3 · Docker · Testcontainers · GitHub Actions

## Probarlo en local

Solo necesitas Docker:

```bash
docker compose --profile completo up --build
```

Abre http://localhost:8090 y entra con uno de estos usuarios ficticios, que solo existen en local:

| Rol | Correo | Contraseña |
|---|---|---|
| Encargado | `encargado@example.com` | `encargado-dev` |
| Camarero | `camarero@example.com` | `camarero-dev` |

## Desarrollo

Necesitas Java 21, Node 22 y Docker. Cada bloque va en una terminal:

```bash
docker compose up -d db
cd backend
./mvnw spring-boot:run
```

```bash
cd frontend
npm install
npm run dev
```

Abre http://localhost:5173. La base de datos usa el puerto 5433.

## Tests

```bash
cd backend && ./mvnw verify       # necesita Docker en marcha
cd frontend && npx vitest run
```

## Desplegar la demo

La imagen del `Dockerfile` incluye el backend y el frontend. Necesita PostgreSQL 17 o 18 y HTTPS, y estas variables:

| Variable | Valor |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `demo` |
| `DB_URL` | `jdbc:postgresql://servidor:5432/base` |
| `DB_USER`, `DB_PASSWORD` | Credenciales de la base de datos |
| `DEMO_PASSWORD_ENCARGADO`, `DEMO_PASSWORD_CAMARERO` | Contraseñas de los usuarios de la demo |

Con el perfil `demo`, **las mesas y las reservas se borran y se restauran** al arrancar y cada noche. No lo uses con datos reales.

[`render.yaml`](render.yaml) prepara el despliegue gratuito en [Render](https://render.com), con la base de datos en [Neon](https://neon.com):

1. En Neon, crea un proyecto con PostgreSQL 17 en Fráncfort y copia el servidor, la base, el usuario y la contraseña.
2. En Render, elige **New > Blueprint**, conecta el repositorio y rellena las variables que pide. `DB_URL` tiene esta forma: `jdbc:postgresql://servidor/base?sslmode=require`.

El plan gratuito de Render detiene la aplicación tras 15 minutos sin visitas, y la siguiente tarda un par de minutos en cargar.

## Documentación

- [Decisiones técnicas](docs/DECISIONES.md): qué se eligió y por qué
