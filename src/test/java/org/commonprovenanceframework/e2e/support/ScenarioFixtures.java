package org.commonprovenanceframework.e2e.support;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.AssertionRegistry;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.validate.ExpectationBinder;
import org.commonprovenanceframework.e2e.assertion.validate.ExpectationBindingRule;
import org.commonprovenanceframework.e2e.assertion.validate.ProfileExpansionRule;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.organization.Organization;
import org.commonprovenanceframework.e2e.organization.OrganizationProperties;
import org.commonprovenanceframework.e2e.organization.OrganizationRegistry;
import org.commonprovenanceframework.e2e.profile.AssertionProfile;
import org.commonprovenanceframework.e2e.profile.AssertionProfileRegistry;
import org.commonprovenanceframework.e2e.scenario.chain.ProvenanceChainGraph;
import org.commonprovenanceframework.e2e.scenario.load.ScenarioParser;
import org.commonprovenanceframework.e2e.scenario.load.model.ParsedScenario;
import org.commonprovenanceframework.e2e.scenario.load.model.ScenarioLocation;
import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.commonprovenanceframework.e2e.scenario.validate.ScenarioConstraints;
import org.commonprovenanceframework.e2e.scenario.validate.ScenarioRule;
import org.commonprovenanceframework.e2e.scenario.validate.ScenarioValidator;
import org.commonprovenanceframework.e2e.scenario.validate.rules.ChainRule;
import org.commonprovenanceframework.e2e.scenario.validate.rules.ConstraintsRule;
import org.commonprovenanceframework.e2e.scenario.validate.rules.OrganizationAssignmentRule;
import org.commonprovenanceframework.e2e.scenario.validate.rules.SigningIdentityRule;
import org.commonprovenanceframework.e2e.scenario.validate.rules.UniqueIdentifiersRule;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.ClassPathResource;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public final class ScenarioFixtures {

    private static final ScenarioParser PARSER = new ScenarioParser();
    private static final ScenarioConstraints CONSTRAINTS = constraints();

    private ScenarioFixtures() {
    }

    public static ScenarioLocation fixtureLocation(String name) {
        return locationOf(name, String.format("validation/%s", name));
    }

    public static Scenario fixture(String name) {
        return PARSER.parse(fixtureLocation(name));
    }

    public static ScenarioLocation testScenarioLocation(String name) {
        return locationOf(name, String.format("test-scenarios/%s", name));
    }

    public static Scenario testScenario(String name) {
        return PARSER.parse(testScenarioLocation(name));
    }

    public static AssertionContext assertionContext(String testScenario, ComponentBinding... bindings) {
        Scenario scenario = testScenario(testScenario);
        return new AssertionContext(scenario, ProvenanceChainGraph.of(scenario.ingestion().components()),
                List.of(bindings));
    }

    public static ParsedScenario parsedTestScenario(String name, Map<String, Organization> organizations) {
        Scenario scenario = testScenario(name);
        return new ParsedScenario(testScenarioLocation(name), scenario, organizations,
                ProvenanceChainGraph.of(scenario.ingestion().components()), List.of());
    }

    public static ScenarioValidator structuralValidator() {
        return new ScenarioValidator(structuralRules());
    }

    public static ScenarioValidator validator(AssertionRegistry assertions, AssertionProfileRegistry profiles) {
        ExpectationBinder binder = expectationBinder(assertions);
        List<ScenarioRule> rules = new ArrayList<>(structuralRules());
        rules.add(new ExpectationBindingRule(binder));
        rules.add(new ProfileExpansionRule(profiles, binder));
        return new ScenarioValidator(rules);
    }

    public static ExpectationBinder expectationBinder(AssertionRegistry assertions) {
        return new ExpectationBinder(assertions, new ObjectMapper(), CONSTRAINTS);
    }

    public static AssertionRegistry assertionRegistry(Assertion<?>... assertions) {
        return new AssertionRegistry(providerOf(assertions));
    }

    public static AssertionProfileRegistry profileRegistry(AssertionProfile... profiles) {
        return new AssertionProfileRegistry(providerOf(profiles));
    }

    private static List<ScenarioRule> structuralRules() {
        return List.of(
                new ConstraintsRule(CONSTRAINTS),
                new UniqueIdentifiersRule(),
                new SigningIdentityRule(),
                new ChainRule(),
                new OrganizationAssignmentRule(organizationRegistry()));
    }

    public static OrganizationRegistry organizationRegistry() {
        return new OrganizationRegistry(new OrganizationProperties(Stream.of("org-a", "org-b", "org-c")
                .map(id -> new Organization(
                        id,
                        URI.create(String.format("http://cpf-store.cpf-%s:8080", id)),
                        URI.create(String.format("http://nro-service.cpf-%s:8020", id)),
                        List.of()))
                .toList()));
    }

    private static ScenarioLocation locationOf(String id, String root) {
        return new ScenarioLocation(id, root, new ClassPathResource(String.format("%s/scenario.yaml", root)));
    }

    private static ScenarioConstraints constraints() {
        LocalValidatorFactoryBean factory = new LocalValidatorFactoryBean();
        factory.afterPropertiesSet();
        return new ScenarioConstraints(factory);
    }

    @SafeVarargs
    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> providerOf(T... beans) {
        ObjectProvider<T> provider = mock(ObjectProvider.class);
        when(provider.stream()).thenReturn(Stream.of(beans));
        return provider;
    }
}
