package br.com.ifba.prg03projetosgcr.infrastructure.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Barreira global de tratamento de exceções da API REST (@RestControllerAdvice),
 * interceptando falhas de domínio, validação de campos (@Valid/@Validated), banco de dados
 * e protocolo HTTP para retornar respostas padronizadas em ErrorResponse sem expor stack traces em produção (SEC-04).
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
        return buildResponse(HttpStatus.BAD_REQUEST, mensagem, ex, request);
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
        List<FieldValidationError> erros = new ArrayList<>();

        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            erros.add(new FieldValidationError(
                    fieldError.getField(),
                    mensagemPadraoOuFallback(fieldError.getDefaultMessage())
            ));
        }

        for (ObjectError globalError : ex.getBindingResult().getGlobalErrors()) {
            erros.add(new FieldValidationError(
                    globalError.getObjectName(),
                    mensagemPadraoOuFallback(globalError.getDefaultMessage())
            ));
        }

        return buildValidationResponse(erros, ex, request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request) {
        List<FieldValidationError> erros = ex.getConstraintViolations().stream()
                .map(v -> new FieldValidationError(
                        extrairNomeParametroFolha(v.getPropertyPath() != null ? v.getPropertyPath().toString() : null),
                        mensagemPadraoOuFallback(v.getMessage())
                ))
                .toList();

        return buildValidationResponse(erros, ex, request);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleHandlerMethodValidation(
            HandlerMethodValidationException ex,
            HttpServletRequest request) {
        List<FieldValidationError> erros = new ArrayList<>();

        for (ParameterValidationResult result : ex.getParameterValidationResults()) {
            String paramName = result.getMethodParameter().getParameterName();
            String fallbackField = (paramName != null && !paramName.isBlank()) ? paramName : "parametro";

            for (MessageSourceResolvable resolvable : result.getResolvableErrors()) {
                if (resolvable instanceof FieldError fieldError) {
                    erros.add(new FieldValidationError(
                            fieldError.getField(),
                            mensagemPadraoOuFallback(fieldError.getDefaultMessage())
                    ));
                } else {
                    erros.add(new FieldValidationError(
                            fallbackField,
                            mensagemPadraoOuFallback(resolvable.getDefaultMessage())
                    ));
                }
            }
        }

        return buildValidationResponse(erros, ex, request);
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

    private ResponseEntity<ErrorResponse> buildValidationResponse(
            List<FieldValidationError> errosBrutos,
            Exception ex,
            HttpServletRequest request) {
        List<FieldValidationError> errosOrdenados = errosBrutos.stream()
                .sorted(Comparator.comparing(FieldValidationError::field)
                        .thenComparing(FieldValidationError::message))
                .distinct()
                .toList();

        String mensagemResumo = errosOrdenados.isEmpty()
                ? "Erro de validação nos dados enviados."
                : errosOrdenados.stream()
                        .map(erro -> erro.field() + ": " + erro.message())
                        .collect(Collectors.joining("; "));

        log.warn("Erro de validação em {} ({} campo(s)): {}",
                request.getRequestURI(), errosOrdenados.size(), mensagemResumo);

        ErrorResponse body = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                mensagemResumo,
                request.getRequestURI(),
                errosOrdenados,
                extrairStackTraceSeHabilitado(ex)
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    private ResponseEntity<ErrorResponse> buildResponse(
            HttpStatus status,
            String message,
            Exception ex,
            HttpServletRequest request) {
        ErrorResponse body = new ErrorResponse(
                LocalDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI(),
                extrairStackTraceSeHabilitado(ex)
        );
        return ResponseEntity.status(status).body(body);
    }

    private String extrairStackTraceSeHabilitado(Exception ex) {
        if (!printStackTrace || ex == null) {
            return null;
        }
        StringWriter sw = new StringWriter();
        ex.printStackTrace(new PrintWriter(sw));
        return sw.toString();
    }

    private String extrairNomeParametroFolha(String propertyPath) {
        if (propertyPath == null || propertyPath.isBlank()) {
            return "parametro";
        }
        int ultimoPonto = propertyPath.lastIndexOf('.');
        return ultimoPonto >= 0 ? propertyPath.substring(ultimoPonto + 1) : propertyPath;
    }

    private String mensagemPadraoOuFallback(String defaultMessage) {
        return (defaultMessage != null && !defaultMessage.isBlank())
                ? defaultMessage
                : "Valor inválido.";
    }
}
