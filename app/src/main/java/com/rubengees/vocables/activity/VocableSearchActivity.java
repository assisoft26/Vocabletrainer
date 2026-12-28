// AI-assisted change: Standalone global vocable search screen with selectable search fields and full result actions.
package com.rubengees.vocables.activity;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.support.design.widget.Snackbar;
import android.support.v7.app.ActionBar;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.support.v7.widget.helper.ItemTouchHelper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.TextView;

import com.rubengees.vocables.R;
import com.rubengees.vocables.adapter.VocableSearchAdapter;
import com.rubengees.vocables.core.Core;
import com.rubengees.vocables.data.UndoManager;
import com.rubengees.vocables.data.VocableManager;
import com.rubengees.vocables.data.VocableSearchOptions;
import com.rubengees.vocables.dialog.InfoDialog;
import com.rubengees.vocables.dialog.SortDialog;
import com.rubengees.vocables.dialog.VocableDialog;
import com.rubengees.vocables.enumeration.SortMode;
import com.rubengees.vocables.pojo.Unit;
import com.rubengees.vocables.pojo.Vocable;
import com.rubengees.vocables.pojo.VocableSearchResult;
import com.rubengees.vocables.utils.SnackbarManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Searches all vocables of all units. Existing list screens and their filters stay untouched;
 * this activity reuses the normal dialogs and managers for editing, moving and deleting results.
 */
