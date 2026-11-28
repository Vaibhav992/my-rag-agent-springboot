package com.airesearch.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.airesearch.common.error.ApplicationException;
import com.airesearch.common.error.ErrorCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

    private final MockMvcTester mvc = MockMvcTester.of(
            List.of(new FailingController()),
            builder -> builder.setControllerAdvice(new GlobalExceptionHandler()).build());

    @Test
    void translatesApplicationExceptionsToTheirStatusAndCode() {
        var response = mvc.get().uri("/missing").exchange();

        assertThat(response).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(response).bodyJson().extractingPath("$.code").isEqualTo("RESOURCE_NOT_FOUND");
        assertThat(response).bodyJson().extractingPath("$.detail").isEqualTo("Document does not exist");
    }

    @Test
    void listsEveryInvalidField() {
        var response = mvc.post()
                .uri("/validated")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"\"}")
                .exchange();

        assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(response).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
        assertThat(response).bodyJson().extractingPath("$.violations[0].field").isEqualTo("title");
    }

    @Test
    void hidesInternalDetailsOfUnexpectedFailures() {
        var response = mvc.get().uri("/broken").exchange();

        assertThat(response).hasStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response).bodyText().doesNotContain("connection string");
    }

    record TitleRequest(@NotBlank String title) {}

    @RestController
    static class FailingController {

        @GetMapping("/missing")
        void missing() {
            throw new ApplicationException(ErrorCode.RESOURCE_NOT_FOUND, "Document does not exist");
        }

        @GetMapping("/broken")
        void broken() {
            throw new IllegalStateException("connection string leaked");
        }

        @PostMapping("/validated")
        void validated(@Valid @RequestBody TitleRequest request) {}
    }
}
