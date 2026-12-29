// SPDX-License-Identifier: GPL-3.0-only

package com.gulshansingh.hackerlivewallpaper;

import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class LicensesDialog extends DialogFragment {
    static final String TAG = "licenses";
    static final String LIBRARIES = "libraries";

    @Override
    public Dialog onCreateDialog(Bundle state) {
        var builder =
                new AlertDialog.Builder(requireContext())
                        .setTitle(R.string.menu_licenses)
                        .setPositiveButton(android.R.string.ok, null);
        try {
            if (getArguments() != null && getArguments().getBoolean(LIBRARIES)) {
                builder.setMessage(read("libraries.txt") + "\n" + read("Apache-2.0.txt"));
            } else {
                String source = read("source.txt");
                builder.setMessage(
                                getString(R.string.license_summary) + "\n\n" + read("GPL-3.0.txt"))
                        .setNeutralButton(
                                R.string.license_source, (dialog, which) -> openSource(source))
                        .setNegativeButton(
                                R.string.license_libraries, (dialog, which) -> showLibraries());
            }
        } catch (IOException e) {
            builder.setMessage(R.string.license_unavailable);
        }
        return builder.create();
    }

    private void showLibraries() {
        var dialog = new LicensesDialog();
        var args = new Bundle();
        args.putBoolean(LIBRARIES, true);
        dialog.setArguments(args);
        dialog.show(getParentFragmentManager(), LIBRARIES);
    }

    private void openSource(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(requireContext(), url, Toast.LENGTH_LONG).show();
        }
    }

    private String read(String name) throws IOException {
        try (var reader =
                new InputStreamReader(
                        requireContext().getAssets().open("licenses/" + name),
                        StandardCharsets.UTF_8)) {
            var text = new StringBuilder();
            char[] buffer = new char[4096];
            int count;
            while ((count = reader.read(buffer)) != -1) text.append(buffer, 0, count);
            return text.toString();
        }
    }
}
