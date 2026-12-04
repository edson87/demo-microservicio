package com.microservice.Login.exception;

/**
 * Se lanza cuando el usuario no existe, la contrasena no coincide
 * o la cuenta esta deshabilitada. Siempre respondemos 401 y el mismo
 * mensaje para no revelar cual de las tres cosas fallo.
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Usuario o contrasena incorrectos");
    }
}
