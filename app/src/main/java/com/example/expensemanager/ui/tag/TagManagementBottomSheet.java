package com.example.expensemanager.ui.tag;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import com.example.expensemanager.R;
import com.example.expensemanager.data.local.entity.Tag;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class TagManagementBottomSheet extends BottomSheetDialogFragment {

    public interface OnTagsSelectedListener {
        void onTagsConfirmed(List<Tag> selectedTags);
    }

    private TagViewModel tagViewModel;
    private final OnTagsSelectedListener listener;
    private final Set<Long> preselectedTagIds = new HashSet<>();
    private final List<Tag> currentAllTags = new ArrayList<>();

    public TagManagementBottomSheet(List<Long> initialSelectedIds, OnTagsSelectedListener listener) {
        if (initialSelectedIds != null) {
            this.preselectedTagIds.addAll(initialSelectedIds);
        }
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.bottom_sheet_tags, container, false);

        tagViewModel = new ViewModelProvider(this).get(TagViewModel.class);

        EditText edtNewTag = view.findViewById(R.id.edtNewTagName);
        Button btnCreateTag = view.findViewById(R.id.btnCreateTag);
        ChipGroup chipGroupSelectable = view.findViewById(R.id.chipGroupSelectableTags);
        Button btnConfirm = view.findViewById(R.id.btnConfirmTags);

        btnCreateTag.setOnClickListener(v -> {
            String tagName = edtNewTag.getText().toString();
            tagViewModel.createTag(tagName);
            edtNewTag.setText("");
        });

        tagViewModel.getMessageEvent().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
            }
        });

        tagViewModel.getAllTags().observe(getViewLifecycleOwner(), tags -> {
            currentAllTags.clear();
            currentAllTags.addAll(tags);
            chipGroupSelectable.removeAllViews();

            for (Tag tag : tags) {
                Chip chip = new Chip(requireContext());
                chip.setText("#" + tag.name);
                chip.setCheckable(true);
                chip.setChecked(preselectedTagIds.contains(tag.id));
                chip.setCloseIconVisible(true);

                chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    if (isChecked) preselectedTagIds.add(tag.id);
                    else preselectedTagIds.remove(tag.id);
                });

                chip.setOnCloseIconClickListener(v -> confirmDeleteTag(tag));
                chipGroupSelectable.addView(chip);
            }
        });

        btnConfirm.setOnClickListener(v -> {
            List<Tag> selected = new ArrayList<>();
            for (Tag t : currentAllTags) {
                if (preselectedTagIds.contains(t.id)) {
                    selected.add(t);
                }
            }
            if (listener != null) {
                listener.onTagsConfirmed(selected);
            }
            dismiss();
        });

        return view;
    }

    private void confirmDeleteTag(Tag tag) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Xóa thẻ #" + tag.name)
                .setMessage("Thẻ này sẽ bị gỡ khỏi tất cả giao dịch nhưng các giao dịch vẫn được giữ nguyên. Tiếp tục?")
                .setPositiveButton("Xóa thẻ", (d, w) -> {
                    preselectedTagIds.remove(tag.id);
                    tagViewModel.deleteTag(tag);
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
}