package com.panalbit.panalsuite.web;

/** Error de negocio que se devuelve al cliente dentro del sobre JSON. */
public class ApiException extends RuntimeException {

    public ApiException(String message) {
        super(message);
    }
}
