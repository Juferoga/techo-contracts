# techo-contracts

Servicio de edificios, unidades y contratos de arriendo de Techo, una plataforma de arriendos para estudiantes (proyecto académico con datos falsos). Está hecho con Quarkus 3.40.1.2 y Java 21, escucha en el puerto 8201 y guarda todo en el esquema `contracts` de Postgres. Las tablas las crea `techo-db`: el servicio no genera ni migra el esquema.

Expone `/buildings`, `/units`, `/leases`, `/ipc-rates`, `/health` y `/metrics`. El detalle está en [openapi/openapi.yaml](openapi/openapi.yaml). Confía en la red interna y no autoriza por rol, así que no lo publiques por el gateway.

## Cómo se corre

Construye la imagen desde esta carpeta, indicando dónde está `techo-java-commons`:

```sh
docker build --build-context commons=../../libs/techo-java-commons -t techo/contracts:dev .
```

Con Postgres ya migrado, la cola y el almacenamiento del entorno de `techo-dev` arriba:

```sh
cp .env.example .env
docker run --rm --network techo_default --env-file .env -p 127.0.0.1:8201:8201 techo/contracts:dev
```

La contraseña de `contracts_app` debe ser la misma con la que se creó la base. `/health` responde aunque la base, la cola o el almacenamiento no estén disponibles: solo dice que el proceso atiende. La imagen trae `wget` por si quieres usarlo en el chequeo de salud.