public class VocableSearchActivity extends ExtendedToolbarActivity
        implements VocableSearchAdapter.OnItemClickListener, VocableDialog.VocableDialogCallback,
        SortDialog.SortDialogCallback {

    private static final String DIALOG_VOCABLE = "vocable_search_vocable_dialog";
    private static final String DIALOG_SORT = "vocable_search_sort_dialog";

    private static final String STATE_QUERY = "vocable_search_query";
    private static final String STATE_FIRST_MEANING = "vocable_search_first_meaning";
    private static final String STATE_SECOND_MEANING = "vocable_search_second_meaning";
    private static final String STATE_HINT = "vocable_search_hint";
    private static final String STATE_UNIT = "vocable_search_unit";
    private static final String STATE_SORT_MODE = "vocable_search_sort_mode";

    private static final int SEARCH_DELAY_MS = 150;

    private VocableManager vocableManager;
    private VocableSearchAdapter adapter;

    private EditText queryInput;
    private CheckBox firstMeaningCheckBox;
    private CheckBox secondMeaningCheckBox;
    private CheckBox hintCheckBox;
    private CheckBox unitCheckBox;
    private TextView statusView;
    private RecyclerView recyclerView;

    private SortMode sortMode = SortMode.TITLE;
    private Handler handler;
    private Runnable pendingSearch;

    @Override
    protected void inflateLayout(LayoutInflater inflater, ViewGroup container,
                                 Bundle savedInstanceState) {
        inflater.inflate(R.layout.activity_vocable_search, container, true);
    }

    @Override
    public void init(Bundle savedInstanceState) {
        vocableManager = Core.getInstance(this).getVocableManager();
        handler = new Handler(Looper.getMainLooper());

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }
        setTitle(R.string.activity_vocable_search_title);

        queryInput = (EditText) findViewById(R.id.vocable_search_query);
        firstMeaningCheckBox = (CheckBox) findViewById(R.id.vocable_search_first_meaning);
        secondMeaningCheckBox = (CheckBox) findViewById(R.id.vocable_search_second_meaning);
        hintCheckBox = (CheckBox) findViewById(R.id.vocable_search_hint_field);
        unitCheckBox = (CheckBox) findViewById(R.id.vocable_search_unit_field);
        statusView = (TextView) findViewById(R.id.vocable_search_status);
        recyclerView = (RecyclerView) findViewById(R.id.vocable_search_recycler);

        if (savedInstanceState != null) {
            queryInput.setText(savedInstanceState.getString(STATE_QUERY, ""));
            firstMeaningCheckBox.setChecked(savedInstanceState.getBoolean(STATE_FIRST_MEANING, true));
            secondMeaningCheckBox.setChecked(savedInstanceState.getBoolean(STATE_SECOND_MEANING, true));
            hintCheckBox.setChecked(savedInstanceState.getBoolean(STATE_HINT, false));
            unitCheckBox.setChecked(savedInstanceState.getBoolean(STATE_UNIT, false));

            SortMode savedSortMode = (SortMode) savedInstanceState.getSerializable(STATE_SORT_MODE);
            if (savedSortMode != null) {
                sortMode = savedSortMode;
            }
        }

        setupRecyclerView();
        setupInputListeners();
        restoreDialogCallbacks();

        performSearch();
        queryInput.requestFocus();
    }

    /**
     * Restores callbacks for dialogs that survived a configuration change.
     */
    private void restoreDialogCallbacks() {
        VocableDialog vocableDialog = (VocableDialog) getFragmentManager()
                .findFragmentByTag(DIALOG_VOCABLE);
        if (vocableDialog != null) {
            vocableDialog.setCallback(this);
        }

        SortDialog sortDialog = (SortDialog) getFragmentManager().findFragmentByTag(DIALOG_SORT);
        if (sortDialog != null) {
            sortDialog.setCallback(this);
        }
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setHasFixedSize(true);

        adapter = new VocableSearchAdapter(sortMode, this);
        recyclerView.setAdapter(adapter);

        ItemTouchHelper.SimpleCallback swipeCallback = new ItemTouchHelper.SimpleCallback(
                0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder,
                                  RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                if (position == RecyclerView.NO_POSITION) {
                    return;
                }

                deleteResult(position);
            }
        };

        new ItemTouchHelper(swipeCallback).attachToRecyclerView(recyclerView);
    }

    private void setupInputListeners() {
        queryInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
                // No action required before the text changes.
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                // No action required while the text changes; the full query is handled afterwards.
            }

            @Override
            public void afterTextChanged(Editable text) {
                scheduleSearch();
            }
        });

        queryInput.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView textView, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    performSearch();
                    hideKeyboard();
                    return true;
                }

                return false;
            }
        });

        CompoundButton.OnCheckedChangeListener filterListener =
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        scheduleSearch();
                    }
                };

        firstMeaningCheckBox.setOnCheckedChangeListener(filterListener);
        secondMeaningCheckBox.setOnCheckedChangeListener(filterListener);
        hintCheckBox.setOnCheckedChangeListener(filterListener);
        unitCheckBox.setOnCheckedChangeListener(filterListener);
    }

    private void scheduleSearch() {
        cancelPendingSearch();
        pendingSearch = new Runnable() {
            @Override
            public void run() {
                pendingSearch = null;
                performSearch();
            }
        };
        handler.postDelayed(pendingSearch, SEARCH_DELAY_MS);
    }

    private void cancelPendingSearch() {
        if (pendingSearch != null) {
            handler.removeCallbacks(pendingSearch);
            pendingSearch = null;
        }
    }

    private void performSearch() {
        cancelPendingSearch();

        String query = queryInput.getText().toString();
        VocableSearchOptions options = createSearchOptions();
        List<VocableSearchResult> results;

        if (query.trim().isEmpty() || !options.hasAnyField()) {
            results = new ArrayList<>();
        } else {
            results = vocableManager.searchVocables(query, options);
        }

        adapter.setResults(results, sortMode);
        updateResultDisplay();
    }

    private VocableSearchOptions createSearchOptions() {
        return new VocableSearchOptions(firstMeaningCheckBox.isChecked(),
                secondMeaningCheckBox.isChecked(), hintCheckBox.isChecked(), unitCheckBox.isChecked());
    }

    private void updateResultDisplay() {
        String query = queryInput.getText().toString().trim();
        int count = adapter.getItemCount();

        if (query.isEmpty()) {
            showStatusMessage(R.string.vocable_search_prompt);
        } else if (!createSearchOptions().hasAnyField()) {
            showStatusMessage(R.string.vocable_search_no_fields);
        } else if (count == 0) {
            showStatusMessage(R.string.vocable_search_no_results);
        } else {
            String noun = getString(count == 1 ? R.string.vocable : R.string.vocables);
            statusView.setText(count + " " + noun + " " + getString(R.string.vocable_search_found));
            statusView.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void showStatusMessage(int messageResource) {
        statusView.setText(messageResource);
        statusView.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
    }

    private void deleteResult(int position) {
        VocableSearchResult result = adapter.get(position);
        Unit unit = result.getUnit();
        Vocable vocable = result.getVocable();

        getUndoManager().add(unit, vocable);
        unit.remove(vocable);
        vocableManager.vocableRemoved(unit, vocable);
        adapter.remove(position);

        updateResultDisplay();
        showUndoSnackbar();
    }

    private void showUndoSnackbar() {
        int amount = getUndoManager().size();
        String text = amount + " " + (amount == 1 ? getString(R.string.vocable) : getString(R.string.vocables))
                + " " + getString(R.string.fragment_vocable_list_deleted_message);

        if (SnackbarManager.hasSnackbar()) {
            SnackbarManager.update(text);
        } else {
            SnackbarManager.show(Snackbar.make(findViewById(R.id.vocable_search_root), text,
                    Snackbar.LENGTH_INDEFINITE),
                    getString(R.string.fragment_vocable_list_undo),
                    new SnackbarManager.SnackbarCallback() {
                        @Override
                        public void onDismiss(View v) {
                            getUndoManager().clear();
                        }

                        @Override
                        public void onClick(View v) {
                            undoLastDeletion();
                        }
                    });
        }
    }

    /**
     * Re-adds all deleted results through the existing manager and recalculates the current search.
     */
    private void undoLastDeletion() {
        HashMap<Integer, Unit> units = getUndoManager().getUnits();

        vocableManager.addUnits(units.values());
        getUndoManager().clear();
        performSearch();
    }

    private UndoManager getUndoManager() {
        return Core.getInstance(this).getUndoManager();
    }

    @Override
    public void onItemClick(Unit unit, Vocable vocable, int position) {
        VocableDialog dialog = VocableDialog.newInstance(unit.getId(), vocable, position);
        dialog.setCallback(this);
        dialog.show(getFragmentManager(), DIALOG_VOCABLE);
    }

    @Override
    public void onInfoClick(Vocable vocable) {
        InfoDialog.newInstance(vocable).show(getFragmentManager(), "vocable_search_info_dialog");
    }

    @Override
    public void onVocableAdded(Unit unit, Vocable vocable) {
        // This screen edits existing search results; adding new vocables stays in the regular list.
    }

    @Override
    public void onVocableChanged(Unit newUnit, Unit oldUnit, Vocable vocable, int position) {
        vocableManager.updateVocable(oldUnit, newUnit, vocable);
        performSearch();
    }

    @Override
    public void onSort(SortMode mode) {
        sortMode = mode;
        performSearch();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        super.onCreateOptionsMenu(menu);
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.menu_vocable_search, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                finish();
                return true;
            case R.id.action_vocable_search_sort:
                SortDialog sortDialog = SortDialog.newInstance(sortMode);
                sortDialog.setCallback(this);
                sortDialog.show(getFragmentManager(), DIALOG_SORT);
                return true;
            default:
                return super.onOptionsItemSelected(item);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString(STATE_QUERY, queryInput.getText().toString());
        outState.putBoolean(STATE_FIRST_MEANING, firstMeaningCheckBox.isChecked());
        outState.putBoolean(STATE_SECOND_MEANING, secondMeaningCheckBox.isChecked());
        outState.putBoolean(STATE_HINT, hintCheckBox.isChecked());
        outState.putBoolean(STATE_UNIT, unitCheckBox.isChecked());
        outState.putSerializable(STATE_SORT_MODE, sortMode);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onStop() {
        SnackbarManager.dismiss();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        cancelPendingSearch();
        super.onDestroy();
    }

    private void hideKeyboard() {
        InputMethodManager manager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (manager != null) {
            manager.hideSoftInputFromWindow(queryInput.getWindowToken(), 0);
        }
    }
}
