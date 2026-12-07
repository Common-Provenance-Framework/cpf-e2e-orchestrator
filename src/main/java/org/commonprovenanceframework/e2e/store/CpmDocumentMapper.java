package org.commonprovenanceframework.e2e.store;

import org.commonprovenanceframework.cpm.constants.CpmAttribute;
import org.commonprovenanceframework.cpm.constants.CpmType;
import org.commonprovenanceframework.cpm.divided.ordered.CpmOrderedFactory;
import org.commonprovenanceframework.cpm.model.CpmDocument;
import org.commonprovenanceframework.cpm.model.CpmUtilities;
import org.commonprovenanceframework.cpm.model.IEdge;
import org.commonprovenanceframework.cpm.model.INode;
import org.commonprovenanceframework.cpm.vanilla.CpmProvFactory;
import org.commonprovenanceframework.e2e.common.Failures;
import org.commonprovenanceframework.e2e.store.model.ConnectorAttribute;
import org.commonprovenanceframework.e2e.store.model.EdgeKind;
import org.commonprovenanceframework.e2e.store.model.NodeKind;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredConnector;
import org.commonprovenanceframework.e2e.store.model.StoredEdge;
import org.commonprovenanceframework.e2e.store.model.StoredMetaComponent;
import org.commonprovenanceframework.e2e.store.model.StoredNode;
import lombok.RequiredArgsConstructor;
import org.openprovenance.prov.interop.InteropFramework;
import org.openprovenance.prov.model.Bundle;
import org.openprovenance.prov.model.Document;
import org.openprovenance.prov.model.Element;
import org.openprovenance.prov.model.LangString;
import org.openprovenance.prov.model.Other;
import org.openprovenance.prov.model.ProvFactory;
import org.openprovenance.prov.model.QualifiedName;
import org.openprovenance.prov.model.SpecializationOf;
import org.openprovenance.prov.model.Statement;
import org.openprovenance.prov.model.StatementOrBundle;
import org.openprovenance.prov.model.StatementOrBundle.Kind;
import org.openprovenance.prov.model.Type;
import org.openprovenance.prov.model.Used;
import org.openprovenance.prov.model.WasAssociatedWith;
import org.openprovenance.prov.model.WasDerivedFrom;
import org.openprovenance.prov.model.WasGeneratedBy;
import org.openprovenance.prov.model.interop.Formats;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
public class CpmDocumentMapper {

    private static final Map<ConnectorAttribute, CpmAttribute> ATTRIBUTES = Map.of(
            ConnectorAttribute.REFERENCED_BUNDLE_ID, CpmAttribute.REFERENCED_BUNDLE_ID,
            ConnectorAttribute.REFERENCED_META_BUNDLE_ID, CpmAttribute.REFERENCED_META_BUNDLE_ID,
            ConnectorAttribute.REFERENCED_BUNDLE_SPEC_VERSION, CpmAttribute.REFERENCED_BUNDLE_SPECV,
            ConnectorAttribute.REFERENCED_META_BUNDLE_SPEC_VERSION, CpmAttribute.REFERENCED_META_BUNDLE_SPECV,
            ConnectorAttribute.REFERENCED_BUNDLE_HASH_VALUE, CpmAttribute.REFERENCED_BUNDLE_HASH_VALUE,
            ConnectorAttribute.HASH_ALGORITHM, CpmAttribute.HASH_ALG,
            ConnectorAttribute.PROVENANCE_SERVICE_URI, CpmAttribute.PROVENANCE_SERVICE_URI);

    private final ProvConstraintsValidator validator;
    private final ProvFactory provFactory = new org.openprovenance.prov.vanilla.ProvFactory();
    private final InteropFramework interop = new InteropFramework();

    public Document decode(String bundleId, String encodedGraph) {
        return parse(bundleId, bytesOf(bundleId, encodedGraph));
    }

    public byte[] bytesOf(String bundleId, String encodedGraph) {
        try {
            return Base64.getDecoder().decode(encodedGraph);
        } catch (IllegalArgumentException e) {
            throw new UnreadableComponentException(bundleId, Failures.rootMessageOf(e), e);
        }
    }

    public Document parse(String bundleId, byte[] graph) {
        try (ByteArrayInputStream stream = new ByteArrayInputStream(graph)) {
            Document document = interop.readDocument(stream, Formats.ProvFormat.JSON);
            if (document == null) {
                throw new UnreadableComponentException(bundleId, "the provenance graph could not be parsed", null);
            }
            return document;
        } catch (IOException e) {
            throw new UnreadableComponentException(bundleId, e.getMessage(), e);
        } catch (RuntimeException e) {
            throw new UnreadableComponentException(bundleId, Failures.rootMessageOf(e), e);
        }
    }

