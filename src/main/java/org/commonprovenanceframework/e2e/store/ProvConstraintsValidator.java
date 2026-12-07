package org.commonprovenanceframework.e2e.store;

import org.openprovenance.prov.model.Document;
import org.openprovenance.prov.model.ProvFactory;
import org.openprovenance.prov.model.QualifiedName;
import org.openprovenance.prov.validation.Config;
import org.openprovenance.prov.validation.ObjectMaker;
import org.openprovenance.prov.validation.Unknown;
import org.openprovenance.prov.validation.Validate;
import org.openprovenance.prov.validation.VarQName;
import org.openprovenance.prov.validation.report.ValidationReport;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class ProvConstraintsValidator {

    private final ProvFactory provFactory = new org.openprovenance.prov.vanilla.ProvFactory();

    public List<String> violationsOf(Document document) {
        List<String> violations = new ArrayList<>();
        try {
            collect(new Validate(Config.newYesToAllConfig(provFactory, new Names())).validate(document), violations);
        } catch (Exception e) {
            violations.add(String.format("the document could not be validated: %s", e.getMessage()));
        }
        return violations;
    }

    private void collect(ValidationReport report, List<String> violations) {
        report.getCycle().forEach(cycle -> violations.add("a strict cycle among the events it describes"));
        report.getFailedMerge().forEach(merge -> violations.add(
                String.format("statements about '%s' that cannot be merged", merge.getKey())));
        report.getQualifiedNameMismatch().forEach(merge -> violations.add(
                String.format("mismatching qualified names for '%s'", merge.getKey())));
        if (report.getSpecializationReport() != null) {
            violations.add(String.format(
                    "%d invalid specialization(s)", report.getSpecializationReport().getSpecializationOf().size()));
        }
        report.getTypeOverlap().forEach(overlap -> violations.add(
                String.format("'%s' carrying the disjoint types %s", overlap.getKey(), overlap.getType())));
        if (report.getMalformedStatements() != null) {
            violations.add(String.format(
                    "%d malformed statement(s)", report.getMalformedStatements().getStatement().size()));
        }
        report.getValidationReport().forEach(nested -> collect(nested, violations));
    }

    private static class Names implements ObjectMaker {

        @Override
        public VarQName makeVarQName(String namespaceURI, String localPart, String prefix) {
            return new Variable(namespaceURI, localPart, prefix);
        }

        @Override
        public VarQName makeVarQName(QualifiedName name) {
            return new Variable(name.getNamespaceURI(), name.getLocalPart(), name.getPrefix());
        }

        @Override
        public Unknown makeUnknown(String namespaceURI, String prefix) {
            return new Placeholder(namespaceURI, prefix);
        }
    }

    private static class Variable extends org.openprovenance.prov.vanilla.QualifiedName implements VarQName {

        Variable(String namespaceURI, String localPart, String prefix) {
            super(namespaceURI, localPart, prefix);
        }
    }

    private static class Placeholder extends org.openprovenance.prov.vanilla.QualifiedName implements Unknown {

        Placeholder(String namespaceURI, String prefix) {
            super(namespaceURI, "UNKNOWN", prefix);
        }
    }
}
