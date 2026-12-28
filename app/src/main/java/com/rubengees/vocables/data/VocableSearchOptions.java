// AI-assisted change: Immutable option holder for the global vocable search.
package com.rubengees.vocables.data;

/**
 * Defines which fields a global vocable search should inspect.
 */
public class VocableSearchOptions {

    private final boolean searchFirstMeaning;
    private final boolean searchSecondMeaning;
    private final boolean searchHint;
    private final boolean searchUnitTitle;

    public VocableSearchOptions(boolean searchFirstMeaning, boolean searchSecondMeaning,
                                boolean searchHint, boolean searchUnitTitle) {
        this.searchFirstMeaning = searchFirstMeaning;
        this.searchSecondMeaning = searchSecondMeaning;
        this.searchHint = searchHint;
        this.searchUnitTitle = searchUnitTitle;
    }

    public boolean isSearchFirstMeaning() {
        return searchFirstMeaning;
    }

    public boolean isSearchSecondMeaning() {
        return searchSecondMeaning;
    }

    public boolean isSearchHint() {
        return searchHint;
    }

    public boolean isSearchUnitTitle() {
        return searchUnitTitle;
    }

    public boolean hasAnyField() {
        return searchFirstMeaning || searchSecondMeaning || searchHint || searchUnitTitle;
    }
}