    public StoredComponent componentOf(String bundleId, Document parsed) {
        CpmDocument document;
        try {
            document = new CpmDocument(parsed, provFactory, new CpmProvFactory(provFactory), new CpmOrderedFactory());
        } catch (RuntimeException e) {
            throw new UnreadableComponentException(bundleId, Failures.rootMessageOf(e), e);
        }
        return new StoredComponent(
                document.getBundleId() == null ? null : document.getBundleId().getLocalPart(),
                document.getBundleId() == null ? null : document.getBundleId().getUri(),
                nodesOf(document),
                edgesOf(document.getEdges()),
                mainActivitiesOf(document),
                connectorsOf(document.getBackwardConnectors()),
                connectorsOf(document.getForwardConnectors()),
                connectorsOf(document.getSpecForwardConnectors()));
    }

    public StoredMetaComponent metaComponentOf(Document document) {
        Map<String, Set<String>> types = new LinkedHashMap<>();
        List<StoredEdge> edges = new ArrayList<>();
        Set<String> values = new LinkedHashSet<>();
        List<Statement> statements = document.getStatementOrBundle().stream()
                .flatMap(item -> item instanceof Bundle bundle ? bundle.getStatement().stream() : Stream.of((Statement) item))
                .toList();
        for (Statement statement : statements) {
            switch (statement) {
                case Element element -> {
                    types.computeIfAbsent(element.getId().getUri(), key -> new LinkedHashSet<>())
                            .addAll(element.getType().stream()
                                    .map(Type::getValue)
                                    .filter(QualifiedName.class::isInstance)
                                    .map(value -> ((QualifiedName) value).getUri())
                                    .toList());
                    element.getOther().stream()
                            .map(Other::getValue)
                            .filter(Objects::nonNull)
                            .map(this::textOf)
                            .forEach(values::add);
                }
                case SpecializationOf specialization -> edges.add(new StoredEdge(
                        EdgeKind.SPECIALIZATION_OF,
                        specialization.getSpecificEntity().getUri(),
                        specialization.getGeneralEntity().getUri()));
                case WasDerivedFrom derivation when isRevision(derivation) -> edges.add(new StoredEdge(
                        EdgeKind.WAS_REVISION_OF,
                        derivation.getGeneratedEntity().getUri(),
                        derivation.getUsedEntity().getUri()));
                case WasDerivedFrom derivation -> edges.add(new StoredEdge(
                        EdgeKind.WAS_DERIVED_FROM,
                        derivation.getGeneratedEntity().getUri(),
                        derivation.getUsedEntity().getUri()));
                case WasGeneratedBy generation when generation.getActivity() != null -> edges.add(new StoredEdge(
                        EdgeKind.WAS_GENERATED_BY,
                        generation.getEntity().getUri(),
                        generation.getActivity().getUri()));
                case Used usage when usage.getEntity() != null -> edges.add(new StoredEdge(
                        EdgeKind.USED,
                        usage.getActivity().getUri(),
                        usage.getEntity().getUri()));
                case WasAssociatedWith association when association.getAgent() != null -> edges.add(new StoredEdge(
                        EdgeKind.WAS_ASSOCIATED_WITH,
                        association.getActivity().getUri(),
                        association.getAgent().getUri()));
                default -> {
                }
            }
        }
        return new StoredMetaComponent(singleBundleUriOf(document), types, edges, values,
                validator.violationsOf(document));
    }

    private String singleBundleUriOf(Document document) {
        List<StatementOrBundle> items = document.getStatementOrBundle();
        return items.size() == 1 && items.getFirst() instanceof Bundle bundle ? bundle.getId().getUri() : null;
    }

    private boolean isRevision(WasDerivedFrom derivation) {
        String revision = provFactory.getName().PROV_REVISION.getUri();
        return derivation.getType().stream()
                .map(Type::getValue)
                .anyMatch(value -> value instanceof QualifiedName name && name.getUri().equals(revision));
    }

