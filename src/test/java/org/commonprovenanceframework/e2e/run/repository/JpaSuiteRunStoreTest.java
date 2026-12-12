package org.commonprovenanceframework.e2e.run.repository;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JpaSuiteRunStoreTest {

    private final SuiteRunRepository repository = mock(SuiteRunRepository.class);
    private final JpaSuiteRunStore store = new JpaSuiteRunStore(repository);

    @Test
    void findLatest_secondPage_requestsItSortedNewestFirst() {
        when(repository.findAll(any(Pageable.class))).thenReturn(Page.empty());

        store.findLatest(1, 2);

        verify(repository).findAll(PageRequest.of(1, 2, Sort.by(Sort.Direction.DESC, "triggeredAt")));
    }
}
