# Autorizador JWT de API Gateway con Azure AD B2C: el problema del issuer

En esta guía explico por qué el autorizador JWT de API Gateway no acepta los tokens de Azure AD B2C a la primera, qué ajuste hago en el flujo de usuario para resolverlo y cómo comprobar que funciona. Uso marcadores en lugar de valores reales: cada uno de ustedes debe reemplazarlos con los datos de su propio tenant.

## Marcadores que uso 



- `<tenant>`: el nombre de tu tenant B2C, por ejemplo el que aparece antes de `.onmicrosoft.com`.
- `<tenant-id>`: el Id. de directorio (inquilino). Está en *Registros de aplicaciones → tu app → Información general*.
- `<policy-name>`: el nombre de tu flujo de usuario, por ejemplo `B2C_1_mi-flujo`.
- `<policy-name-minusculas>`: el mismo nombre del flujo, pero todo en minúsculas, por ejemplo `b2c_1_mi-flujo`. Más abajo explico por qué importa.
- `<client-id>`: el Id. de aplicación (cliente) de tu app registrada. Lo uso como *audience*.
- `<api-id>` y `<region>`: el identificador y la región de tu HTTP API en API Gateway.

## El problema

El autorizador JWT de un HTTP API de API Gateway toma el *issuer* que le configuro y le agrega `/.well-known/openid-configuration` para descubrir las claves públicas. Con B2C esto se rompe, y lo comprobé abriendo las URLs en el navegador:

- Sin el nombre del flujo, `https://<tenant>.b2clogin.com/<tenant-id>/v2.0/.well-known/openid-configuration` responde que el recurso no existe.
- Con el flujo en la ruta, `https://<tenant>.b2clogin.com/<tenant>.onmicrosoft.com/<policy-name>/v2.0/.well-known/openid-configuration` sí responde con el JSON.

Por defecto, el `iss` de los tokens de B2C es `https://<tenant>.b2clogin.com/<tenant-id>/v2.0/`. Es decir, el *issuer* real del token no es descubrible por sí solo, y la URL que sí es descubrible no coincide con ese `iss`. Esa es la causa del rechazo.

## El ajuste en el flujo de usuario

Los flujos de usuario de B2C permiten cambiar el formato del `iss`, de modo que incluya el flujo en la ruta.

1. Entro en el portal de Azure, abro **Azure AD B2C** y voy a **Flujos de usuario**.
2. Abro mi flujo (`<policy-name>`) y entro en **Propiedades**.
3. Bajo hasta **Configuración de compatibilidad de token**.
4. En **Notificación del emisor (ISS)** hay dos opciones:
   - `https://<domain>/<tenant-id>/v2.0/` (la opción por defecto).
   - `https://<domain>/tfp/<tenant-id>/<policy-name>/v2.0/`
5. Selecciono la segunda opción y hago clic en **Guardar**. Azure confirma con el mensaje *"Las propiedades del flujo de usuario se actualizaron correctamente"*.

Este cambio solo afecta a los tokens nuevos. Los tokens ya emitidos conservan el `iss` anterior hasta que expiran, que son 60 minutos para el token de id. según mi configuración. Si quiero volver atrás, vuelvo a seleccionar la primera opción.

## Cuidado con las mayúsculas

El portal muestra el nombre del flujo con mayúsculas, por ejemplo `B2C_1_mi-flujo`. Pero el `iss` que B2C escribe dentro del token lleva el nombre **en minúsculas**: `.../tfp/<tenant-id>/b2c_1_mi-flujo/v2.0/`.

API Gateway compara el *issuer* como texto exacto y distingue mayúsculas de minúsculas. Por eso, en el autorizador debo escribir el nombre del flujo en minúsculas, tal como lo emite el token, y no como aparece en el portal. Yo mismo cometí ese error al configurarlo la primera vez, y lo corregí después de ver el `iss` real de un token en jwt.ms.

## Configuración en API Gateway

En el autorizador JWT del HTTP API uso estos valores:

- **Origen de identidad:** `$request.header.Authorization`
- **Issuer:** `https://<tenant>.b2clogin.com/tfp/<tenant-id>/<policy-name-minusculas>/v2.0/`
- **Audience:** `<client-id>`

