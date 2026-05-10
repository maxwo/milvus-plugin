package io.kestra.plugin.milvus;

import io.kestra.core.junit.annotations.KestraTest;
import io.kestra.core.models.property.Property;
import io.kestra.core.runners.RunContext;
import io.kestra.core.runners.RunContextFactory;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * This test will only test the main task, this allow you to send any input
 * parameters to your task and test the returning behaviour easily.
 */
@KestraTest
class CreateCollectionTest {
    @Inject
    private RunContextFactory runContextFactory;

    @Test
    void shouldCreateCollection() throws Exception {
        RunContext runContext = runContextFactory.of();

        CreateCollection task = CreateCollection.builder()
            .collectionName(Property.ofValue("helloWorld"))
            .primaryKey(Property.ofValue("id"))
            .fields(Property.ofValue(List.of("field1", "field2")))
            .vectors(Property.ofValue(List.of("embedding")))
            .build();

        CreateCollection.CreateCollectionOutput runOutput = task.run(runContext);

        assertThat(runOutput.getCreatedCollection(), is("helloWorld"));
    }

    @Test
    void shouldHandleBadValues() {
        RunContext runContext = runContextFactory.of(Map.of("variable", "John Doe"));

        CreateCollection task = CreateCollection.builder()
            .collectionName(Property.ofValue("helloWorld"))
            .dimension(Property.ofValue(-1))
            .build();

        assertThrows(
            RuntimeException.class,
            () -> task.run(runContext)
        );
    }
}
