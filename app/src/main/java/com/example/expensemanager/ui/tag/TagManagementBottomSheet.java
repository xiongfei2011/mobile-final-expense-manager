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
import com.example.expensemanager.data.model.TagEntity;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Picks tags for a transaction. The confirmed ids come back as a fragment result under
 * {@link #RESULT_KEY}, because Android recreates this sheet after rotation and a listener
 * passed to a constructor would be lost (and crash: fragments need an empty constructor).
 */
public class TagManagementBottomSheet extends BottomSheetDialogFragment {
    public static final String RESULT_KEY = "tag_selection";
    public static final String KEY_TAG_IDS = "tag_ids";

    private TagViewModel tagViewModel;
    private final Set<String> preselectedTagIds = new HashSet<>();
    private final List<TagEntity> currentAllTags = new ArrayList<>();

    public static TagManagementBottomSheet newInstance(ArrayList<String> selectedTagIds) {
        Bundle args = new Bundle();
        args.putStringArrayList(KEY_TAG_IDS, selectedTagIds);
        TagManagementBottomSheet sheet = new TagManagementBottomSheet();
        sheet.setArguments(args);
        return sheet;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // After rotation, keep what the user ticked in the sheet, not what it opened with.
        Bundle source = savedInstanceState != null ? savedInstanceState : requireArguments();
        List<String> ids = source.getStringArrayList(KEY_TAG_IDS);
        if (ids != null) {
            preselectedTagIds.addAll(ids);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putStringArrayList(KEY_TAG_IDS, new ArrayList<>(preselectedTagIds));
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

            for (TagEntity tag : tags) {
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
            ArrayList<String> selected = new ArrayList<>();
            for (TagEntity t : currentAllTags) {
                if (preselectedTagIds.contains(t.id)) {
                    selected.add(t.id);
                }
            }
            Bundle result = new Bundle();
            result.putStringArrayList(KEY_TAG_IDS, selected);
            getParentFragmentManager().setFragmentResult(RESULT_KEY, result);
            dismiss();
        });

        return view;
    }

    private void confirmDeleteTag(TagEntity tag) {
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