| Variable | Para qué | Si falta |
| --- | --- | --- |
| `PORT` | puerto HTTP | 8201 |
| `APP_ENV` | nombre del ambiente; solo aparece en el log de arranque | `local` |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_SCHEMA`, `DB_USER` | conexión a Postgres | `postgres`, `5432`, `techo`, `contracts`, `contracts_app` |
| `DB_PASSWORD` | contraseña de la base | sin valor: la base rechaza la conexión |
| `EVENT_PUBLISHER` | `sqs-routes` o `sns` | el servicio no arranca |
| `EVENT_ROUTES_FILE` | tabla de rutas para `sqs-routes` | en la imagen, `/opt/techo/rutas.json` |
| `QUEUE_NOTIFICATIONS_URL` | cola de `lease.created` con `sqs-routes` | con `sqs-routes` no arranca |
| `SQS_ENDPOINT` | solo en local | el de AWS |
| `SNS_TOPIC_ARN` | tema para `sns` | con `sns` no arranca |
| `AWS_REGION` | región | `us-east-1` |
| `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY` | credenciales para SQS en local | la cadena de credenciales de AWS |
| `S3_ENDPOINT` | dirección con la que el servicio borra archivos | la de AWS |
| `S3_PUBLIC_ENDPOINT` | dirección con la que se firman las URL del navegador | `S3_ENDPOINT` |
| `S3_BUCKET` | bucket | `techo-files` |
| `S3_ACCESS_KEY`, `S3_SECRET_KEY` | credenciales de S3 | la cadena de credenciales de AWS |

`config/rutas.json` es una copia de `contratos/eventos/rutas.json` del repo `techo` y va dentro de la imagen. Si cambia el contrato, vuelve a copiarla.

## Cómo se prueba

```sh
docker build --build-context commons=../../libs/techo-java-commons --target test .
```

No necesita base, cola ni almacenamiento: usa repositorios en memoria y dobles de SQS, SNS y S3. La construcción falla si una prueba falla o si la cobertura de líneas baja del 80 % (JaCoCo).

Las pruebas no ejercitan las consultas JPA. Para comprobar el mapeo, levanta un Postgres desechable con las migraciones de `techo-db` y recorre la API contra él.

Si tienes un JDK 21, instala antes `techo-java-commons` en tu repositorio local de Maven y usa `./mvnw verify`. Para regenerar el wrapper:

```sh
docker build --build-context commons=../../libs/techo-java-commons --target wrapper --output type=local,dest=. .
```

## Cómo se comporta

Reglas que el contrato HTTP no detalla:

- Un contrato en borrador se puede crear sobre una unidad en cualquier estado. La disponibilidad se exige al activarlo, y no se activa un contrato cuya fecha final ya pasó.
- Dos activaciones simultáneas sobre la misma unidad terminan en una activa y un 409. Lo garantizan la versión de la unidad y el índice único de contratos activos.
- Un contrato vence el día siguiente a su `endDate`, en hora de Bogotá. La tarea corre al arrancar y cada hora, y no emite eventos.
- El incremento exige un contrato activo y el IPC del año pedido. La fecha debe ser posterior al inicio y al incremento anterior, estar dentro del contrato y haber llegado: `rentAmount` cambia de inmediato, así que no se registran incrementos a futuro. El mismo año de IPC se puede usar otra vez con una fecha posterior. El resultado descarta las fracciones de peso.
- Al registrar una foto o un documento, la llave debe ser una que el servicio pudo entregar para esa unidad o ese contrato y ese tipo de archivo. No se comprueba que el archivo se haya cargado.
- La URL de carga dura 10 minutos y la de descarga, 5. Quien carga debe enviar el mismo `Content-Type` que pidió. La firma no limita el tamaño.
- Al borrar una foto se borra primero el registro y luego el archivo. Si el almacenamiento no responde, el archivo queda huérfano y se avisa en el log.
- Fotos: `image/jpeg`, `image/png` o `image/webp`. Documentos: `application/pdf`.
- Un contrato admite de 0 a 5 codeudores. El canon va de 1 a 1.000.000.000 de pesos y el IPC de 0 a 100.
- Responden 201 las creaciones, incluidos fotos, documentos e incrementos. La activación, la terminación y las URL de carga responden 200.
- Códigos de error propios: `INVALID_STATE_TRANSITION`, `VERSION_CONFLICT` y `UNIT_CODE_TAKEN`, los tres con 409. Un registro mencionado en el cuerpo que no existe da 422.
- Dos `PUT` simultáneos que crean el IPC del mismo año pueden terminar uno en 409; repetirlo funciona.

## Eventos

Solo emite `lease.created`, al activar un contrato, con `source` `contracts`. Se guarda en `outbox_events` en la misma transacción y un relevo lo publica cada 2 segundos, en lotes de 20. La entrega es al menos una vez: quien consuma debe descartar duplicados por `eventId`. No hay límite de intentos ni limpieza de la tabla; los fallos quedan en `attempts` y `last_error`.

## Registro y métricas

Cada petición deja en la salida una línea que es solo JSON, con `requestId`, `method`, `route`, `status` y `durationMs`. `route` es la plantilla, como `/leases/{id}/activation`, o `unmatched` si ningún recurso atendió la petición, también cuando la respuesta es 405 o 415. No lleva ids, datos personales, cuerpos ni cabeceras, y por eso no registra el `Remote-User`. `/health` y `/metrics` no se registran. Los demás mensajes del servicio salen como texto, con el `requestId` entre corchetes cuando vienen de una petición.

Para seguir una petición en Loki, busca su `X-Request-Id`.

Los contadores del outbox son `outbox_published_total` y `outbox_failed_total`; el segundo cuenta intentos fallidos. Las métricas del circuit breaker y los reintentos empiezan por `ft_`.

Los patrones del código están en [PATRONES.md](PATRONES.md).

## Licencia

El código y el contenido propio de este repo se publican bajo la [GNU General Public License, versión 2](LICENSE), sin versiones posteriores (SPDX `GPL-2.0-only`).

Quedan excluidos `mvnw`, `mvnw.cmd` y `.mvn/wrapper/maven-wrapper.properties`: son del Maven Wrapper de la Apache Software Foundation y se rigen por la Apache License 2.0. Los dos scripts se conservan sin cambios, con su cabecera. A esos tres archivos se aplican:

- [licenses/Apache-2.0.txt](licenses/Apache-2.0.txt): el texto completo de la licencia.
- [licenses/Maven-Wrapper-NOTICE.txt](licenses/Maven-Wrapper-NOTICE.txt): el archivo `NOTICE` del Maven Wrapper 3.3.4.

Los dos archivos de `licenses/` son textos de terceros y se copian sin modificar. Las dependencias que Maven descarga conservan sus propias licencias.

## Aviso académico

Proyecto académico, no es un canal oficial de la Universidad Distrital. Todos los datos son falsos.
