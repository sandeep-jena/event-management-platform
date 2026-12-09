package com.eventmanagement.participant;

import java.util.List;
import java.util.Map;
import org.hibernate.type.format.jackson.JacksonJsonFormatMapper;
import org.hibernate.type.spi.TypeConfiguration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RegistrationJsonMapperTest {
    @Test
    void hibernateMapperRoundTripsAnswerMap() throws Exception {
        var type = ParticipantRegistration.class.getDeclaredField("answers").getGenericType();
        var javaType = new TypeConfiguration().getJavaTypeRegistry().resolveDescriptor(type);
        var mapper = new JacksonJsonFormatMapper();
        var answers = Map.of("meal", List.of("Vegetarian"), "college", List.of("ABC Engineering College"));
        String json = mapper.toString(answers, javaType, null);
        assertEquals(answers, mapper.fromString(json, javaType, null));
    }
}