    private List<StoredNode> nodesOf(CpmDocument document) {
        Map<String, Set<NodeKind>> kinds = new LinkedHashMap<>();
        Map<String, Set<String>> types = new LinkedHashMap<>();
        Map<String, Map<String, Set<String>>> attributes = new LinkedHashMap<>();
        for (INode node : document.getNodes()) {
            if (node.getId() == null) {
                continue;
            }
            String id = node.getId().getLocalPart();
            kinds.computeIfAbsent(id, key -> new LinkedHashSet<>()).add(nodeKindOf(node.getKind()));
            types.computeIfAbsent(id, key -> new LinkedHashSet<>()).addAll(cpmTypesOf(node));
            cpmAttributesOf(node).forEach((name, values) -> attributes
                    .computeIfAbsent(id, key -> new LinkedHashMap<>())
                    .computeIfAbsent(name, key -> new LinkedHashSet<>())
                    .addAll(values));
        }
        return types.entrySet().stream()
                .map(entry -> new StoredNode(
                        entry.getKey(),
                        kinds.get(entry.getKey()),
                        Set.copyOf(entry.getValue()),
                        Map.copyOf(attributes.getOrDefault(entry.getKey(), Map.of()))))
                .toList();
    }

    private Map<String, Set<String>> cpmAttributesOf(INode node) {
        return node.getElements().stream()
                .flatMap(element -> element.getOther().stream())
                .filter(other -> other.getElementName() != null && other.getValue() != null)
                .filter(other -> CpmUtilities.belongsToCpmNs(other.getElementName()))
                .collect(Collectors.groupingBy(
                        other -> other.getElementName().getLocalPart(),
                        LinkedHashMap::new,
                        Collectors.mapping(other -> textOf(other.getValue()), Collectors.toCollection(LinkedHashSet::new))));
    }

    private Set<String> cpmTypesOf(INode node) {
        return node.getElements().stream()
                .flatMap(element -> element.getType().stream())
                .map(Type::getValue)
                .filter(QualifiedName.class::isInstance)
                .map(QualifiedName.class::cast)
                .filter(CpmUtilities::belongsToCpmNs)
                .map(QualifiedName::getLocalPart)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private List<StoredEdge> edgesOf(List<IEdge> edges) {
        return edges.stream()
                .filter(edge -> edge.getEffect() != null && edge.getCause() != null)
                .filter(edge -> edge.getEffect().getId() != null && edge.getCause().getId() != null)
                .map(edge -> new StoredEdge(
                        kindOf(edge.getKind()),
                        edge.getEffect().getId().getLocalPart(),
                        edge.getCause().getId().getLocalPart()))
                .toList();
    }

    private EdgeKind kindOf(Kind kind) {
        return switch (kind) {
            case PROV_USAGE -> EdgeKind.USED;
            case PROV_GENERATION -> EdgeKind.WAS_GENERATED_BY;
            case PROV_DERIVATION -> EdgeKind.WAS_DERIVED_FROM;
            case PROV_SPECIALIZATION -> EdgeKind.SPECIALIZATION_OF;
            case PROV_ATTRIBUTION -> EdgeKind.WAS_ATTRIBUTED_TO;
            case PROV_ASSOCIATION -> EdgeKind.WAS_ASSOCIATED_WITH;
            case PROV_ALTERNATE -> EdgeKind.ALTERNATE_OF;
            default -> EdgeKind.OTHER;
        };
    }

    private NodeKind nodeKindOf(Kind kind) {
        return switch (kind) {
            case PROV_ENTITY -> NodeKind.ENTITY;
            case PROV_ACTIVITY -> NodeKind.ACTIVITY;
            case PROV_AGENT -> NodeKind.AGENT;
            default -> throw new IllegalStateException(String.format("A node of kind %s is not a PROV element.", kind));
        };
    }

    private List<StoredConnector> mainActivitiesOf(CpmDocument document) {
        return document.getTraversalInformationPart().stream()
                .filter(node -> CpmUtilities.hasCpmType(node, CpmType.MAIN_ACTIVITY))
                .map(this::connectorOf)
                .toList();
    }

    private List<StoredConnector> connectorsOf(List<INode> nodes) {
        return nodes.stream().map(this::connectorOf).toList();
    }

    private StoredConnector connectorOf(INode node) {
        Map<ConnectorAttribute, String> attributes = new EnumMap<>(ConnectorAttribute.class);
        Map<ConnectorAttribute, String> references = new EnumMap<>(ConnectorAttribute.class);
        Element element = node.getAnyElement();
        ATTRIBUTES.forEach((attribute, cpmAttribute) -> {
            Object value = CpmUtilities.getCpmAttributeValue(element, cpmAttribute);
            if (value != null) {
                attributes.put(attribute, textOf(value));
            }
            if (value instanceof QualifiedName name) {
                references.put(attribute, name.getUri());
            }
        });
        return new StoredConnector(node.getId().getLocalPart(), attributes, references);
    }

    private String textOf(Object value) {
        return switch (value) {
            case LangString text -> text.getValue();
            case QualifiedName name -> name.getLocalPart();
            default -> value.toString();
        };
    }
}
