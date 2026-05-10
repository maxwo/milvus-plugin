package io.kestra.plugin.milvus;

import io.kestra.core.junit.annotations.ExecuteFlow;
import io.kestra.core.junit.annotations.KestraTest;
import io.kestra.core.models.executions.Execution;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;

/**
 * This test will start Kestra, load the flow located in `src/test/resources/flows/example.yaml`, and execute it.
 * The Kestra configuration file is in `src/test/resources/application.yml`, it configures the in-memory backend for tests.
 */
@KestraTest(startRunner = true) // This annotation starts an embedded Kestra for tests
class ExampleRunnerTest {
    @Test
    @ExecuteFlow("flows/milvus.yaml")
    void flow(Execution execution) {
        assertThat(execution.getTaskRunList(), hasSize(1));
        assertThat(((String)execution.getTaskRunList().get(0).getOutputs().get("createdCollection")), is("hello_world"));
    }
}
