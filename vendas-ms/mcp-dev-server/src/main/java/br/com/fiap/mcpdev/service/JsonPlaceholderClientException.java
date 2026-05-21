package br.com.fiap.mcpdev.service;

public final class JsonPlaceholderClientException extends RuntimeException {

    private final String code;

    public JsonPlaceholderClientException(String code, String message) {
        super(message);
        this.code = code;
    }

    public JsonPlaceholderClientException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
