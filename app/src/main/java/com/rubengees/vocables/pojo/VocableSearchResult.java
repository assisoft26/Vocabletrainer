// AI-assisted change: Result model that keeps the owning unit next to a matched vocable.
package com.rubengees.vocables.pojo;

import android.support.annotation.NonNull;

/**
 * A single match of the global vocable search. The unit is required because result actions
 * such as editing, moving or deleting need the vocable's current owner.
 */
public class VocableSearchResult {

    private final Unit unit;
    private final Vocable vocable;

    public VocableSearchResult(@NonNull Unit unit, @NonNull Vocable vocable) {
        this.unit = unit;
        this.vocable = vocable;
    }

    @NonNull
    public Unit getUnit() {
        return unit;
    }

    @NonNull
    public Vocable getVocable() {
        return vocable;
    }
}
