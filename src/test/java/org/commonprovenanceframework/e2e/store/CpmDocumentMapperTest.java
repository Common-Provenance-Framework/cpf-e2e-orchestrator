package org.commonprovenanceframework.e2e.store;

import org.commonprovenanceframework.e2e.store.model.StoredMetaComponent;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CpmDocumentMapperTest {

    private static final String TWO_VERSIONS_ONE_REVISING_THE_OTHER = """
            {"prefix": {"meta": "http://store/meta/", "store": "http://store/ns/"},
             "bundle": {"meta:solo-head_meta": {
               "prefix": {"meta": "http://store/meta/", "store": "http://store/ns/"},
               "entity": {
                 "meta:solo-head": {},
                 "store:solo-head-v1": {"prov:type": {"$": "prov:Bundle", "type": "prov:QUALIFIED_NAME"}},
                 "store:solo-head-v2": {"prov:type": {"$": "prov:Bundle", "type": "prov:QUALIFIED_NAME"}}},
               "specializationOf": {
                 "_:s1": {"prov:specificEntity": "store:solo-head-v1", "prov:generalEntity": "meta:solo-head"},
                 "_:s2": {"prov:specificEntity": "store:solo-head-v2", "prov:generalEntity": "meta:solo-head"}},
               "wasDerivedFrom": {
                 "_:d1": {"prov:generatedEntity": "store:solo-head-v2", "prov:usedEntity": "store:solo-head-v1",
                          "prov:type": {"$": "prov:Revision", "type": "prov:QUALIFIED_NAME"}}}}}}
            """;

    private final CpmDocumentMapper mapper = new CpmDocumentMapper(new ProvConstraintsValidator());

    @Test
    void metaComponentOf_twoVersionsOneRevisingTheOther_findsTheLatest() {
        byte[] graph = TWO_VERSIONS_ONE_REVISING_THE_OTHER.getBytes(StandardCharsets.UTF_8);

        StoredMetaComponent meta = mapper.metaComponentOf(mapper.parse("solo-head_meta", graph));

        assertThat(meta.bundleUri()).isEqualTo("http://store/meta/solo-head_meta");
        assertThat(meta.latestVersionOf("http://store/ns/solo-head-v1")).contains("http://store/ns/solo-head-v2");
    }

    @Test
    void decode_textThatIsNotBase64_throwsUnreadableComponent() {
        assertThatThrownBy(() -> mapper.decode("solo-head-1a2b", "not base64!"))
                .isInstanceOf(UnreadableComponentException.class);
    }
}
