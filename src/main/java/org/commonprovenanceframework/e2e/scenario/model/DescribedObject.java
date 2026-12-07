package org.commonprovenanceframework.e2e.scenario.model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/**
 * A physical or digital object that the provenance chain follows. It is recorded in the domain-specific part
 * of the component that documents it.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "mode")
@JsonSubTypes({
        @JsonSubTypes.Type(value = DescribedObject.Generated.class, name = "generated"),
        @JsonSubTypes.Type(value = DescribedObject.FileBacked.class, name = "file")
})
public sealed interface DescribedObject {

    /**
     * @return the type of the described object, such as {@code Patient} or {@code WholeSlideImage}
     */
    String type();

    /**
     * Described objects that the generator creates.
     *
     * @param type  the described object type
     * @param count how many objects of that type to document
     */
    record Generated(@NotBlank String type, @Positive int count) implements DescribedObject {
    }

    /**
     * A described object stored as a file in the scenario folder.
     *
     * @param type the described object type
     * @param path the file, relative to the scenario folder
     */
    record FileBacked(@NotBlank String type, @NotBlank String path) implements DescribedObject {
    }
}
