// AI-assisted change: Adapter for global vocable search results with sorting, row actions and swipe removal.
package com.rubengees.vocables.adapter;

import android.content.Context;
import android.support.annotation.NonNull;
import android.support.v7.util.SortedList;
import android.support.v7.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import com.rubengees.vocables.R;
import com.rubengees.vocables.enumeration.SortMode;
import com.rubengees.vocables.pojo.Unit;
import com.rubengees.vocables.pojo.Vocable;
import com.rubengees.vocables.pojo.VocableSearchResult;

import java.util.Collection;

/**
 * Displays cross-unit search results. Each row keeps the owning unit available so edits,
 * moves, info dialogs and deletions always affect the correct vocabulary entry.
 */
public class VocableSearchAdapter extends RecyclerView.Adapter<VocableSearchAdapter.ViewHolder> {

    private final SortedList<VocableSearchResult> list;
    private final OnItemClickListener listener;
    private SortMode sortMode;

    public VocableSearchAdapter(@NonNull SortMode sortMode, @NonNull OnItemClickListener listener) {
        this.sortMode = sortMode;
        this.listener = listener;
        this.list = new SortedList<>(VocableSearchResult.class, new SortedList.Callback<VocableSearchResult>() {
            @Override
            public int compare(VocableSearchResult first, VocableSearchResult second) {
                return compareResults(first, second);
            }

            @Override
            public void onInserted(int position, int count) {
                notifyItemRangeInserted(position, count);
            }

            @Override
            public void onRemoved(int position, int count) {
                notifyItemRangeRemoved(position, count);
            }

            @Override
            public void onMoved(int fromPosition, int toPosition) {
                notifyItemMoved(fromPosition, toPosition);
            }

            @Override
            public void onChanged(int position, int count) {
                notifyItemRangeChanged(position, count);
            }

            @Override
            public boolean areContentsTheSame(VocableSearchResult oldItem, VocableSearchResult newItem) {
                return oldItem.getVocable().equals(newItem.getVocable())
                        && sameUnit(oldItem.getUnit(), newItem.getUnit());
            }

            @Override
            public boolean areItemsTheSame(VocableSearchResult item1, VocableSearchResult item2) {
                return idsEqual(item1.getVocable().getId(), item2.getVocable().getId());
            }
        });
    }

    /**
     * Replaces all visible results and applies the supplied sort order.
     */
    public void setResults(@NonNull Collection<VocableSearchResult> results, @NonNull SortMode sortMode) {
        this.sortMode = sortMode;
        list.beginBatchedUpdates();
        list.clear();
        list.addAll(results);
        list.endBatchedUpdates();
    }

    public VocableSearchResult get(int position) {
        return list.get(position);
    }

    public VocableSearchResult remove(int position) {
        return list.removeItemAt(position);
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.list_item_vocable_search_result, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        VocableSearchResult result = list.get(position);
        Vocable vocable = result.getVocable();
        Context context = holder.itemView.getContext();

        holder.firstMeaning.setText(vocable.getFirstMeaningList().toString());
        holder.secondMeaning.setText(vocable.getSecondMeaningList().toString());
        holder.unitTitle.setText(context.getString(R.string.vocable_search_result_unit,
                result.getUnit().getTitle()));
    }

    private int compareResults(VocableSearchResult first, VocableSearchResult second) {
        Vocable firstVocable = first.getVocable();
        Vocable secondVocable = second.getVocable();
        int result;

        switch (sortMode) {
            case TITLE:
                result = firstVocable.getFirstMeaningList().compareTo(secondVocable.getFirstMeaningList());
                if (result != 0) {
                    return result;
                }

                result = firstVocable.getSecondMeaningList().compareTo(secondVocable.getSecondMeaningList());
                if (result != 0) {
                    return result;
                }

                result = compareStrings(first.getUnit().getTitle(), second.getUnit().getTitle());
                if (result != 0) {
                    return result;
                }

                return compareIds(firstVocable.getId(), secondVocable.getId());
            case TIME:
                result = secondVocable.getLastModificationTime().compareTo(firstVocable.getLastModificationTime());
                if (result != 0) {
                    return result;
                }

                return compareIds(firstVocable.getId(), secondVocable.getId());
            default:
                return 0;
        }
    }

    private int compareStrings(String first, String second) {
        if (first == null) {
            return second == null ? 0 : -1;
        }

        return second == null ? 1 : first.compareToIgnoreCase(second);
    }

    private int compareIds(Integer first, Integer second) {
        if (first == null) {
            return second == null ? 0 : -1;
        }

        return second == null ? 1 : first.compareTo(second);
    }

    private boolean idsEqual(Integer first, Integer second) {
        return first != null && first.equals(second);
    }

    private boolean sameUnit(Unit first, Unit second) {
        return idsEqual(first.getId(), second.getId())
                && compareStrings(first.getTitle(), second.getTitle()) == 0;
    }

    public interface OnItemClickListener {
        void onItemClick(Unit unit, Vocable vocable, int position);

        void onInfoClick(Vocable vocable);
    }

    class ViewHolder extends RecyclerView.ViewHolder {

        TextView firstMeaning;
        TextView secondMeaning;
        TextView unitTitle;

        ViewHolder(View itemView) {
            super(itemView);

            firstMeaning = (TextView) itemView.findViewById(R.id.list_item_vocable_search_first_meaning);
            secondMeaning = (TextView) itemView.findViewById(R.id.list_item_vocable_search_second_meaning);
            unitTitle = (TextView) itemView.findViewById(R.id.list_item_vocable_search_unit);
            ImageButton info = (ImageButton) itemView.findViewById(R.id.list_item_vocable_search_info);

            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        VocableSearchResult result = list.get(position);
                        listener.onItemClick(result.getUnit(), result.getVocable(), position);
                    }
                }
            });

            info.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onInfoClick(list.get(position).getVocable());
                    }
                }
            });
        }
    }
}
