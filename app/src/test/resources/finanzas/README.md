# Fixtures de finanzas para los tests de Kenai (KN-38)

Todo lo que hay en esta carpeta es **sintético**, igual que las capturas de
`finanzas/odd/api-samples/` de las que salen: el banco es «Banco Ejemplo», los
conceptos son «… de ejemplo», no hay ningún token y no se abrió ningún fichero
del dueño para producirlas. Ninguna cifra de aquí es real.

## Copiados byte a byte (`cp`, sin reformatear)

`movimientos-mes.json`, `movimientos-mes-sin-filas.json`,
`movimientos-sin-internos.json`, `meses.json`, `categorias.json`,
`empty-db-meses.json`, `empty-db-movimientos.json`.

T2b (la mitad del plan) añade `plan.json` y `empty-db-plan.json`, copiados
igual y de la misma carpeta.

T2c (la mitad del panel) añade `dashboard.json`, `dashboard-sin-datos.json` y
`empty-db-dashboard.json`, copiados igual y de la misma carpeta.

Cada uno es idéntico, byte a byte, al fichero del mismo nombre de
`finanzas/odd/api-samples/` (generado el 4 Dec; todos contestaron `200`).

## Escritos a mano aquí, y por qué

El servidor no puede producir estos bytes, así que se escriben a mano y lo dicen
en el nombre (`*sintetico*`):

- `movimientos-total-mayor-que-filas-sintetico.json` — `total: 42` con dos filas: la
  guarda «hay más» de S3, que con este servidor nunca se dispara (`total == movements.length`
  siempre). Es el único fixture que prueba que `total` no se deriva de las filas.
- `error-400-mes-sintetico.json` — el `400` inglés de un `mes` mal formado: el texto del
  servidor no se dibuja nunca (S7).
- `error-401-unauthorized-sintetico.json` — el `401` uniforme (`WWW-Authenticate: Bearer`
  va en la cabecera, no en el cuerpo).
- `error-403-access-sintetico.html`, `error-502-bad-gateway-sintetico.html`,
  `error-429-too-many-requests-sintetico.txt` — las tres fronteras: Cloudflare Access,
  una pasarela que no llegó a finanzas y el `429` en texto plano del cubo del túnel.
- `error-429-rate-limited-sintetico.json`, `error-500-internal-error-sintetico.json`,
  `error-503-database-busy-sintetico.json`, `error-503-tokens-busy-sintetico.json`,
  `error-404-no-encontrado-sintetico.json` — los cuerpos de error que las capturas no
  tienen (las doce contestaron `200`).

- `plan-respuestas-sintetico.json` — copia de `plan.json` con una sola forma cambiada: las
  tres `answers` contestadas como las contesta el servidor real (`true`, `"quincenal"`, `"no"`)
  y un elemento sintético en `income.savingLines`, `fixed.duplicates` y
  `unknowns.fixedGroupsNotCounted`. Las dos capturas llevan las tres respuestas a `null`, así que
  éste es el único fichero que prueba que la app acepta un escalar (booleano, texto o número) y
  que un `false` o un `""` no son una ausencia.

Ninguno de ellos lleva la cabecera `Retry-After` ni `WWW-Authenticate`: en el cliente
esos dos valores llegan por `FinanzasResponse`, no por el cuerpo.
