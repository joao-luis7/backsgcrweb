package br.com.ifba.prg03projetosgcr.infrastructure.exception;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Positive;
import java.lang.reflect.Method;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalExceptionHandlerValidationTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        ReflectionTestUtils.setField(handler, "printStackTrace", false);
    }

    @SuppressWarnings("unused")
    private void endpointSimulado(Object dto, @Positive(message = "O ID deve ser positivo.") Long id) {
    }

    @Test
    void deveRetornarFieldErrorsOrdenadosESemStackTraceEmMethodArgumentNotValid() throws Exception {
        Method metodo = GlobalExceptionHandlerValidationTest.class
                .getDeclaredMethod("endpointSimulado", Object.class, Long.class);
        MethodParameter parameter = new MethodParameter(metodo, 0);

        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "clienteRequestDTO");
        bindingResult.addError(new FieldError("clienteRequestDTO", "telefone", "O telefone deve conter 11 dígitos."));
        bindingResult.addError(new FieldError("clienteRequestDTO", "endereco.bairro", "O bairro é obrigatório."));
        bindingResult.addError(new FieldError("clienteRequestDTO", "nome", "O nome do cliente é obrigatório."));

        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parameter, bindingResult);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/clientes/save");

        ResponseEntity<ErrorResponse> response = handler.handleMethodArgumentNotValid(ex, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(400, body.status());
        assertEquals("Bad Request", body.error());
        assertEquals("/clientes/save", body.path());
        assertNull(body.stackTrace());

        assertNotNull(body.fieldErrors());
        assertEquals(3, body.fieldErrors().size());
        assertEquals("endereco.bairro", body.fieldErrors().get(0).field());
        assertEquals("O bairro é obrigatório.", body.fieldErrors().get(0).message());
        assertEquals("nome", body.fieldErrors().get(1).field());
        assertEquals("telefone", body.fieldErrors().get(2).field());
        assertTrue(body.message().contains("endereco.bairro: O bairro é obrigatório."));
    }

    @Test
    void deveExtrairNomeLimpoDoParametroEmConstraintViolationException() throws Exception {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        Method metodo = GlobalExceptionHandlerValidationTest.class
                .getDeclaredMethod("endpointSimulado", Object.class, Long.class);

        Set<ConstraintViolation<GlobalExceptionHandlerValidationTest>> violations = validator
                .forExecutables()
                .validateParameters(this, metodo, new Object[]{"ok", -5L});

        ConstraintViolationException ex = new ConstraintViolationException(violations);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/produtos/findbyid/-5");

        ResponseEntity<ErrorResponse> response = handler.handleConstraintViolation(ex, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertNotNull(body.fieldErrors());
        assertEquals(1, body.fieldErrors().size());
        assertEquals("id", body.fieldErrors().get(0).field());
        assertEquals("O ID deve ser positivo.", body.fieldErrors().get(0).message());
        assertNull(body.stackTrace());
    }

    @Test
    void naoDevePreencherFieldErrorsEmExcecoesDeDominio() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/categorias/findbyid/999");
        RecursoNaoEncontradoException ex = new RecursoNaoEncontradoException("Categoria não encontrada.");

        ResponseEntity<ErrorResponse> response = handler.handleRecursoNaoEncontradoException(ex, request);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertNull(body.fieldErrors());
        assertNull(body.stackTrace());
    }
}
