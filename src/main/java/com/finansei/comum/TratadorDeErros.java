package com.finansei.comum;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Formato único de erro da API: ProblemDetail (RFC 9457), com "campos" nos erros de validação. */
@RestControllerAdvice
class TratadorDeErros extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(TratadorDeErros.class);

    record CampoInvalido(String campo, String mensagem) {
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<CampoInvalido> campos = e.getBindingResult().getFieldErrors().stream()
                .map(erro -> new CampoInvalido(erro.getField(), erro.getDefaultMessage()))
                .toList();
        ProblemDetail erro = ProblemDetail.forStatusAndDetail(status, "Há campos inválidos na requisição.");
        erro.setProperty("campos", campos);
        return ResponseEntity.status(status).headers(headers).body(erro);
    }

    /** Todo erro do Spring MVC passa por aqui. A mensagem original pode citar classes internas, então é trocada. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception e, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            log.error("Erro ao atender a requisição", e);
        }
        // Nas exceções lançadas pela própria aplicação, a mensagem foi escrita para o usuário
        String mensagem = e instanceof ResponseStatusException nossa && nossa.getReason() != null
                ? nossa.getReason()
                : mensagemPadrao(status);
        return ResponseEntity.status(status).headers(headers)
                .body(ProblemDetail.forStatusAndDetail(status, mensagem));
    }

    @ExceptionHandler
    ResponseEntity<ProblemDetail> semAutenticacao(AuthenticationException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .body(ProblemDetail.forStatusAndDetail(
                        HttpStatus.UNAUTHORIZED, "Token ausente, inválido ou expirado."));
    }

    @ExceptionHandler
    ProblemDetail semPermissao(AccessDeniedException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Você não tem acesso a este recurso.");
    }

    @ExceptionHandler
    ProblemDetail urlRejeitada(RequestRejectedException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "O endereço da requisição é inválido.");
    }

    @ExceptionHandler
    ProblemDetail erroInesperado(Exception e) {
        log.error("Erro inesperado", e);
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, mensagemPadrao(HttpStatus.INTERNAL_SERVER_ERROR));
    }

    private static String mensagemPadrao(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> "O corpo da requisição está ausente ou malformado.";
            case 404 -> "Recurso não encontrado.";
            case 405 -> "Método HTTP não permitido nesta rota.";
            case 415 -> "Envie o corpo da requisição em JSON.";
            default -> status.is5xxServerError()
                    ? "Erro interno. Tente novamente mais tarde."
                    : "Não foi possível atender a requisição.";
        };
    }
}
