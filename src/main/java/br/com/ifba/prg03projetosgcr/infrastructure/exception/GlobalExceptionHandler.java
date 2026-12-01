package br.com.ifba.prg03projetosgcr.infrastructure.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDateTime;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Barreira global de tratamento de exceções da API REST (@RestControllerAdvice),
 * interceptando falhas de domínio, validação, banco de dados e protocolo HTTP
 * para retornar respostas padronizadas em ErrorResponse sem expor stack traces em produção (SEC-04).
 *
 * @author João Luis
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @Value("${server.error.include-exception:false}")
    private boolean printStackTrace;

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErrorResponse> handleRecursoNaoEncontradoException(
            RecursoNaoEncontradoException ex,
            HttpServletRequest request) {
        log.warn("Recurso não encontrado em {}: {}", request.getRequestURI(), ex.getMessage());
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), ex, request);
    }

    @ExceptionHandler(AutenticacaoException.class)
    public ResponseEntity<ErrorResponse> handleAutenticacaoException(
            AutenticacaoException ex,
            HttpServletRequest request) {
        log.warn("Falha de autenticação em {}: {}", request.getRequestURI(), ex.getMessage());
        return buildResponse(HttpStatus.UNAUTHORIZED, ex.getMessage(), ex, request);
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ErrorResponse> handleRegraNegocioException(
            RegraNegocioException ex,
            HttpServletRequest request) {
        log.warn("Violação de regra de negócio em {}: {}", request.getRequestURI(), ex.getMessage());
        String mensagem = ex.getMessage() != null ? ex.getMessage() : "Violação de regra de negócio.";
        // Compatibilidade transitória até a Task 06 migrar FuncionarioServiceImpl para AutenticacaoException
        HttpStatus status = (mensagem.contains("Credenciais inválidas") || mensagem.contains("Usuário inativo"))
                ? HttpStatus.UNAUTHORIZED
                : HttpStatus.BAD_REQUEST;
        return buildResponse(status, mensagem, ex, request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(
            IllegalArgumentException ex,
            HttpServletRequest request) {
        log.warn("Argumento inválido em {}: {}", request.getRequestURI(), ex.getMessage());
        String mensagem = ex.getMessage() != null ? ex.getMessage() : "Argumento inválido.";
        return buildResponse(HttpStatus.BAD_REQUEST, mensagem, ex, request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        String mensagem = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        log.warn("Erro de validação do DTO em {}: {}", request.getRequestURI(), mensagem);
        return buildResponse(HttpStatus.BAD_REQUEST, mensagem, ex, request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request) {
        String mensagem = ex.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.joining("; "));
        log.warn("Violação de restrição em parâmetros em {}: {}", request.getRequestURI(), mensagem);
        return buildResponse(HttpStatus.BAD_REQUEST, mensagem, ex, request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingServletRequestParameter(
            MissingServletRequestParameterException ex,
            HttpServletRequest request) {
        String mensagem = String.format("O parâmetro obrigatório '%s' não foi informado.", ex.getParameterName());
        log.warn("Parâmetro ausente em {}: {}", request.getRequestURI(), mensagem);
        return buildResponse(HttpStatus.BAD_REQUEST, mensagem, ex, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {
        log.warn("Payload JSON malformado ou enum inválido em {}: {}", request.getRequestURI(), ex.getMessage());
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Corpo da requisição JSON inválido ou com formato incorreto.",
                ex,
                request
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request) {
        String parametro = ex.getName();
        String valor = ex.getValue() != null ? ex.getValue().toString() : "null";
        String mensagem = String.format(
                "Parâmetro '%s' inválido: o valor '%s' não é compatível com o tipo esperado.",
                parametro, valor
        );
        log.warn("Tipo de parâmetro inválido em {}: {}", request.getRequestURI(), mensagem);
        return buildResponse(HttpStatus.BAD_REQUEST, mensagem, ex, request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleHttpRequestMethodNotSupported(
            HttpRequestMethodNotSupportedException ex,
            HttpServletRequest request) {
        String mensagem = String.format(
                "Método HTTP '%s' não é suportado para este endpoint.",
                ex.getMethod()
        );
        log.warn("Método HTTP não suportado em {}: {}", request.getRequestURI(), mensagem);
        return buildResponse(HttpStatus.METHOD_NOT_ALLOWED, mensagem, ex, request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(
            NoResourceFoundException ex,
            HttpServletRequest request) {
        String mensagem = "Endpoint não encontrado: " + request.getRequestURI();
        log.warn("Rota inexistente acessada: {}", request.getRequestURI());
        return buildResponse(HttpStatus.NOT_FOUND, mensagem, ex, request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrityViolation(
            DataIntegrityViolationException ex,
            HttpServletRequest request) {
        log.error("Violação de integridade de dados em {}: {}", request.getRequestURI(), ex.getMessage());
        return buildResponse(
                HttpStatus.CONFLICT,
                "Conflito de integridade de dados: o registro viola uma restrição única ou possui vínculos ativos.",
                ex,
                request
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(
            Exception ex,
            HttpServletRequest request) {
        log.error("Erro interno inesperado em {}", request.getRequestURI(), ex);
        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocorreu um erro interno no servidor.",
                ex,
                request
        );
    }

    private ResponseEntity<ErrorResponse> buildResponse(
            HttpStatus status,
            String message,
            Exception ex,
            HttpServletRequest request) {
        String stackTrace = null;
        if (printStackTrace && ex != null) {
            StringWriter sw = new StringWriter();
            ex.printStackTrace(new PrintWriter(sw));
            stackTrace = sw.toString();
        }
        ErrorResponse body = new ErrorResponse(
                LocalDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI(),
                stackTrace
        );
        return ResponseEntity.status(status).body(body);
    }
}
