package org.commonprovenanceframework.e2e.scenario.chain;

import org.commonprovenanceframework.e2e.scenario.model.ComponentSpec;
import org.commonprovenanceframework.e2e.scenario.model.DescribedObject;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ProvenanceChainGraph(
        List<String> order,
        Map<String, List<String>> precursors,
        Map<String, List<String>> successors,
        Map<String, Integer> versions,
        Map<String, Integer> describedObjects,
        Map<String, Integer> forwardConnectors
) {

    public static ProvenanceChainGraph of(List<ComponentSpec> components) {
        Map<String, List<String>> precursors = new LinkedHashMap<>();
        Map<String, List<String>> successors = new LinkedHashMap<>();
        for (ComponentSpec component : components) {
            precursors.put(component.id(), List.of());
            successors.put(component.id(), new ArrayList<>());
        }

        for (ComponentSpec component : components) {
            List<String> declared = component.finalization().precursors();
            precursors.put(component.id(), declared == null ? List.of() : List.copyOf(declared));
            for (String precursor : precursors.get(component.id())) {
                successors.get(precursor).add(component.id());
            }
        }

        Map<String, Integer> describedObjects = new LinkedHashMap<>();
        for (ComponentSpec component : components) {
            int count = 0;
            List<DescribedObject> described = component.describedObjects();
            for (DescribedObject object : described == null ? List.<DescribedObject>of() : described) {
                count += switch (object) {
                    case DescribedObject.Generated generated -> generated.count();
                    case DescribedObject.FileBacked _ -> 0;
                };
            }
            describedObjects.put(component.id(), count);
        }

        Map<String, Integer> versions = new LinkedHashMap<>();
        for (ComponentSpec component : components) {
            versions.put(component.id(),
                    1 + successors.get(component.id()).size() + describedObjects.get(component.id()));
        }

        Map<String, Integer> forwardConnectors = new LinkedHashMap<>();
        for (ComponentSpec component : components) {
            Integer declared = component.finalization().forwardConnectors();
            forwardConnectors.put(component.id(),
                    declared == null ? Math.max(1, successors.get(component.id()).size()) : declared);
        }

        return new ProvenanceChainGraph(
                topologicalOrder(components, precursors, successors), precursors, successors,
                versions, describedObjects, Collections.unmodifiableMap(forwardConnectors));
    }

    public int forwardConnectorsOf(String component) {
        return forwardConnectors.get(component);
    }

    public int versionsOf(String component) {
        return versions.get(component);
    }

    public int describedObjectsOf(String component) {
        return describedObjects.get(component);
    }

    public List<String> precursorsOf(String component) {
        return precursors.get(component);
    }

    public List<String> successorsOf(String component) {
        return successors.get(component);
    }

    private static List<String> topologicalOrder(
            List<ComponentSpec> components,
            Map<String, List<String>> precursors,
            Map<String, List<String>> successors
    ) {
        Map<String, Integer> remaining = new LinkedHashMap<>();
        Deque<String> ready = new ArrayDeque<>();
        for (ComponentSpec component : components) {
            int count = precursors.get(component.id()).size();
            remaining.put(component.id(), count);
            if (count == 0) {
                ready.add(component.id());
            }
        }

        List<String> order = new ArrayList<>();
        while (!ready.isEmpty()) {
            String current = ready.removeFirst();
            order.add(current);
            for (String successor : successors.get(current)) {
                if (remaining.merge(successor, -1, Integer::sum) == 0) {
                    ready.add(successor);
                }
            }
        }

        if (order.size() != components.size()) {
            throw new IllegalStateException("Provenance chain is cyclic; only acyclic chains can be ingested.");
        }
        return order;
    }
}
