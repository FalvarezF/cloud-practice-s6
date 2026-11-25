# Datos de conexión: Azure AD B2C + API Gateway + app Spring

Este archivo reúne los datos que necesito para configurar la app y API Gateway. Contiene identificadores reales de mi tenant, pero **ningún secreto ni token**. Los valores salen de lo que revisé en el portal de Azure y en la consola de AWS el 25-11-2026.

Aviso: este archivo vive dentro de un repositorio git. Los identificadores de tenant y de aplicación no son secretos, pero no conviene publicarlos. Antes de subir el repo conviene decidir si este archivo se commitea o se agrega al `.gitignore`.

## 1. Azure AD B2C

### Tenant
- **Nombre del tenant:** `cloudnative003bimestre4`
- **Dominio:** `cloudnative003bimestre4.onmicrosoft.com`
- **Dominio de inicio de sesión:** `cloudnative003bimestre4.b2clogin.com`
- **Id. de directorio (tenant id):** `ff160453-0b86-49a7-9930-1ffd59bee104`
- **Tipo:** Azure AD B2C. Las hojas de External Identities del portal responden que están deshabilitadas para tenants B2C.

### Aplicaciones registradas
- **`frontduoc-cloudnative003-b4`**, la que usa el autorizador:
  - Client ID: `3ff58b44-75fe-47ed-979e-3c853b68fb85`
  - URI de redirección (Web): `https://oauth.pstmn.io/v1/callback` y `https://jwt.ms`
  - Concesión implícita: habilitada.
  - Secreto de cliente: `prueba-autorizador-1d`, creado el 25-11-2026 y con expiración el 26-11-2026. El valor lo generó y lo guarda el dueño de la cuenta, y no está en este archivo.
- **`semana5`**:
  - Client ID: `178cc5c4-b948-4371-b3cf-77e2702dde4b`
  - URI de id. de aplicación: `https://cloudnative003bimestre4.onmicrosoft.com/178cc5c4-b948-4371-b3cf-77e2702dde4b`
  - Scope expuesto: `semana5`. Versión de token solicitada: 2.
  - Roles de aplicación: ninguno.
  - Secreto de cliente: 1, con expiración el 17-05-2027.
- **`frontcloud003b4-p1`**: Client ID `c8ab410e-6bec-4ae2-b61c-f1ad10b7c9bb`. Sin secretos.
- **`b2c-extensions-app`**: la usa Azure AD B2C internamente. No se modifica.

### Flujos de usuario
Hay dos, ambos de tipo "Registrarse e iniciar sesión", con MFA desactivado:
- **`B2C_1_login-cloudnative003-b4`**, el que uso para las pruebas.
- `B2C_1_frontb2c-cloud2`, que no toqué.

Configuración del flujo `B2C_1_login-cloudnative003-b4`:
- **Notificación del emisor (ISS):** formato con `/tfp/` (cambiado el 25-11-2026).
- **Vigencia del token de id.:** 60 minutos. Token de actualización: 14 días.
- **Claims emitidos hoy:** `country` y `jobTitle`, además de los estándar. No emite `extension_consultaRole`.
- **Atributos de usuario:** solo los integrados. El atributo personalizado `consultaRole` no existe.

### URLs del flujo
- **Authorize:** `https://cloudnative003bimestre4.b2clogin.com/cloudnative003bimestre4.onmicrosoft.com/B2C_1_login-cloudnative003-b4/oauth2/v2.0/authorize`
- **Token:** `https://cloudnative003bimestre4.b2clogin.com/cloudnative003bimestre4.onmicrosoft.com/B2C_1_login-cloudnative003-b4/oauth2/v2.0/token`
- **Descubrimiento OIDC:** `https://cloudnative003bimestre4.b2clogin.com/cloudnative003bimestre4.onmicrosoft.com/B2C_1_login-cloudnative003-b4/v2.0/.well-known/openid-configuration`
- **Claves públicas (JWKS):** `https://cloudnative003bimestre4.b2clogin.com/cloudnative003bimestre4.onmicrosoft.com/b2c_1_login-cloudnative003-b4/discovery/v2.0/keys`
- Otra forma de la misma URL de claves, con el tenant id: `https://cloudnative003bimestre4.b2clogin.com/ff160453-0b86-49a7-9930-1ffd59bee104/b2c_1_login-cloudnative003-b4/discovery/v2.0/keys`

### Valores que debe traer el token
Observados en un token de id. real emitido por el flujo:
- **`iss`:** `https://cloudnative003bimestre4.b2clogin.com/tfp/ff160453-0b86-49a7-9930-1ffd59bee104/b2c_1_login-cloudnative003-b4/v2.0/`
  - El nombre del flujo va **en minúsculas** dentro del `iss`, aunque el portal lo muestre con mayúsculas.
  - Lleva barra final.
- **`aud`:** `3ff58b44-75fe-47ed-979e-3c853b68fb85`
- **`tfp`:** `B2C_1_login-cloudnative003-b4`

## 2. API Gateway (AWS)

### API
- **Nombre:** `cloudnative-003-b4`
- **Tipo:** HTTP API
- **ID:** `0rarquviuh`
- **Región:** `us-east-1`
- **URL de invocación:** `https://0rarquviuh.execute-api.us-east-1.amazonaws.com`
- **Etapa:** `$default`, con implementación automática habilitada. Los cambios se aplican solos.

### Autorizador que acepta tokens de B2C
- **Nombre:** `azureb2c-tfp`
- **ID:** `r6w47r`
- **Tipo:** JWT
- **Origen de identidad:** `$request.header.Authorization`
- **Emisor:** `https://cloudnative003bimestre4.b2clogin.com/tfp/ff160453-0b86-49a7-9930-1ffd59bee104/b2c_1_login-cloudnative003-b4/v2.0/`
- **Audiencia:** `3ff58b44-75fe-47ed-979e-3c853b68fb85`

