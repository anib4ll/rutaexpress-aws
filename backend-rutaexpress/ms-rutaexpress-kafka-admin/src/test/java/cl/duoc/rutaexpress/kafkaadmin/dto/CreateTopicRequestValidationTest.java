package cl.duoc.rutaexpress.kafkaadmin.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CreateTopicRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void acceptsValidTopicConfiguration() {
        CreateTopicRequest request = new CreateTopicRequest(
                "rutaexpress.test.events.v1",
                3,
                2,
                604_800_000,
                "delete",
                1);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void rejectsInvalidTopicNameAndConfiguration() {
        CreateTopicRequest request = new CreateTopicRequest(
                "topico con espacios",
                0,
                3,
                1_000,
                "unknown",
                3);

        assertThat(validator.validate(request)).hasSizeGreaterThanOrEqualTo(5);
    }
}
