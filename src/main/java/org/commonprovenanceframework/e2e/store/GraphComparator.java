package org.commonprovenanceframework.e2e.store;

import org.commonprovenanceframework.e2e.store.model.GraphComparison;
import lombok.RequiredArgsConstructor;
import org.openprovenance.prov.interop.InteropFramework;
import org.openprovenance.prov.model.Bundle;
import org.openprovenance.prov.model.Document;
import org.openprovenance.prov.model.Namespace;
import org.openprovenance.prov.model.ProvFactory;
import org.openprovenance.prov.model.QualifiedName;
import org.openprovenance.prov.model.Statement;
import org.openprovenance.prov.model.interop.Formats;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class GraphComparator {

    private final CpmDocumentMapper mapper;
    private final ProvFactory provFactory = new org.openprovenance.prov.vanilla.ProvFactory();
    private final InteropFramework interop = new InteropFramework();

    public GraphComparison compare(String bundleId, byte[] submitted, byte[] served) {
        if (Arrays.equals(submitted, served)) {
            return new GraphComparison(true, List.of(), List.of());
        }
        Map<BundledStatement, Namespace> submittedStatements = statementsOf(mapper.parse(bundleId, submitted));
        Map<BundledStatement, Namespace> servedStatements = statementsOf(mapper.parse(bundleId, served));
        return new GraphComparison(false,
                onlyIn(submittedStatements, servedStatements), onlyIn(servedStatements, submittedStatements));
    }

    private Map<BundledStatement, Namespace> statementsOf(Document document) {
        Map<BundledStatement, Namespace> statements = new HashMap<>();
        document.getStatementOrBundle().forEach(item -> {
            if (item instanceof Bundle bundle) {
                Namespace namespace = namespaceOf(document.getNamespace(), bundle.getNamespace());
                bundle.getStatement().forEach(statement ->
                        statements.put(new BundledStatement(bundle.getId(), statement), namespace));
            } else {
                statements.put(new BundledStatement(null, (Statement) item), namespaceOf(document.getNamespace()));
            }
        });
        return statements;
    }

    private Namespace namespaceOf(Namespace... declared) {
        Namespace namespace = new Namespace();
        namespace.addKnownNamespaces();
        for (Namespace part : declared) {
            namespace.extendWith(part);
        }
        return namespace;
    }

    private List<String> onlyIn(Map<BundledStatement, Namespace> these, Map<BundledStatement, Namespace> those) {
        return these.entrySet().stream()
                .filter(entry -> !those.containsKey(entry.getKey()))
                .map(entry -> textOf(entry.getKey(), entry.getValue()))
                .sorted()
                .distinct()
                .toList();
    }

    private String textOf(BundledStatement bundled, Namespace namespace) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        interop.writeDocument(out, provFactory.newDocument(namespace, List.of(bundled.statement()), List.of()),
                Formats.ProvFormat.PROVN);
        String statement = out.toString(StandardCharsets.UTF_8).lines()
                .filter(line -> !line.isBlank() && !line.equals("document") && !line.equals("endDocument"))
                .filter(line -> !line.startsWith("prefix ") && !line.startsWith("default "))
                .collect(Collectors.joining(" "));
        return bundled.bundle() == null ? statement : String.format("%s in %s", statement, bundled.bundle().getUri());
    }

    private record BundledStatement(QualifiedName bundle, Statement statement) {
    }
}