### Autorizadores anteriores
Los tres tienen el mismo emisor de Entra ID, `https://login.microsoftonline.com/ff160453-0b86-49a7-9930-1ffd59bee104/v2.0`, y la misma audiencia `3ff58b44-…`. **No aceptan tokens del flujo B2C**, porque el `iss` no coincide.
- `azure` (ID `6u7l1j`)
- `azureb2c` (ID `aimd0u`). El nombre es engañoso, porque usa el emisor de Entra.
- `azure2` (ID `zm5jyl`)

### Rutas
- `GET /datos`: con autorizador JWT y una integración HTTP.
- `GET /datos2`: con autorizador JWT.
- `GET /s3`: sin autorizador.
- `GET /s3/listS3Files`: con autorizador JWT y una integración HTTP.
- `GET /usuarios`: sin autorizador y con una integración HTTP.
- `GET /placeholder/todos/1`: ruta de prueba, con el autorizador `azureb2c-tfp` y una integración HTTP hacia `https://jsonplaceholder.typicode.com/todos/1`.

No comprobé cuál de los tres autorizadores anteriores usa cada una de las rutas que ya existían.

## 3. App Spring Boot

### Variables de entorno
- `SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI`: `https://cloudnative003bimestre4.b2clogin.com/tfp/ff160453-0b86-49a7-9930-1ffd59bee104/b2c_1_login-cloudnative003-b4/v2.0/`
- `SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_JWK_SET_URI`: `https://cloudnative003bimestre4.b2clogin.com/cloudnative003bimestre4.onmicrosoft.com/b2c_1_login-cloudnative003-b4/discovery/v2.0/keys`
- `SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_AUDIENCE`: `3ff58b44-75fe-47ed-979e-3c853b68fb85`
- `AWS_REGION`, `AWS_S3_BUCKET_NAME`, `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY` y `AWS_SESSION_TOKEN`: salen de mi cuenta AWS y no están en este archivo.

Dos advertencias sobre el código del proyecto:
- Hay que configurar **`issuer-uri` y `jwk-set-uri` juntos**. Con solo `issuer-uri`, Spring intenta el descubrimiento y falla con B2C.
- La propiedad `...jwt.audience` (singular) no es una propiedad estándar de Spring Boot. Lo habitual es `audiences`, y el código actual no tiene un validador de audiencia.

### Secretos de GitHub Actions
Los que usa `.github/workflows/ci-cd.yml`:
- `DOCKERHUB_USERNAME` y `DOCKERHUB_TOKEN`
- `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_SESSION_TOKEN`, `AWS_REGION` y `AWS_S3_BUCKET_NAME`
- `ISSUER_URI`, `JWK_SET_URI` y `AUDIENCE`, con los valores de la sección anterior.
- `EC2_HOST`, `EC2_USER`, `EC2_PORT` y `EC2_SSH_KEY`

### Roles
El código lee el claim `extension_consultaRole` y lo convierte en `ROLE_<valor en minúsculas>`. `GET /s3/files` exige `ROLE_profesor`. Como el atributo `consultaRole` no existe en B2C y el flujo no lo emite, hoy esa ruta devolvería 403 a todos.

## 4. Cómo probar

### Obtener un token
1. Abrir esta URL en el navegador:
   `https://cloudnative003bimestre4.b2clogin.com/cloudnative003bimestre4.onmicrosoft.com/B2C_1_login-cloudnative003-b4/oauth2/v2.0/authorize?client_id=3ff58b44-75fe-47ed-979e-3c853b68fb85&response_type=id_token&redirect_uri=https%3A%2F%2Fjwt.ms&response_mode=fragment&scope=openid&nonce=prueba1&prompt=login`
2. Iniciar sesión con un usuario de B2C. Si no existe, usar **Sign up now**.
3. B2C redirige a jwt.ms, que muestra el token y sus claims.

Con Postman: Authorization Code con PKCE, usando las URLs de authorize y token de la sección 1, el Client ID de `frontduoc-cloudnative003-b4`, el secreto que genere el dueño de la cuenta, el scope `openid 3ff58b44-75fe-47ed-979e-3c853b68fb85 offline_access` y el callback `https://oauth.pstmn.io/v1/callback`.

### Llamar al API
- Sin token, debe responder 401 `{"message":"Unauthorized"}`:
  `curl -i https://0rarquviuh.execute-api.us-east-1.amazonaws.com/placeholder/todos/1`
- Con token, debe responder 200 con el JSON de JSONPlaceholder:
  `curl -i -H "Authorization: Bearer <TOKEN>" https://0rarquviuh.execute-api.us-east-1.amazonaws.com/placeholder/todos/1`

Esta prueba dio 401 sin token y 200 con token el 25-11-2026.

## 5. Pendientes y limpieza
- Crear el atributo `consultaRole` en B2C y agregarlo a los atributos y a las notificaciones del flujo.
- Cambiar el `ISSUER_URI` del backend y del workflow al valor de la sección 3.
- Documentar o eliminar los tres autorizadores anteriores si ya no se usan.
- Eliminar la URI `https://jwt.ms` de la app cuando termine de probar.
- Eliminar el secreto `prueba-autorizador-1d` cuando termine de probar. Expira solo el 26-11-2026.
- Eliminar la ruta `/placeholder/todos/1` si no la necesito.
- La guía general para alumnos, con marcadores, está en `docs/api-gateway-b2c-issuer.md`.
