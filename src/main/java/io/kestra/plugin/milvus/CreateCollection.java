package io.kestra.plugin.milvus;

import io.kestra.core.models.annotations.Plugin;
import io.kestra.core.models.property.Property;
import io.kestra.core.models.tasks.RunnableTask;
import io.kestra.core.runners.RunContext;
import io.milvus.v2.client.ConnectConfig;
import io.milvus.v2.client.MilvusClientV2;
import io.milvus.v2.common.DataType;
import io.milvus.v2.common.IndexParam;
import io.milvus.v2.exception.MilvusClientException;
import io.milvus.v2.service.collection.request.AddFieldReq;
import io.milvus.v2.service.collection.request.CreateCollectionReq;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.ArrayList;
import java.util.List;

@SuperBuilder(toBuilder = true)
@Getter
@NoArgsConstructor
@Schema(
    title = "Create a milvus collection",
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
                    type: io.kestra.plugin.milvus.CreateCollection
                    collectionName: hello_world
                """
        )
    }
)
public class CreateCollection extends AbstractMilvusTask implements RunnableTask<CreateCollection.CreateCollectionOutput> {

    @NotNull
    @Schema(
        title = "Collection Name",
        description = "The collection name to create"
    )
    private Property<String> collectionName;

    @NotNull
    // @Min(2)
    // @Max(32768)
    @Schema(
        title = "Collection Dimension",
        description = "Vector dimension of the collection"
    )
    @Builder.Default
    private Property<Integer> dimension = Property.ofValue(512);

    // See for a better way to create schema
    @NotNull
    @Schema(
        title = "Collection Primary Key",
        description = "Entity primary key of the collection"
    )
    private Property<String> primaryKey;

    @NotNull
    @Schema(
        title = "Collection fields",
        description = "Entity fields of the collection"
    )
    private Property<List<String>> fields;

    @NotNull
    @Schema(
        title = "Collection vectors",
        description = "Indexed vectors of the collection"
    )
    private Property<List<String>> vectors;

    @Override
    public CreateCollectionOutput run(RunContext runContext) throws Exception {

        String collectionName = runContext.render(this.collectionName).as(String.class).orElseThrow();
        Integer dimension = runContext.render(this.dimension).as(Integer.class).orElseThrow();
        String clusterEndpoint = runContext.render(this.clusterEndpoint).as(String.class).orElseThrow();
        String token = runContext.render(this.token).as(String.class).orElseThrow();

        String primaryKey = runContext.render(this.primaryKey).as(String.class).orElseThrow();
        List<String> vectors = runContext.render(this.vectors).asList(String.class);
        List<String> fields = runContext.render(this.fields).asList(String.class);

        // See if there is any way to avoid reconnecting on each execution
        // Should have some way to cache & leverage keep-alive as the connection seems to be via HTTP
        ConnectConfig connectConfig = ConnectConfig.builder()
            .uri(clusterEndpoint)
            .token(token)
            .build();

        MilvusClientV2 client = new MilvusClientV2(connectConfig);

        CreateCollectionReq.CollectionSchema schema = MilvusClientV2.CreateSchema();

        List<IndexParam> indexParams = new ArrayList<>();

        schema.addField(AddFieldReq.builder()
            .fieldName(primaryKey)
            .dataType(DataType.Int64)
            .isPrimaryKey(true)
            .autoID(true)
            .build());

        IndexParam indexForPrimaryKey = IndexParam.builder()
            .fieldName(primaryKey)
            .indexType(IndexParam.IndexType.AUTOINDEX)
            .build();
        indexParams.add(indexForPrimaryKey);

        for (String vector : vectors) {
            schema.addField(AddFieldReq.builder()
                .fieldName(vector)
                .dataType(DataType.FloatVector)
                .dimension(dimension)
                .build());

            // make vectors indexed by default
            IndexParam indexParamForVectorField = IndexParam.builder()
                .fieldName(vector)
                .indexType(IndexParam.IndexType.AUTOINDEX)
                .metricType(IndexParam.MetricType.COSINE)
                .build();

            indexParams.add(indexParamForVectorField);
        }

        for (String field : fields) {
            // Assuming all varchar. See how to use a proper name->type
            schema.addField(AddFieldReq.builder()
                .fieldName(field)
                .dataType(DataType.VarChar)
                .isPrimaryKey(Boolean.FALSE)
                .autoID(Boolean.FALSE)
                .description(field)
                .build());
        }


        try {
            client.createCollection(CreateCollectionReq.builder()
                .collectionName(collectionName)
                .collectionSchema(schema)
                .indexParams(indexParams)
                .dimension(dimension)
                .build());

            // VoidOutput as in some of the `core` plugins?
            return CreateCollectionOutput.builder()
                .createdCollection(collectionName)
                .build();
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
    public static class CreateCollectionOutput implements io.kestra.core.models.tasks.Output {
        @Schema(
            title = "Created collection",
            description = "The created collection"
        )
        private final String createdCollection;
    }
}
