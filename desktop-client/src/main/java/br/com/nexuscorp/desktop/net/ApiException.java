package br.com.nexuscorp.desktop.net;

public class ApiException extends RuntimeException {

    private final int status;
    private final String title;
    private final String errorCode;
    private final boolean networkError;

    public ApiException(int status, String title, String detail, String errorCode, boolean networkError) {
        super(detail != null && !detail.isBlank() ? detail : title);
        this.status = status;
        this.title = title;
        this.errorCode = errorCode;
        this.networkError = networkError;
    }

    public static ApiException networkFailure(Throwable cause) {
        return new ApiException(
                0,
                "Sem conexão com o servidor",
                "Não foi possível conectar à intranet/servidor: " + cause.getMessage(),
                "NETWORK_UNREACHABLE",
                true
        );
    }

    public int getStatus() { return status; }
    public String getTitle() { return title; }
    public String getErrorCode() { return errorCode; }
    public boolean isNetworkError() { return networkError; }
}