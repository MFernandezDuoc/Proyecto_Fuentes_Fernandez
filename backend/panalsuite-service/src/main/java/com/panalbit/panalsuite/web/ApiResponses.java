package com.panalbit.panalsuite.web;

import java.util.LinkedHashMap;
import java.util.Map;

/** Construye el formato {success, data|message} que consume la app movil. */
public final class ApiResponses {

    private ApiResponses() {
    }

    public static Map<String, Object> success(Object data) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        response.put("data", data);
        return response;
    }

    public static Map<String, Object> failure(String message) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", false);
        response.put("message", message);
        return response;
    }
}
