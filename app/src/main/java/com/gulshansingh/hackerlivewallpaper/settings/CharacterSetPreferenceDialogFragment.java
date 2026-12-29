// SPDX-License-Identifier: GPL-3.0-only

package com.gulshansingh.hackerlivewallpaper.settings;

import android.app.Dialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.preference.PreferenceManager;

import com.gulshansingh.hackerlivewallpaper.R;

public class CharacterSetPreferenceDialogFragment extends DialogFragment
        implements SharedPreferences.OnSharedPreferenceChangeListener {
    private CharacterMode modeAtSelection, selected;
    private Bundle initial, drafts;
    private Bundle selections = new Bundle();
    private EditText input;
    private SharedPreferences prefs;

    @Override
    public Dialog onCreateDialog(Bundle state) {
        prefs = PreferenceManager.getDefaultSharedPreferences(requireContext());
        if (state == null) {
            modeAtSelection = selected = WallpaperSettings.read(requireContext()).mode();
            initial = new Bundle();
            var values = prefs.getAll();
            for (CharacterMode mode : CharacterMode.values())
                initial.putString(mode.id, mode.text(values));
            drafts = new Bundle(initial);
        } else {
            modeAtSelection = CharacterMode.parse(state.getString("original"));
            selected = CharacterMode.parse(state.getString("selected"));
            initial = state.getBundle("initial");
            drafts = state.getBundle("drafts");
            selections = state.getBundle("selections");
        }
        View view = View.inflate(requireContext(), R.layout.preference_dialog_character_set, null);
        input = view.findViewById(R.id.preference_character_set);
        Spinner spinner = view.findViewById(R.id.preference_character_set_name);
        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        for (CharacterMode mode : CharacterMode.values()) adapter.add(getString(mode.label));
        spinner.setAdapter(adapter);
        spinner.setSelection(selected.ordinal());
        input.setFilters(new InputFilter[] {Graphemes.FILTER});
        input.addTextChangedListener(
                new TextWatcher() {
                    public void beforeTextChanged(
                            CharSequence s, int start, int count, int after) {}

                    public void onTextChanged(CharSequence s, int start, int before, int count) {}

                    public void afterTextChanged(Editable text) {
                        drafts.putString(selected.id, text.toString());
                        validate();
                    }
                });
        bind();
        spinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    public void onItemSelected(
                            AdapterView<?> parent, View child, int position, long id) {
                        CharacterMode mode = CharacterMode.values()[position];
                        if (selected != mode) {
                            rememberSelection();
                            modeAtSelection = WallpaperSettings.read(requireContext()).mode();
                            selected = mode;
                            refreshUntouchedDraft();
                            bind();
                        }
                    }

                    public void onNothingSelected(AdapterView<?> parent) {}
                });
        return new AlertDialog.Builder(requireContext())
                .setTitle(R.string.character_set)
                .setView(view)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> save())
                .create();
    }

    private void bind() {
        input.setEnabled(selected.custom());
        input.setText(drafts.getString(selected.id));
        int[] range = selections.getIntArray(selected.id);
        if (range != null) input.setSelection(range[0], range[1]);
    }

    private void rememberSelection() {
        int start = input.getSelectionStart(), end = input.getSelectionEnd();
        if (start >= 0 && end >= 0) selections.putIntArray(selected.id, new int[] {start, end});
    }

    @Override
    public void onStart() {
        super.onStart();
        prefs.registerOnSharedPreferenceChangeListener(this);
        if (refreshUntouchedDraft()) bind();
        validate();
    }

    @Override
    public void onStop() {
        prefs.unregisterOnSharedPreferenceChangeListener(this);
        super.onStop();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences preferences, String key) {
        if (!selected.custom() || !selected.key.equals(key)) return;
        if (refreshUntouchedDraft()) bind();
    }

    // Show the latest value when another window edits an untouched draft.
    private boolean refreshUntouchedDraft() {
        if (!selected.custom()
                || !drafts.getString(selected.id).equals(initial.getString(selected.id)))
            return false;
        String latest = selected.text(prefs.getAll());
        if (!Graphemes.visible(latest) || latest.equals(initial.getString(selected.id)))
            return false;
        selections.remove(selected.id);
        initial.putString(selected.id, latest);
        drafts.putString(selected.id, latest);
        return true;
    }

    private void validate() {
        if (getDialog() instanceof AlertDialog dialog
                && dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setEnabled(Graphemes.visible(input.getText().toString()));
    }

    @Override
    public void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        rememberSelection();
        out.putBundle("selections", selections);
        out.putString("original", modeAtSelection.id);
        out.putString("selected", selected.id);
        out.putBundle("initial", initial);
        out.putBundle("drafts", drafts);
    }

    private void save() {
        String text = drafts.getString(selected.id);
        if (!Graphemes.visible(text)) return;
        boolean edited = !text.equals(initial.getString(selected.id));
        // An unchanged dialog must not undo a reset or mode change in another window.
        if (!edited
                && (selected == modeAtSelection
                        || WallpaperSettings.read(requireContext()).mode() != modeAtSelection))
            return;
        SharedPreferences.Editor editor = prefs.edit();
        if (edited && selected.custom()) editor.putString(selected.key, text);
        editor.putString(WallpaperSettings.MODE, selected.id).apply();
    }
}
