# Flujo de perfil de usuario (Auth + Firestore)

Este documento describe el flujo de alta, carga y edicion de perfil de usuario en la app Android.

## Objetivo

Permitir que el usuario pueda:

- Guardar sus datos de perfil al registrarse.
- Recuperar esos datos al iniciar sesion.
- Modificar sus datos desde Home (todo menos el correo).
- Cambiar password de forma opcional desde el mismo dialogo.

## Dato fuente

- Autenticacion: Firebase Auth
- Perfil editable: Firestore (`users/{uid}`)

## Estructura en Firestore

Coleccion: `users`
Documento: `{uid}`

Campos:

- `email: string`
- `name: string`
- `lastName: string`
- `language: "es" | "en"`
- `updatedAt: serverTimestamp`

## Flujo implementado

### 1) Registro

Al crear usuario:

1. Se crea cuenta en Firebase Auth.
2. Se construye `UserProfile(name, lastName, language)`.
3. Se guarda en `users/{uid}`.
4. Se actualiza `displayName` en Auth con `name + lastName`.
5. Se guarda idioma local en preferencias.

### 2) Login / carga de Home

Al iniciar sesion:

1. Se obtiene `uid` y `email` del usuario autenticado.
2. Se intenta cargar `users/{uid}` en Firestore.
3. Si existe perfil, se usa para:
   - nombre mostrado en Home,
   - idioma UI.
4. Si falla carga remota, se usan valores fallback (email + idioma local).

### 3) Modificar usuario (nuevo boton en Home)

Dialogo "Modificar usuario":

- Email (solo lectura)
- Nombre
- Apellidos
- Idioma
- Nueva password (opcional)

Al guardar:

1. Se valida password solo si se rellena (minimo 6).
2. Se guarda perfil en Firestore.
3. Se actualiza `displayName` en Auth.
4. Si hay nueva password, se intenta `updatePassword`.
5. Se actualizan estados locales y mensaje en snackbar.

## Reglas de negocio

- El email no se puede editar desde UI.
- La nueva password es opcional.
- Si la password no va vacia, debe tener >= 6 caracteres.
- Si `updatePassword` falla por sesion antigua, mostrar mensaje para re-login.

## Textos i18n agregados

Claves nuevas:

- `modify_user`
- `modify_user_title`
- `save_changes`
- `new_password`
- `new_password_hint`
- `user_update_success`
- `user_update_error`
- `user_update_password_error`

Archivos:

- `app/src/main/assets/i18n/messages_en.properties`
- `app/src/main/assets/i18n/messages_es.properties`
- `app/src/main/java/org/sergiomc/chess/AppLanguage.kt`

## QA manual rapido

1. Registrar usuario con nombre/apellidos.
2. Entrar en Home y validar nombre mostrado.
3. Pulsar "Modificar usuario" y cambiar nombre + idioma.
4. Guardar y validar que:
   - cambia el idioma,
   - cambia el nombre mostrado,
   - persiste al cerrar y abrir app.
5. Probar cambio de password:
   - con menos de 6 -> error de validacion,
   - con 6+ -> intento de update.
6. Cerrar sesion y volver a entrar: el perfil debe seguir igual.

## Notas

- Si `updatePassword` devuelve error de credenciales antiguas, pedir re-login.
- El perfil en Firestore se mantiene como fuente principal para datos editables.

