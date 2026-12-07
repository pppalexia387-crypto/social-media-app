package com.alexia.socialmediaapp.repository.db;

import com.alexia.socialmediaapp.domain.Entity;
import com.alexia.socialmediaapp.repository.Repository;
import com.alexia.socialmediaapp.utils.paging.Page;
import com.alexia.socialmediaapp.utils.paging.Pageable;

/**
 * Extension of {@link Repository} that supports paginated retrieval of entities.
 *
 * @param <ID> the type of the entity identifier
 * @param <E>  the type of entity managed by this repository
 */
public interface PagingRepository<ID, E extends Entity<ID>> extends Repository<ID, E> {

    /**
     * Retrieves a single page of entities according to the given pagination parameters.
     *
     * @param pageable pagination parameters specifying the page number and page size;
     *                 must not be {@code null}
     * @return a {@link Page} containing the entities for the requested page and the
     *         total number of elements available
     * @throws IllegalArgumentException if {@code pageable} is {@code null}
     */
    Page<E> findAllOnPage(Pageable pageable);
}