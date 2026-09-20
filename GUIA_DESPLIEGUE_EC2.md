# RutaExpress: despliegue económico en una EC2

Esta versión ejecuta Angular, BFF, Shipments y PostgreSQL en una sola instancia EC2 mediante Docker Compose. API Gateway continúa siendo el único endpoint utilizado por Angular para las operaciones del backend.

## 1. Arquitectura

```text
CloudFront HTTPS -> Angular/Nginx (EC2:80)
Angular -> API Gateway HTTP API + JWT Authorizer
API Gateway -> Nginx (EC2:80) -> BFF:8080
BFF -> Shipments:8081
Shipments -> PostgreSQL:5432
```

Los puertos 8080, 8081 y 5432 quedan solamente en la red interna de Docker. El único puerto público de la aplicación es el 80 de Nginx.

## 2. Crear la instancia

Configuración inicial recomendada:

- Región: `us-east-1`, para mantenerla junto a API Gateway.
- Sistema: Ubuntu Server LTS.
- Tipo inicial: `t3.micro`.
- Disco: 12 GB `gp3`.
- Security Group:
  - SSH 22: solamente desde `Mi IP`.
  - HTTP 80: `0.0.0.0/0`.
  - No abrir 5432, 8080 ni 8081.

Si `t3.micro` resulta inestable, utilizar `t3.small` solamente durante las pruebas y detenerla al finalizar.

## 3. Instalar Docker

Conectarse por SSH y ejecutar:

```bash
sudo apt update
sudo apt install -y docker.io docker-compose-v2
sudo systemctl enable --now docker
sudo usermod -aG docker ubuntu
```

Cerrar la sesión SSH y volver a entrar para aplicar el grupo `docker`.

Crear swap para una instancia de 1 GB:

```bash
sudo fallocate -l 2G /swapfile
sudo chmod 600 /swapfile
sudo mkswap /swapfile
sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
```

## 4. Subir el proyecto

Los directorios deben quedar juntos:

```text
/home/ubuntu/RutaExpress/
├── backend-rutaexpress/
└── frontend-rutaexpress/
```

Se pueden clonar desde GitHub o copiar mediante SCP.

## 5. Configurar variables

Dentro de `backend-rutaexpress`:

```bash
cp .env.example .env
nano .env
```

Contenido inicial:

```dotenv
POSTGRES_DB=rutaexpress
POSTGRES_USER=rutaexpress
POSTGRES_PASSWORD=UNA_CONTRASENA_LARGA_Y_UNICA
FRONTEND_PORT=80
API_BASE_URL=https://example.com/api
```

La URL de ejemplo permite construir inicialmente el frontend. Se reemplazará después de crear API Gateway. El archivo `.env` no debe subirse a GitHub.

Para probar primero en Windows con Docker Desktop, se puede usar `FRONTEND_PORT=4200` y `API_BASE_URL=http://localhost:4200/api`. De esa forma se conserva la Redirect URI local que ya utiliza el proyecto. En EC2 se debe volver a `FRONTEND_PORT=80`.

## 6. Construir e iniciar

Desde `backend-rutaexpress`:

```bash
docker compose up -d --build
docker compose ps
docker compose logs --tail=100 database shipments bff frontend
```

Comprobar desde el navegador:

```text
http://DNS_PUBLICO_EC2
```

Una solicitud directa sin token debe responder `401`:

```bash
curl -i http://DNS_PUBLICO_EC2/api/shipments
```

## 7. Configurar API Gateway

Crear una **HTTP API** en API Gateway y agregar una integración HTTP hacia:

```text
http://DNS_PUBLICO_EC2
```

Crear estas rutas:

```text
GET   /api/shipments
POST  /api/shipments
PATCH /api/shipments/{id}/status
```

Crear un JWT Authorizer con:

```text
Issuer:
https://login.microsoftonline.com/d9ab0be1-7766-4967-8d06-2314dcb17071/v2.0

Audience:
d7a86866-e36e-4142-91cc-aba754562988
```

Asociar el Authorizer a las tres rutas. Configurar como authorization scope:

```text
api://d7a86866-e36e-4142-91cc-aba754562988/Shipments.ReadWrite
```

Configurar CORS temporalmente para `http://localhost:4200` y posteriormente para la URL de CloudFront. Permitir:

- Métodos: `GET`, `POST`, `PATCH`, `OPTIONS`.
- Encabezados: `Authorization`, `Content-Type`.

## 8. Colocar la URL real de API Gateway

Editar `.env`:

```dotenv
API_BASE_URL=https://ID_API.execute-api.us-east-1.amazonaws.com/api
```

Reconstruir solamente el frontend:

```bash
docker compose up -d --build frontend
```

## 9. Proporcionar HTTPS con CloudFront

Crear una distribución CloudFront:

- Origin domain: DNS público de la EC2.
- Protocol hacia el origen: HTTP, puerto 80.
- Viewer protocol policy: Redirect HTTP to HTTPS.
- Default root object: `index.html`.

La dirección resultante será similar a:

```text
https://dxxxxxxxxxxxxx.cloudfront.net
```

En Microsoft Entra ID, agregar esa dirección como Redirect URI de tipo SPA y como logout URL cuando corresponda. El proyecto usa `window.location.origin`, por lo que adopta automáticamente la URL de CloudFront.

Agregar también esa URL a CORS de API Gateway.

## 10. Pruebas para la rúbrica

Guardar evidencias de:

1. Contenedores activos con `docker compose ps`.
2. Angular abierto desde CloudFront.
3. Inicio y cierre de sesión con Entra ID.
4. Access token con `iss`, `aud`, `scp`, `roles` y `exp`.
5. API Gateway con las tres rutas y el JWT Authorizer asociado.
6. Solicitud sin token: `401`.
7. Token válido sin rol administrativo al hacer POST/PATCH: `403`.
8. Token válido con rol: respuestas exitosas y JSON de envíos.
9. PostgreSQL activo dentro de EC2.

Para consultar los datos:

```bash
docker compose exec database psql -U rutaexpress -d rutaexpress
```

Dentro de PostgreSQL:

```sql
SELECT * FROM shipments ORDER BY id;
```

## 11. Control de costos

Al terminar una sesión de trabajo, detener la instancia desde la consola de EC2. Antes de detenerla, no es necesario ejecutar `docker compose down`; los contenedores tienen política de reinicio y volverán a iniciar con la EC2.

No ejecutar `docker compose down -v`, porque `-v` elimina el volumen de PostgreSQL y sus datos.
