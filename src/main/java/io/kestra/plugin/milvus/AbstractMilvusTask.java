package io.kestra.plugin.milvus;

import io.kestra.core.models.property.Property;
import io.kestra.core.models.tasks.Task;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import lombok.experimental.SuperBuilder;

@SuperBuilder
@Getter
@NoArgsConstructor
public class AbstractMilvusTask extends Task {

    @NotNull
    @Schema(
        title = "Cluster endpoint",
        description = "The collection name to create"
    )
    @Builder.Default
    protected Property<String> clusterEndpoint = Property.ofValue("http://localhost:19530");

    @NotNull
    @Schema(
        title = "Cluster authentication token",
        description = "The collection name to create"
    )
    @Builder.Default
    // See if there is another ways to handle credentials additionally to "{{ secret('POSTGRES_USERNAME') }}"
    // as stated in the documentation
    protected Property<String> token = Property.ofValue("root:Milvus");

    @NotNull
    @Schema(
        title = "Collection Name",
        description = "The collection name to create"
    )
    @Builder.Default
    protected Property<String> collectionName = Property.ofValue("defaultCollection");

}
