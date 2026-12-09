package cl.modania.modania_api.validation;

public final class ValidationRules {

    private ValidationRules() {
    }

    public static final String ALLOWED_EMAIL =
            "^[^@\\s]+@(gmail\\.com|duoc\\.cl|profesor\\.duoc\\.cl|modania\\.com)$";

    public static final String ALLOWED_EMAIL_MESSAGE =
            "Solo se permiten correos @gmail.com, @duoc.cl,@admin.com @profesor.duoc.cl o @modania.com";
}