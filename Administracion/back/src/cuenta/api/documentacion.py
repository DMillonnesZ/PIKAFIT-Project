"""Cómo aparece la autenticación del panel en Swagger (drf-spectacular): Authorization: Bearer <token_acceso>."""
from drf_spectacular.extensions import OpenApiAuthenticationExtension


class AutenticacionJWTEsquema(OpenApiAuthenticationExtension):
    target_class = "cuenta.api.autenticacion.AutenticacionJWT"
    name = "token_acceso"

    def get_security_definition(self, auto_schema):
        return {"type": "http", "scheme": "bearer", "bearerFormat": "JWT",
                "description": "El token_acceso que entrega POST /api/v1/auth/sesion."}