Tengo cuidado con la barra final del *issuer*, porque debe coincidir exactamente con el `iss` del token. Después asocio el autorizador a las rutas que quiero proteger. En un HTTP API con implementación automática en la etapa `$default`, el cambio se aplica solo.

Para probar sin tocar mis rutas reales, creo una ruta de prueba, por ejemplo `GET /placeholder/todos/1`, con una integración HTTP hacia `https://jsonplaceholder.typicode.com/todos/1`. JSONPlaceholder es una API pública con datos ficticios.

## Cómo obtengo un token para probar

El flujo de usuario de B2C exige que una persona inicie sesión, así que no existe una forma de sacar el token solo con un secreto de cliente desde la línea de comandos.

1. En mi app registrada agrego `https://jwt.ms` como URI de redirección de tipo **Web**. La app debe tener habilitada la concesión implícita para tokens de id.
2. Abro esta URL en el navegador, con mis datos:
   `https://<tenant>.b2clogin.com/<tenant>.onmicrosoft.com/<policy-name>/oauth2/v2.0/authorize?client_id=<client-id>&response_type=id_token&redirect_uri=https%3A%2F%2Fjwt.ms&response_mode=fragment&scope=openid&nonce=prueba1&prompt=login`
3. Inicio sesión con mi usuario de B2C. Si no tengo uno, uso **Sign up now**.
4. B2C me redirige a jwt.ms, que muestra el token y sus claims. Ahí compruebo el `iss` y el `aud`.

El token es una credencial. No lo pego en documentos ni en repositorios.

## Cómo lo verifico

1. Sin token, la ruta debe responder 401:
   `curl -i https://<api-id>.execute-api.<region>.amazonaws.com/placeholder/todos/1`
   La respuesta esperada es `{"message":"Unauthorized"}`.
2. Con el token de jwt.ms, la ruta debe responder 200:
   `curl -i -H "Authorization: Bearer <TOKEN>" https://<api-id>.execute-api.<region>.amazonaws.com/placeholder/todos/1`
   La respuesta esperada es el JSON de JSONPlaceholder (`userId`, `id`, `title`, `completed`).
3. Comparo el claim `iss` del token con el *issuer* del autorizador. Deben ser idénticos, incluida la barra final y las minúsculas.
4. Compruebo que `aud` sea igual a `<client-id>`.

## Lo que verifiqué

Con mi tenant de prueba, la ruta de prueba protegida con el autorizador nuevo dio estos resultados:

- Sin token: responde 401 `Unauthorized`.
- Con un token de id. emitido por mi flujo de usuario: responde 200 con el JSON de JSONPlaceholder.
- El token tenía `aud` igual al `<client-id>` de mi app y un `iss` con el formato `/tfp/` y el nombre del flujo en minúsculas.

Dos detalles que también observé:

- Después de cambiar el ajuste ISS, el documento de descubrimiento sigue mostrando el `issuer` en el formato por defecto, sin `/tfp/`. El ajuste cambia el `iss` de los tokens pero no ese documento. Aun así, API Gateway aceptó el token, así que no necesita que ambos coincidan.
- No probé el autorizador con el nombre del flujo en mayúsculas después de corregirlo. Por eso sé que la configuración en minúsculas funciona, pero no puedo demostrar que las mayúsculas fueran la única causa del primer rechazo.

## Si API Gateway sigue rechazando el token

Si el autorizador JWT sigue devolviendo 401, hay dos alternativas:

- Usar un autorizador Lambda, que valida el token contra el `jwks_uri` del flujo. No aplica si la consigna exige el autorizador JWT nativo.
- Dejar que el backend valide el JWT. En Spring configuro `issuer-uri` junto con `jwk-set-uri`, para que no haga descubrimiento y solo compare el `iss`.

## Aviso sobre el backend

Si cambio el formato del `iss` en el flujo, el `issuer-uri` de mi backend Spring debe cambiar al mismo valor nuevo, con el nombre del flujo en minúsculas. Si no, el backend rechazará los tokens aunque el gateway los acepte.

## Limpieza después de probar

Cuando termino, elimino lo que solo sirvió para la prueba:

- La URI de redirección `https://jwt.ms` de mi app.
- Cualquier secreto de cliente que haya creado solo para probar.
- La ruta de prueba `/placeholder/todos/1`, si no la necesito.
