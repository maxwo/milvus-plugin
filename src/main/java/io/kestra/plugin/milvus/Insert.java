package io.kestra.plugin.milvus;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.kestra.core.models.annotations.Plugin;
import io.kestra.core.models.property.Property;
import io.kestra.core.models.tasks.RunnableTask;
import io.kestra.core.runners.RunContext;
import io.milvus.v2.client.ConnectConfig;
import io.milvus.v2.client.MilvusClientV2;
import io.milvus.v2.exception.MilvusClientException;
import io.milvus.v2.service.vector.request.InsertReq;
import io.milvus.v2.service.vector.response.InsertResp;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.List;

@SuperBuilder(toBuilder = true)
@Getter
@NoArgsConstructor
@Schema(
    title = "Insert an entity into a collection",
    description = """
        Renders `key`, `value`, and `namespace` (defaults to the Flow namespace), then writes to the namespace KV store.

        Map values are deep merged (nested object keys are preserved); keyed entries like `[{key: ..., value: ...}]` update JSON fields (dotted paths allowed) while `[{value: ...}]` replaces the entire value. Set `errorOnMissing` to `true` to fail when the key is absent, otherwise a new key-value pair is created.
        """
)
@Plugin(
    examples = {
        @io.kestra.core.models.annotations.Example(
            title = "Replace a string value",
            full = true,
            code = """
                id: create_milvus_collection
                namespace: company.team

                tasks:
                  - id: create_collection
                    type: io.kestra.plugin.milvus.Insert
                    collectionName: hello_world
                """
        )
    }
)
public class Insert extends AbstractMilvusTask implements RunnableTask<Insert.InsertOutput> {

    @NotNull
    @Schema(
        title = "Entity",
        description = "The entity to insert"
    )
    private Property<Object> entity;

    @Override
    public InsertOutput run(RunContext runContext) throws Exception {

        String collectionName = runContext.render(this.collectionName).as(String.class).orElseThrow();
        String clusterEndpoint = runContext.render(this.clusterEndpoint).as(String.class).orElseThrow();
        String token = runContext.render(this.token).as(String.class).orElseThrow();
        Object entity = runContext.render(this.entity).as(Object.class).orElseThrow();


        // See if there is any way to avoid reconnecting on each execution
        // Should have some way to cache & leverage keep-alive as the connection seems to be via HTTP
        ConnectConfig connectConfig = ConnectConfig.builder()
            .uri(clusterEndpoint)
            .token(token)
            .build();

        MilvusClientV2 client = new MilvusClientV2(connectConfig);

        try {
            Gson gson = new Gson();

            JsonElement element = gson.toJsonTree(entity);
            JsonObject jsonObject = (JsonObject) element;

            InsertReq insertReq = InsertReq.builder()
                .collectionName(collectionName)
                .data(List.of(jsonObject))
                .build();

            InsertResp insertResp = client.insert(insertReq);

            return new InsertOutput();
        } catch (MilvusClientException exception) {
            // Find/Create a more fittable exception
            throw new RuntimeException("error while creating collection", exception);
        } finally {
            client.close();
        }
    }

    /**
     * Input or Output can be nested as you need
     */
    @Builder
    @Getter
    public static class InsertOutput implements io.kestra.core.models.tasks.Output {

    }
}
