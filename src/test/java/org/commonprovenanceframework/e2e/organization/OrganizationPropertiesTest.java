package org.commonprovenanceframework.e2e.organization;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.bind.PropertySourcesPlaceholdersResolver;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class OrganizationPropertiesTest {

    @Test
    void bind_shippedConfiguration_bindsTheOrganizationsInDeclarationOrder() throws IOException {
        Binder binder = binderOver(shippedSources());

        OrganizationProperties properties = binder.bind("e2e", OrganizationProperties.class).get();

        assertThat(properties.organizations())
                .extracting(Organization::id)
                .containsExactly("org-a", "org-b", "org-c");
        assertThat(properties.organizations().getFirst())
                .extracting(Organization::id, Organization::storeUrl, Organization::trustedPartyUrl)
                .containsExactly(
                        "org-a",
                        URI.create("http://cpf-store.cpf-org-a.svc.cluster.local:8080"),
                        URI.create("http://nro-service.cpf-org-a.svc.cluster.local:8020"));
    }

    @Test
    void validate_organizationWithoutAStore_isRejected() {
        URI noStore = null;
        OrganizationProperties properties = new OrganizationProperties(List.of(
                new Organization("org-a", noStore, URI.create("http://nro-service:8020"), List.of())));

        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();

            Set<ConstraintViolation<OrganizationProperties>> violations = validator.validate(properties);

            assertThat(violations)
                    .singleElement()
                    .satisfies(violation -> assertThat(violation.getPropertyPath())
                            .hasToString("organizations[0].storeUrl"));
        }
    }

    private static List<PropertySource<?>> shippedSources() throws IOException {
        return new YamlPropertySourceLoader().load("application", new ClassPathResource("application.yaml"));
    }

    private static Binder binderOver(List<PropertySource<?>> sources) {
        return new Binder(ConfigurationPropertySources.from(sources), new PropertySourcesPlaceholdersResolver(sources));
    }
}
