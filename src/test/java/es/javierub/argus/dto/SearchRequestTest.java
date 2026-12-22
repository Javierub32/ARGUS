package es.javierub.argus.dto;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SearchRequestTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void defaultsKWhenThePropertyIsOmitted() {
        SearchRequest request = mapper.readValue("""
                {"projectRoot":".", "question":"Test"}
                """, SearchRequest.class);

        assertEquals(5, request.getK());
    }

    @Test
    void preservesExplicitNullForValidation() {
        SearchRequest request = mapper.readValue("""
                {"projectRoot":".", "question":"Test", "k":null}
                """, SearchRequest.class);

        assertNull(request.getK());
    }
}
