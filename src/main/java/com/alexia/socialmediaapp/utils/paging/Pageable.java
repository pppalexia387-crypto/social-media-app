package com.alexia.socialmediaapp.utils.paging;

/**
 * Represents pagination information for querying a subset of data.
 * Encapsulates the requested page number and the maximum number of items per page.
 */
public class Pageable {
    private final int pageNumber;
    private final int pageSize;

    /**
     * Creates a new 0-indexed pagination request.
     *
     * @param pageNumber the 0-indexed page number (must be >= 0)
     * @param pageSize   the number of elements per page (must be > 0)
     * @throws IllegalArgumentException if {@code pageNumber < 0} or {@code pageSize <= 0}
     */
    public Pageable(int pageNumber, int pageSize) {
        if (pageNumber < 0 || pageSize <= 0) {
            throw new IllegalArgumentException("Page number must be >= 0 and page size must be > 0.");
        }
        this.pageNumber = pageNumber;
        this.pageSize = pageSize;
    }

    public int getPageNumber() {
        return pageNumber;
    }

    public int getPageSize() {
        return pageSize;
    }
}